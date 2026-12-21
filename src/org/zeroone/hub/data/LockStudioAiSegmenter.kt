/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.Log
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import org.tensorflow.lite.Interpreter
import org.zeroone.hub.R

/**
 * On-device subject cutout for Lock Studio's depth effect.
 *
 * Model: BiRefNet-lite (MIT licence, 1024 x 1024) when its asset is present, else U2-Net-P
 * (Apache-2.0, 320 x 320). Then, in this order:
 *   1. Small holes inside the subject are filled and stray pieces removed. Only holes closed
 *      off on every side are filled, so sky seen through an arch stays sky.
 *   2. The mask is scaled to the full output size and its edges are snapped to the photo's own
 *      edges with a guided filter at full resolution, in strips to bound memory.
 */
object LockStudioAiSegmenter {
    private const val TAG = "LockStudioAiSegmenter"

    private class ModelSpec(
        val asset: String,
        val size: Int,
        val mean: FloatArray,
        val std: FloatArray,
        /** U2-Net-P divides by the brightest channel; BiRefNet by 255. */
        val maxNormalise: Boolean,
        /** U2-Net-P keeps the aspect ratio (letterbox); BiRefNet was trained on plain resizes. */
        val letterbox: Boolean,
    )

    private val IMAGENET_MEAN = floatArrayOf(0.485f, 0.456f, 0.406f)
    private val IMAGENET_STD = floatArrayOf(0.229f, 0.224f, 0.225f)

    private val BIREFNET = ModelSpec(
        asset = "models/birefnet_lite.tflite",
        size = 1024,
        mean = IMAGENET_MEAN,
        std = IMAGENET_STD,
        maxNormalise = false,
        letterbox = false,
    )
    private val U2NETP = ModelSpec(
        asset = "models/u2netp.tflite",
        size = 320,
        mean = IMAGENET_MEAN,
        std = IMAGENET_STD,
        maxNormalise = true,
        letterbox = true,
    )

    private val lock = Any()
    private var cachedInterpreter: Interpreter? = null
    private var cachedSpec: ModelSpec? = null
    private var cachedOutputIndex = 0

    sealed interface Result {
        data class Success(
            val maskBitmap: Bitmap,
            val foregroundRatio: Float,
            val elapsedMs: Long,
        ) : Result

        data class Failure(val message: String) : Result
    }

    /** Releases the native interpreter when Lock Studio closes. */
    fun release() {
        synchronized(lock) {
            runCatching { cachedInterpreter?.close() }
            cachedInterpreter = null
            cachedSpec = null
        }
    }

    /**
     * Cuts the subject out of [source]: a white mask with alpha at [outWidth] x [outHeight].
     * @param sensitivity 0 (tight) .. 1 (generous); 0.5 is the model's own judgement.
     */
    fun segmentSubject(
        context: Context,
        source: Bitmap,
        outWidth: Int = source.width,
        outHeight: Int = source.height,
        sensitivity: Float = 0.5f,
    ): Result {
        val t0 = System.currentTimeMillis()
        return synchronized(lock) {
            try {
                val (interpreter, spec) = getOrCreateInterpreter(context)
                val prob = predict(interpreter, spec, source)
                    ?: return@synchronized Result.Failure(
                        context.getString(R.string.ls_no_distinct_foreground_subject_found)
                    )
                val threshold = (0.5f - (sensitivity.coerceIn(0f, 1f) - 0.5f) * 0.4f).coerceIn(0.25f, 0.75f)
                cleanMask(prob.values, prob.w, prob.h, threshold)
                val mask = refineToBitmap(source, prob.values, prob.w, prob.h, outWidth, outHeight, threshold)
                val elapsed = System.currentTimeMillis() - t0
                Log.i(TAG, "${spec.asset} cutout in ${elapsed}ms (fg=${(mask.second * 100).toInt()}%)")
                Result.Success(mask.first, mask.second, elapsed)
            } catch (t: Throwable) {
                Log.e(TAG, "Subject cutout failed", t)
                Result.Failure(context.getString(R.string.ls_ai_cutout_failed, t.message ?: t.javaClass.simpleName))
            }
        }
    }

