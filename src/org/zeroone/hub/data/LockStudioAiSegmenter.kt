/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.util.Log
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.max
import kotlin.math.min
import org.tensorflow.lite.Interpreter

/**
 * On-device universal subject segmentation powered by U2-Net-P (Apache-2.0, 4.4 MB TFLite).
 * Works on any wallpaper subject (people, pets, anime, cars, buildings, products) completely
 * offline with zero network calls and zero GMS dependency.
 */
object LockStudioAiSegmenter {
    private const val TAG = "LockStudioAiSegmenter"
    private const val MODEL_ASSET = "models/u2netp.tflite"
    private const val INPUT_SIZE = 320
    private const val NUM_PIXELS = INPUT_SIZE * INPUT_SIZE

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
     * Runs U2-Net-P saliency segmentation on [source] and returns a white-on-transparent
     * alpha mask scaled smoothly to [outWidth] x [outHeight].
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

                // 1. Resize to 320x320 RGB and normalize exactly per U2-Net-P contract
                val resized = Bitmap.createScaledBitmap(source, INPUT_SIZE, INPUT_SIZE, true)
                val pixels = IntArray(NUM_PIXELS)
                resized.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
                if (resized !== source) resized.recycle()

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

                // 4. Min-max normalize fused saliency map (d0) & apply smooth soft-matte curve
                val d0Buf = outBuffers[fusedIdx.coerceIn(0, outCount - 1)]
                d0Buf.rewind()
                val probs = FloatArray(NUM_PIXELS)
                var minV = Float.POSITIVE_INFINITY
                var maxV = Float.NEGATIVE_INFINITY
                for (i in 0 until NUM_PIXELS) {
                    val v = d0Buf.getFloat()
                    probs[i] = v
                    if (v < minV) minV = v
                    if (v > maxV) maxV = v
                }

                val span = maxV - minV
                if (span < 1e-4f || span.isNaN() || span.isInfinite()) {
                    return@synchronized Result.Failure(
                        "No distinct foreground subject found. Use Brush or Magic Wand instead."
                    )
                }

                // Higher sensitivity lowers threshold so more of the subject is kept
                val threshold = (0.62f - sensitivity.coerceIn(0f, 1f) * 0.32f).coerceIn(0.26f, 0.66f)
                val softHalf = 0.13f
                val low = max(0.04f, threshold - softHalf)
                val high = min(0.96f, threshold + softHalf)
                val invBand = 1f / (high - low).coerceAtLeast(0.05f)

                val maskPixels = IntArray(NUM_PIXELS)
                var fgCount = 0
                for (i in 0 until NUM_PIXELS) {
                    val norm = (probs[i] - minV) / span
                    val t = ((norm - low) * invBand).coerceIn(0f, 1f)
                    // Cubic smoothstep keeps hair/fur/edges crisp without jagged stairs or gray halo
                    val smooth = t * t * (3f - 2f * t)
                    val alpha = (smooth * 255f + 0.5f).toInt().coerceIn(0, 255)
                    if (alpha >= 128) fgCount++
                    maskPixels[i] = AndroidColor.argb(alpha, 255, 255, 255)
                }

                val smallMask = Bitmap.createBitmap(INPUT_SIZE, INPUT_SIZE, Bitmap.Config.ARGB_8888)
                smallMask.setPixels(maskPixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)

                val targetW = outWidth.coerceAtLeast(64)
                val targetH = outHeight.coerceAtLeast(64)
                val finalMask = if (targetW == INPUT_SIZE && targetH == INPUT_SIZE) {
                    smallMask
                } else {
                    Bitmap.createScaledBitmap(smallMask, targetW, targetH, true).also {
                        smallMask.recycle()
                    }
                }

                val elapsed = System.currentTimeMillis() - t0
                val fgRatio = fgCount.toFloat() / NUM_PIXELS.toFloat()
                Log.i(TAG, "U2-Net-P segmented subject in ${elapsed}ms (fg=${(fgRatio * 100).toInt()}%, outIdx=$fusedIdx)")
                Result.Success(finalMask, fgRatio, elapsed)
            } catch (t: Throwable) {
                Log.e(TAG, "AI subject segmentation failed", t)
                Result.Failure("AI cutout failed: ${t.message ?: t.javaClass.simpleName}")
            }
        }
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
        // Prefer zero-copy mmap when .tflite is stored uncompressed in APK (-0 .tflite)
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
        // Fallback: copy into a direct ByteBuffer if APK asset was compressed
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
