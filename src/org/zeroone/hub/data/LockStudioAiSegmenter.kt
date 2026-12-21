/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.util.Log
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import org.tensorflow.lite.Interpreter
import org.zeroone.hub.R

/**
 * On-device universal subject segmentation powered by U2-Net-P (Apache-2.0, 4.4 MB TFLite)
 * enhanced with:
 *   1. Aspect-ratio preserving square letterbox padding (prevents 9:20 vertical squash distortion).
 *   2. Exterior-sky flood-fill interior hole closing (eliminates mist/cloud/low-contrast holes
 *      inside mountains, buildings, clothing, and portraits).
 *   3. Isolated small-island speckle removal (prevents stray clouds from chopping clock digits).
 *   4. Edge-aware O(N) Fast Guided Image Filter guided by the high-resolution wallpaper luminance
 *      so silhouettes snap crisply to real pixel edges with zero blurry halo.
 */
object LockStudioAiSegmenter {
    private const val TAG = "LockStudioAiSegmenter"
    private const val MODEL_ASSET = "models/u2netp.tflite"
    private const val INPUT_SIZE = 320
    private const val NUM_PIXELS = INPUT_SIZE * INPUT_SIZE
    private const val GUIDE_MAX_DIM = 720

    // Standard ImageNet normalization used by U2-Net-P
    private const val MEAN_R = 0.485f
    private const val MEAN_G = 0.456f
    private const val MEAN_B = 0.406f
    private const val STD_R = 0.229f
    private const val STD_G = 0.224f
    private const val STD_B = 0.225f

    private val lock = Any()
    private var cachedInterpreter: Interpreter? = null
    private var cachedFusedOutputIndex: Int = 3

    sealed interface Result {
        data class Success(
            val maskBitmap: Bitmap,
            val foregroundRatio: Float,
            val elapsedMs: Long,
        ) : Result

        data class Failure(val message: String) : Result
    }

    /** Releases native TFLite interpreter buffers when Lock Studio exits. */
    fun release() {
        synchronized(lock) {
            runCatching { cachedInterpreter?.close() }
            cachedInterpreter = null
        }
    }