    /**
     * Snaps a mask made at a lower resolution (the brush editor works at about 720 px) to the
     * edges of [source] at full resolution, so saving never softens the outline.
     */
    fun refineMask(source: Bitmap, mask: Bitmap): Bitmap {
        val mw = mask.width
        val mh = mask.height
        val px = IntArray(mw * mh)
        mask.getPixels(px, 0, mw, 0, 0, mw, mh)
        val coarse = FloatArray(px.size) { (px[it] ushr 24) / 255f }
        return refineToBitmap(source, coarse, mw, mh, source.width, source.height, 0.5f).first
    }

    private class ProbMap(val values: FloatArray, val w: Int, val h: Int)

    /** Runs the model; returns the subject probability over the whole of [source]. */
    private fun predict(interpreter: Interpreter, spec: ModelSpec, source: Bitmap): ProbMap? {
        val n = spec.size
        val srcW = source.width.coerceAtLeast(1)
        val srcH = source.height.coerceAtLeast(1)
        var roi = Rect(0, 0, n, n)
        val input = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(input)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        if (spec.letterbox) {
            val fit = n.toFloat() / max(srcW, srcH)
            val rw = (srcW * fit).roundToInt().coerceIn(1, n)
            val rh = (srcH * fit).roundToInt().coerceIn(1, n)
            val px = (n - rw) / 2
            val py = (n - rh) / 2
            roi = Rect(px, py, px + rw, py + rh)
            canvas.drawBitmap(source, null, roi, paint)
            // Repeat the edge pixels into the margins rather than leaving black bars.
            if (px > 0) {
                canvas.drawBitmap(source, Rect(0, 0, max(1, srcW / 32), srcH), Rect(0, py, px, py + rh), paint)
                canvas.drawBitmap(source, Rect(srcW - max(1, srcW / 32), 0, srcW, srcH), Rect(px + rw, py, n, py + rh), paint)
            }
            if (py > 0) {
                canvas.drawBitmap(source, Rect(0, 0, srcW, max(1, srcH / 32)), Rect(0, 0, n, py), paint)
                canvas.drawBitmap(source, Rect(0, srcH - max(1, srcH / 32), srcW, srcH), Rect(0, py + rh, n, n), paint)
            }
        } else {
            canvas.drawBitmap(source, null, Rect(0, 0, n, n), paint)
        }
        val pixels = IntArray(n * n)
        input.getPixels(pixels, 0, n, 0, 0, n, n)
        input.recycle()

        var norm = 255f
        if (spec.maxNormalise) {
            var mx = 1
            for (p in pixels) {
                mx = max(mx, max((p ushr 16) and 0xFF, max((p ushr 8) and 0xFF, p and 0xFF)))
            }
            norm = mx.toFloat()
        }

        val inTensor = interpreter.getInputTensor(0)
        val shape = inTensor.shape()
        val channelsFirst = shape.size == 4 && shape[1] == 3
        val buf = ByteBuffer.allocateDirect(n * n * 3 * 4).order(ByteOrder.nativeOrder())
        val fb = buf.asFloatBuffer()
        if (channelsFirst) {
            for (c in 0 until 3) {
                val shift = 16 - c * 8
                val m = spec.mean[c]
                val s = spec.std[c]
                for (i in 0 until n * n) fb.put((((pixels[i] ushr shift) and 0xFF) / norm - m) / s)
            }
        } else {
            for (i in 0 until n * n) {
                val p = pixels[i]
                fb.put((((p ushr 16) and 0xFF) / norm - spec.mean[0]) / spec.std[0])
                fb.put((((p ushr 8) and 0xFF) / norm - spec.mean[1]) / spec.std[1])
                fb.put(((p and 0xFF) / norm - spec.mean[2]) / spec.std[2])
            }
        }
        buf.rewind()

        val outs = HashMap<Int, Any>()
        val outBufs = Array(interpreter.outputTensorCount) {
            ByteBuffer.allocateDirect(interpreter.getOutputTensor(it).numBytes()).order(ByteOrder.nativeOrder())
        }
        outBufs.forEachIndexed { i, b -> outs[i] = b }
        interpreter.runForMultipleInputsOutputs(arrayOf(buf), outs)

        // One-channel output: [1,1,n,n] and [1,n,n,1] share the same memory order.
        val out = outBufs[cachedOutputIndex].apply { rewind() }.asFloatBuffer()
        val full = FloatArray(n * n) { out.get() }
        var lo = Float.POSITIVE_INFINITY
        var hi = Float.NEGATIVE_INFINITY
        for (v in full) {
            if (v < lo) lo = v
            if (v > hi) hi = v
        }
        if (hi - lo < 1e-4f || lo.isNaN() || hi.isNaN()) return null
        val logits = lo < -0.01f || hi > 1.01f

        val w = roi.width()
        val h = roi.height()
        val values = FloatArray(w * h)
        for (y in 0 until h) {
            val src = (y + roi.top) * n + roi.left
            for (x in 0 until w) {
                val v = full[src + x]
                values[y * w + x] = if (logits) 1f / (1f + exp(-v)) else v
            }
        }
        if (spec.letterbox) {
            // U2-Net-P's saliency map is relative: stretch it to 0..1.
            var a = Float.POSITIVE_INFINITY
            var b = Float.NEGATIVE_INFINITY
            for (v in values) {
                if (v < a) a = v
                if (v > b) b = v
            }
            val span = (b - a).coerceAtLeast(1e-4f)
            for (i in values.indices) values[i] = ((values[i] - a) / span).coerceIn(0f, 1f)
        }
        return ProbMap(values, w, h)
    }