    /**
     * Runs enhanced U2-Net-P + Guided-Filter segmentation on [source] and returns a clean
     * white-on-transparent alpha mask at [outWidth] x [outHeight].
     *
     * @param sensitivity 0f (strict/tight subject) .. 1f (generous/wide subject); default 0.5f.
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
                val interpreter = getOrCreateInterpreter(context)
                val fusedIdx = cachedFusedOutputIndex

                // 1. Aspect-preserving centered letterbox into 320x320 with edge-replicated border
                //    so tall 9:20 wallpapers are never horizontally squashed before U2-Net-P.
                val srcW = source.width.coerceAtLeast(1)
                val srcH = source.height.coerceAtLeast(1)
                val fitScale = INPUT_SIZE.toFloat() / max(srcW, srcH).toFloat()
                val roiW = (srcW * fitScale).roundToInt().coerceIn(1, INPUT_SIZE)
                val roiH = (srcH * fitScale).roundToInt().coerceIn(1, INPUT_SIZE)
                val padX = (INPUT_SIZE - roiW) / 2
                val padY = (INPUT_SIZE - roiH) / 2

                val letterbox = Bitmap.createBitmap(INPUT_SIZE, INPUT_SIZE, Bitmap.Config.ARGB_8888)
                val lbCanvas = Canvas(letterbox)
                val lbPaint = Paint(Paint.FILTER_BITMAP_FLAG)
                val dstRect = Rect(padX, padY, padX + roiW, padY + roiH)
                lbCanvas.drawBitmap(source, null, dstRect, lbPaint)
                // Replicate nearest border pixels into letterbox margins to avoid artificial black edges
                if (padX > 0) {
                    val leftSrc = Rect(0, 0, max(1, srcW / 32), srcH)
                    val rightSrc = Rect(srcW - max(1, srcW / 32), 0, srcW, srcH)
                    lbCanvas.drawBitmap(source, leftSrc, Rect(0, padY, padX, padY + roiH), lbPaint)
                    lbCanvas.drawBitmap(source, rightSrc, Rect(padX + roiW, padY, INPUT_SIZE, padY + roiH), lbPaint)
                }
                if (padY > 0) {
                    val topSrc = Rect(0, 0, srcW, max(1, srcH / 32))
                    val botSrc = Rect(0, srcH - max(1, srcH / 32), srcW, srcH)
                    lbCanvas.drawBitmap(source, topSrc, Rect(0, 0, INPUT_SIZE, padY), lbPaint)
                    lbCanvas.drawBitmap(source, botSrc, Rect(0, padY + roiH, INPUT_SIZE, INPUT_SIZE), lbPaint)
                }

                val pixels = IntArray(NUM_PIXELS)
                letterbox.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
                letterbox.recycle()

                var maxChannel = 1
                for (i in 0 until NUM_PIXELS) {
                    val p = pixels[i]
                    val r = (p ushr 16) and 0xFF
                    val g = (p ushr 8) and 0xFF
                    val b = p and 0xFF
                    if (r > maxChannel) maxChannel = r
                    if (g > maxChannel) maxChannel = g
                    if (b > maxChannel) maxChannel = b
                }
                val invMax = 1f / maxChannel.toFloat()

                val inputBuf = ByteBuffer.allocateDirect(NUM_PIXELS * 3 * 4)
                    .order(ByteOrder.nativeOrder())
                for (i in 0 until NUM_PIXELS) {
                    val p = pixels[i]
                    val r = (((p ushr 16) and 0xFF) * invMax - MEAN_R) / STD_R
                    val g = (((p ushr 8) and 0xFF) * invMax - MEAN_G) / STD_G
                    val b = ((p and 0xFF) * invMax - MEAN_B) / STD_B
                    inputBuf.putFloat(r)
                    inputBuf.putFloat(g)
                    inputBuf.putFloat(b)
                }
                inputBuf.rewind()

                // 2. Allocate output buffers for all 7 U2-Net-P side outputs (d0..d6)
                val outCount = interpreter.outputTensorCount.coerceAtLeast(1)
                val outBuffers = Array(outCount) {
                    ByteBuffer.allocateDirect(NUM_PIXELS * 4).order(ByteOrder.nativeOrder())
                }
                val outMap = HashMap<Int, Any>(outCount)
                for (i in 0 until outCount) {
                    outMap[i] = outBuffers[i]
                }

                // 3. Execute on-device inference (XNNPACK 4 threads)
                interpreter.runForMultipleInputsOutputs(arrayOf(inputBuf), outMap)

                // 4. Extract ROI saliency map from fused output d0
                val d0Buf = outBuffers[fusedIdx.coerceIn(0, outCount - 1)]
                d0Buf.rewind()
                val fullProbs = FloatArray(NUM_PIXELS)
                for (i in 0 until NUM_PIXELS) {
                    fullProbs[i] = d0Buf.getFloat()
                }

                val roiN = roiW * roiH
                val roiProbs = FloatArray(roiN)
                var minV = Float.POSITIVE_INFINITY
                var maxV = Float.NEGATIVE_INFINITY
                for (y in 0 until roiH) {
                    val srcRow = (y + padY) * INPUT_SIZE + padX
                    val dstRow = y * roiW
                    for (x in 0 until roiW) {
                        val v = fullProbs[srcRow + x]
                        roiProbs[dstRow + x] = v
                        if (v < minV) minV = v
                        if (v > maxV) maxV = v
                    }
                }

                val span = maxV - minV
                if (span < 1e-4f || span.isNaN() || span.isInfinite()) {
                    return@synchronized Result.Failure(
                        context.getString(R.string.ls_no_distinct_foreground_subject_found)
                    )
                }

                // Normalize ROI probabilities to [0, 1]
                val normProb = FloatArray(roiN)
                for (i in 0 until roiN) {
                    normProb[i] = ((roiProbs[i] - minV) / span).coerceIn(0f, 1f)
                }

                // 5. Exterior-sky flood-fill interior hole closing + small-island noise removal
                val threshold = (0.56f - sensitivity.coerceIn(0f, 1f) * 0.28f).coerceIn(0.22f, 0.62f)
                val cleanedProb = cleanAndFillMask(normProb, roiW, roiH, threshold)

                // 6. Upscale cleaned probability mask & run Edge-Aware Fast Guided Image Filter
                //    against the high-res wallpaper luminance so edges snap crisply to rocks/hair.
                val guideScale = min(1f, GUIDE_MAX_DIM.toFloat() / max(srcW, srcH).toFloat())
                val gw = (srcW * guideScale).roundToInt().coerceIn(64, GUIDE_MAX_DIM)
                val gh = (srcH * guideScale).roundToInt().coerceIn(64, GUIDE_MAX_DIM)

                val guideBmp = Bitmap.createScaledBitmap(source, gw, gh, true)
                val guidePixels = IntArray(gw * gh)
                guideBmp.getPixels(guidePixels, 0, gw, 0, 0, gw, gh)
                if (guideBmp !== source) guideBmp.recycle()

                val guideLuma = FloatArray(gw * gh)
                for (i in guidePixels.indices) {
                    val p = guidePixels[i]
                    val r = ((p ushr 16) and 0xFF) * (1f / 255f)
                    val g = ((p ushr 8) and 0xFF) * (1f / 255f)
                    val b = (p and 0xFF) * (1f / 255f)
                    guideLuma[i] = 0.299f * r + 0.587f * g + 0.114f * b
                }

                val coarseMask = bilinearUpsample(cleanedProb, roiW, roiH, gw, gh)
                val refined = fastGuidedFilter(
                    guide = guideLuma,
                    src = coarseMask,
                    w = gw,
                    h = gh,
                    radius = max(4, min(gw, gh) / 60),
                    eps = 0.0025f,
                )

                // Tight S-curve matte after guided edge alignment -> razor-sharp anti-aliased cutout
                val softHalf = 0.075f
                val low = max(0.03f, threshold - softHalf)
                val high = min(0.97f, threshold + softHalf)
                val invBand = 1f / (high - low).coerceAtLeast(0.04f)

                val outPixels = IntArray(gw * gh)
                var fgCount = 0
                for (i in refined.indices) {
                    val t = ((refined[i] - low) * invBand).coerceIn(0f, 1f)
                    val smooth = t * t * (3f - 2f * t)
                    val alpha = (smooth * 255f + 0.5f).toInt().coerceIn(0, 255)
                    if (alpha >= 128) fgCount++
                    outPixels[i] = AndroidColor.argb(alpha, 255, 255, 255)
                }

                val midMask = Bitmap.createBitmap(gw, gh, Bitmap.Config.ARGB_8888)
                midMask.setPixels(outPixels, 0, gw, 0, 0, gw, gh)

                val targetW = outWidth.coerceAtLeast(64)
                val targetH = outHeight.coerceAtLeast(64)
                val finalMask = if (targetW == gw && targetH == gh) {
                    midMask
                } else {
                    Bitmap.createScaledBitmap(midMask, targetW, targetH, true).also {
                        midMask.recycle()
                    }
                }

                val elapsed = System.currentTimeMillis() - t0
                val fgRatio = fgCount.toFloat() / (gw * gh).toFloat()
                Log.i(TAG, "U2-Net-P + GuidedFilter cutout in ${elapsed}ms (fg=${(fgRatio * 100).toInt()}%, guide=${gw}x${gh})")
                Result.Success(finalMask, fgRatio, elapsed)
            } catch (t: Throwable) {
                Log.e(TAG, "AI subject segmentation failed", t)
                Result.Failure(context.getString(R.string.ls_ai_cutout_failed, t.message ?: t.javaClass.simpleName))
            }
        }
    }

    /**
     * Closes interior holes (e.g., mist/clouds/low-contrast areas inside mountains or clothing)
     * via exterior-sky flood fill and removes tiny stray foreground noise islands.
     */
    private fun cleanAndFillMask(prob: FloatArray, w: Int, h: Int, threshold: Float): FloatArray {
        val n = w * h
        val bgThresh = (threshold - 0.08f).coerceAtLeast(0.12f)
        val exterior = BooleanArray(n)
        val queue = IntArray(n)
        var head = 0
        var tail = 0

        fun seed(idx: Int) {
            if (!exterior[idx] && prob[idx] < bgThresh) {
                exterior[idx] = true
                queue[tail++] = idx
            }
        }

        // Seed exterior background from top edge and upper 75% of left/right edges (sky region)
        for (x in 0 until w) seed(x)
        val sideLimit = (h * 0.78f).toInt().coerceAtMost(h)
        for (y in 0 until sideLimit) {
            seed(y * w)
            seed(y * w + (w - 1))
        }

        while (head < tail) {
            val cur = queue[head++]
            val cx = cur % w
            val cy = cur / w
            if (cx > 0) seed(cur - 1)
            if (cx + 1 < w) seed(cur + 1)
            if (cy > 0) seed(cur - w)
            if (cy + 1 < h) seed(cur + w)
        }

        // Any pixel unreachable from the exterior sky is either solid foreground or an interior hole
        val binary = BooleanArray(n)
        for (i in 0 until n) {
            binary[i] = !exterior[i]
        }

        // Remove tiny isolated foreground speckles (< 1.2% of image area) so stray clouds don't cut the clock
        val visited = BooleanArray(n)
        val minArea = max(16, (n * 0.012f).toInt())
        val compBuf = IntArray(n)
        for (i in 0 until n) {
            if (!binary[i] || visited[i]) continue
            var cHead = 0
            var cTail = 0
            visited[i] = true
            compBuf[cTail++] = i
            while (cHead < cTail) {
                val cur = compBuf[cHead++]
                val cx = cur % w
                val cy = cur / w
                if (cx > 0 && binary[cur - 1] && !visited[cur - 1]) {
                    visited[cur - 1] = true; compBuf[cTail++] = cur - 1
                }
                if (cx + 1 < w && binary[cur + 1] && !visited[cur + 1]) {
                    visited[cur + 1] = true; compBuf[cTail++] = cur + 1
                }
                if (cy > 0 && binary[cur - w] && !visited[cur - w]) {
                    visited[cur - w] = true; compBuf[cTail++] = cur - w
                }
                if (cy + 1 < h && binary[cur + w] && !visited[cur + w]) {
                    visited[cur + w] = true; compBuf[cTail++] = cur + w
                }
            }
            if (cTail < minArea) {
                for (k in 0 until cTail) {
                    binary[compBuf[k]] = false
                }
            }
        }

        val out = FloatArray(n)
        for (i in 0 until n) {
            out[i] = if (binary[i]) {
                // Solidly fill interior holes while keeping soft boundary confidence near edges
                max(prob[i], 0.94f)
            } else {
                min(prob[i], bgThresh * 0.45f)
            }
        }
        return out
    }

    private fun bilinearUpsample(src: FloatArray, sw: Int, sh: Int, dw: Int, dh: Int): FloatArray {
        val dst = FloatArray(dw * dh)
        val sxScale = (sw - 1).toFloat() / max(1, dw - 1).toFloat()
        val syScale = (sh - 1).toFloat() / max(1, dh - 1).toFloat()
        for (y in 0 until dh) {
            val fy = y * syScale
            val y0 = fy.toInt().coerceIn(0, sh - 1)
            val y1 = min(y0 + 1, sh - 1)
            val wy = fy - y0
            val r0 = y0 * sw
            val r1 = y1 * sw
            val dRow = y * dw
            for (x in 0 until dw) {
                val fx = x * sxScale
                val x0 = fx.toInt().coerceIn(0, sw - 1)
                val x1 = min(x0 + 1, sw - 1)
                val wx = fx - x0
                val top = src[r0 + x0] * (1f - wx) + src[r0 + x1] * wx
                val bot = src[r1 + x0] * (1f - wx) + src[r1 + x1] * wx
                dst[dRow + x] = top * (1f - wy) + bot * wy
            }
        }
        return dst
    }

    /**
     * O(N) Edge-Aware Guided Image Filter (He et al.): aligns soft mask transitions directly
     * with high-resolution luminance boundaries in [guide].
     */
    private fun fastGuidedFilter(
        guide: FloatArray,
        src: FloatArray,
        w: Int,
        h: Int,
        radius: Int,
        eps: Float,
    ): FloatArray {
        val n = w * h
        val meanI = boxFilter(guide, w, h, radius)
        val meanP = boxFilter(src, w, h, radius)

        val ii = FloatArray(n) { guide[it] * guide[it] }
        val ip = FloatArray(n) { guide[it] * src[it] }
        val meanII = boxFilter(ii, w, h, radius)
        val meanIP = boxFilter(ip, w, h, radius)

        val a = FloatArray(n)
        val b = FloatArray(n)
        for (i in 0 until n) {
            val varI = (meanII[i] - meanI[i] * meanI[i]).coerceAtLeast(0f)
            val covIP = meanIP[i] - meanI[i] * meanP[i]
            val ai = covIP / (varI + eps)
            a[i] = ai
            b[i] = meanP[i] - ai * meanI[i]
        }

        val meanA = boxFilter(a, w, h, radius)
        val meanB = boxFilter(b, w, h, radius)
        return FloatArray(n) { (meanA[it] * guide[it] + meanB[it]).coerceIn(0f, 1f) }
    }