    /**
     * Fills holes closed off on every side and smaller than 0.6% of the image, and removes
     * pieces of subject smaller than 0.15% of the image or 4% of the largest piece, in place.
     */
    private fun cleanMask(prob: FloatArray, w: Int, h: Int, threshold: Float) {
        val n = w * h
        val fg = BooleanArray(n) { prob[it] >= threshold }
        val label = IntArray(n) { -1 }
        val queue = IntArray(n)
        val sizes = ArrayList<Int>()
        val isFg = ArrayList<Boolean>()
        val border = ArrayList<Boolean>()
        for (start in 0 until n) {
            if (label[start] >= 0) continue
            val id = sizes.size
            val v = fg[start]
            var head = 0
            var tail = 0
            queue[tail++] = start
            label[start] = id
            var touches = false
            while (head < tail) {
                val cur = queue[head++]
                val cx = cur % w
                val cy = cur / w
                if (cx == 0 || cy == 0 || cx == w - 1 || cy == h - 1) touches = true
                if (cx > 0) tail = visit(cur - 1, v, id, fg, label, queue, tail)
                if (cx + 1 < w) tail = visit(cur + 1, v, id, fg, label, queue, tail)
                if (cy > 0) tail = visit(cur - w, v, id, fg, label, queue, tail)
                if (cy + 1 < h) tail = visit(cur + w, v, id, fg, label, queue, tail)
            }
            sizes.add(tail)
            isFg.add(v)
            border.add(touches)
        }
        var largest = 0
        for (k in sizes.indices) if (isFg[k] && sizes[k] > largest) largest = sizes[k]
        val speckMax = max(n * 0.0015f, largest * 0.04f)
        val holeMax = n * 0.006f
        val fill = IntArray(sizes.size) { k ->
            when {
                isFg[k] && sizes[k] < speckMax -> 0
                !isFg[k] && !border[k] && sizes[k] < holeMax -> 1
                else -> -1
            }
        }
        for (i in 0 until n) {
            when (fill[label[i]]) {
                0 -> prob[i] = 0f
                1 -> prob[i] = 1f
            }
        }
    }