    /** Separable O(N) sliding-window box filter (horizontal then vertical). */
    private fun boxFilter(src: FloatArray, w: Int, h: Int, r: Int): FloatArray {
        val tmp = FloatArray(w * h)
        val dst = FloatArray(w * h)
        // Horizontal pass
        for (y in 0 until h) {
            val row = y * w
            var sum = 0f
            val initEnd = min(r, w - 1)
            for (x in 0..initEnd) sum += src[row + x]
            for (x in 0 until w) {
                val left = max(0, x - r)
                val right = min(w - 1, x + r)
                tmp[row + x] = sum / (right - left + 1).toFloat()
                if (x - r >= 0) sum -= src[row + x - r]
                if (x + r + 1 < w) sum += src[row + x + r + 1]
            }
        }
        // Vertical pass
        for (x in 0 until w) {
            var sum = 0f
            val initEnd = min(r, h - 1)
            for (y in 0..initEnd) sum += tmp[y * w + x]
            for (y in 0 until h) {
                val top = max(0, y - r)
                val bot = min(h - 1, y + r)
                dst[y * w + x] = sum / (bot - top + 1).toFloat()
                if (y - r >= 0) sum -= tmp[(y - r) * w + x]
                if (y + r + 1 < h) sum += tmp[(y + r + 1) * w + x]
            }
        }
        return dst
    }

    private fun getOrCreateInterpreter(context: Context): Interpreter {
        cachedInterpreter?.let { return it }
        val modelBuffer = loadModelBuffer(context)
        val options = Interpreter.Options().apply {
            setNumThreads(4)
        }
        val interp = Interpreter(modelBuffer, options)

        // Locate primary fused mask output ("PartitionedCall:0" / signature output "1959")
        var fusedIdx = 3.coerceAtMost((interp.outputTensorCount - 1).coerceAtLeast(0))
        for (i in 0 until interp.outputTensorCount) {
            val name = runCatching { interp.getOutputTensor(i).name() }.getOrDefault("")
            if (name.endsWith(":0")) {
                fusedIdx = i
                break
            }
        }
        cachedFusedOutputIndex = fusedIdx
        cachedInterpreter = interp
        return interp
    }

    private fun loadModelBuffer(context: Context): ByteBuffer {
        runCatching {
            context.assets.openFd(MODEL_ASSET).use { afd ->
                FileInputStream(afd.fileDescriptor).use { fis ->
                    return fis.channel.map(
                        FileChannel.MapMode.READ_ONLY,
                        afd.startOffset,
                        afd.declaredLength,
                    )
                }
            }
        }
        context.assets.open(MODEL_ASSET).use { input ->
            val bytes = input.readBytes()
            return ByteBuffer.allocateDirect(bytes.size)
                .order(ByteOrder.nativeOrder())
                .apply {
                    put(bytes)
                    rewind()
                }
        }
    }
}