    private fun visit(i: Int, v: Boolean, id: Int, fg: BooleanArray, label: IntArray, queue: IntArray, tail: Int): Int {
        if (label[i] >= 0 || fg[i] != v) return tail
        label[i] = id
        queue[tail] = i
        return tail + 1
    }

    /**
     * Scales the coarse mask to [outW] x [outH] and aligns its edges with the luminance edges of
     * [source], strip by strip. Returns the mask and the share of the image that is subject.
     */
    private fun refineToBitmap(
        source: Bitmap,
        coarse: FloatArray,
        cw: Int,
        ch: Int,
        outW: Int,
        outH: Int,
        threshold: Float,
    ): Pair<Bitmap, Float> {
        val w = outW.coerceAtLeast(16)
        val h = outH.coerceAtLeast(16)
        val guideSrc = if (source.width == w && source.height == h) source else Bitmap.createScaledBitmap(source, w, h, true)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)

        // About 3 px on a 1280 px wide screen: wide enough to cover the upscaled mask's soft
        // edge, narrow enough that low-contrast neighbours (cloud against rock) do not bleed.
        val r = max(2, (min(w, h) / 400f).roundToInt())
        val eps = 1e-3f
        val pad = 2 * r + 2
        val strip = 256
        val lo = (threshold - 0.2f).coerceAtLeast(0.02f)
        val hi = (threshold + 0.2f).coerceAtMost(0.98f)
        val inv = 1f / (hi - lo)
        var fgCount = 0L

        var y0 = 0
        while (y0 < h) {
            val y1 = min(h, y0 + strip)
            val a = max(0, y0 - pad)
            val b = min(h, y1 + pad)
            val sh = b - a
            val px = IntArray(w * sh)
            guideSrc.getPixels(px, 0, w, 0, a, w, sh)
            val guide = FloatArray(w * sh)
            for (i in px.indices) {
                val p = px[i]
                guide[i] = (0.299f * ((p ushr 16) and 0xFF) + 0.587f * ((p ushr 8) and 0xFF) + 0.114f * (p and 0xFF)) / 255f
            }
            val src = FloatArray(w * sh)
            sampleRows(coarse, cw, ch, w, h, a, sh, src)
            val refined = guidedFilter(guide, src, w, sh, r, eps)
            val rows = y1 - y0
            val outPx = IntArray(w * rows)
            val off = (y0 - a) * w
            for (i in 0 until w * rows) {
                val t = ((refined[off + i] - lo) * inv).coerceIn(0f, 1f)
                val alpha = (t * t * (3f - 2f * t) * 255f + 0.5f).toInt()
                if (alpha >= 128) fgCount++
                outPx[i] = (alpha shl 24) or 0x00FFFFFF
            }
            out.setPixels(outPx, 0, w, 0, y0, w, rows)
            y0 = y1
        }
        if (guideSrc !== source) guideSrc.recycle()
        return out to (fgCount.toFloat() / (w.toLong() * h))
    }

    /** Bilinear samples of the coarse map for rows [y0, y0 + rows) of a [w] x [h] output. */
    private fun sampleRows(src: FloatArray, sw: Int, sh: Int, w: Int, h: Int, y0: Int, rows: Int, dst: FloatArray) {
        val sx = sw.toFloat() / w
        val sy = sh.toFloat() / h
        for (yy in 0 until rows) {
            val fy = ((y0 + yy) + 0.5f) * sy - 0.5f
            val iy = fy.toInt().coerceIn(0, sh - 1)
            val iy1 = min(iy + 1, sh - 1)
            val wy = (fy - iy).coerceIn(0f, 1f)
            val r0 = iy * sw
            val r1 = iy1 * sw
            val d = yy * w
            for (x in 0 until w) {
                val fx = (x + 0.5f) * sx - 0.5f
                val ix = fx.toInt().coerceIn(0, sw - 1)
                val ix1 = min(ix + 1, sw - 1)
                val wx = (fx - ix).coerceIn(0f, 1f)
                val top = src[r0 + ix] * (1f - wx) + src[r0 + ix1] * wx
                val bot = src[r1 + ix] * (1f - wx) + src[r1 + ix1] * wx
                dst[d + x] = top * (1f - wy) + bot * wy
            }
        }
    }

    /** Guided image filter (He et al.) with O(N) box filters. */
    internal fun guidedFilter(guide: FloatArray, src: FloatArray, w: Int, h: Int, r: Int, eps: Float): FloatArray {
        val n = w * h
        val meanI = boxFilter(guide, w, h, r)
        val meanP = boxFilter(src, w, h, r)
        val tmp = FloatArray(n) { guide[it] * guide[it] }
        val meanII = boxFilter(tmp, w, h, r)
        for (i in 0 until n) tmp[i] = guide[i] * src[i]
        val meanIP = boxFilter(tmp, w, h, r)
        val a = FloatArray(n)
        for (i in 0 until n) {
            val varI = (meanII[i] - meanI[i] * meanI[i]).coerceAtLeast(0f)
            a[i] = (meanIP[i] - meanI[i] * meanP[i]) / (varI + eps)
            meanP[i] = meanP[i] - a[i] * meanI[i]
        }
        val meanA = boxFilter(a, w, h, r)
        val meanB = boxFilter(meanP, w, h, r)
        return FloatArray(n) { (meanA[it] * guide[it] + meanB[it]).coerceIn(0f, 1f) }
    }

    /** Separable sliding-window mean over a (2r+1) square. */
    private fun boxFilter(src: FloatArray, w: Int, h: Int, r: Int): FloatArray {
        val tmp = FloatArray(w * h)
        val dst = FloatArray(w * h)
        for (y in 0 until h) {
            val row = y * w
            var sum = 0f
            for (x in 0..min(r, w - 1)) sum += src[row + x]
            for (x in 0 until w) {
                tmp[row + x] = sum / (min(w - 1, x + r) - max(0, x - r) + 1)
                if (x - r >= 0) sum -= src[row + x - r]
                if (x + r + 1 < w) sum += src[row + x + r + 1]
            }
        }
        for (x in 0 until w) {
            var sum = 0f
            for (y in 0..min(r, h - 1)) sum += tmp[y * w + x]
            for (y in 0 until h) {
                dst[y * w + x] = sum / (min(h - 1, y + r) - max(0, y - r) + 1)
                if (y - r >= 0) sum -= tmp[(y - r) * w + x]
                if (y + r + 1 < h) sum += tmp[(y + r + 1) * w + x]
            }
        }
        return dst
    }

    private fun getOrCreateInterpreter(context: Context): Pair<Interpreter, ModelSpec> {
        val cached = cachedInterpreter
        val spec0 = cachedSpec
        if (cached != null && spec0 != null) return cached to spec0
        for (spec in listOf(BIREFNET, U2NETP)) {
            val buffer = runCatching { mapAsset(context, spec.asset) }.getOrNull() ?: continue
            val interp = runCatching {
                Interpreter(buffer, Interpreter.Options().apply { setNumThreads(4) })
            }.onFailure { Log.w(TAG, "Cannot load ${spec.asset}", it) }.getOrNull() ?: continue
            // U2-Net-P has seven side outputs; the fused mask is the one named "...:0".
            var outIdx = 0
            if (interp.outputTensorCount > 1) {
                outIdx = min(3, interp.outputTensorCount - 1)
                for (i in 0 until interp.outputTensorCount) {
                    if (runCatching { interp.getOutputTensor(i).name() }.getOrDefault("").endsWith(":0")) {
                        outIdx = i
                        break
                    }
                }
            }
            cachedInterpreter = interp
            cachedSpec = spec
            cachedOutputIndex = outIdx
            return interp to spec
        }
        error("no segmentation model could be loaded")
    }

    /** Memory-maps an uncompressed asset (Settings keeps .tflite uncompressed). */
    private fun mapAsset(context: Context, path: String): ByteBuffer =
        context.assets.openFd(path).use { afd ->
            FileInputStream(afd.fileDescriptor).use { fis ->
                fis.channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.declaredLength)
            }
        }
}
