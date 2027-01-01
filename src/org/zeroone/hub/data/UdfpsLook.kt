/*
 * SPDX-FileCopyrightText: 2027 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.hardware.fingerprint.FingerprintManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.core.graphics.drawable.toBitmap
import java.io.File
import java.io.FileOutputStream
import org.xmlpull.v1.XmlPullParser

/**
 * The icon and the animation of the fingerprint sensor under the screen. Both are numbers, places in
 * an array of the packages UdfpsIcons and UdfpsAnimations. SystemUI draws them: UdfpsIconDrawable and
 * UdfpsAnimation in zeroone-sdk.
 */
object UdfpsLook {
    const val KEY_ICON = "udfps_icon"
    const val KEY_ICON_PICTURE = "udfps_icon_picture"
    const val KEY_ICON_AOD = "udfps_icon_aod"
    const val KEY_ANIMATION = "udfps_anim_style"
    const val KEY_SIZE = "udfps_anim_size"
    const val KEY_OFFSET = "udfps_anim_offset"

    /** [KEY_ICON] for the picture in [KEY_ICON_PICTURE] */
    const val OWN_PICTURE = -1

    private const val TAG = "UdfpsLook"
    private const val ICONS = "org.derpfest.udfps.icons"
    private const val ANIMATIONS = "org.derpfest.overlay.customization.udfps.animations"
    private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    private const val PICTURE_PX = 512

    /** As UdfpsFramePlayer of SystemUI plays them */
    private const val MIN_FRAME_MS = 16

    class Frame(val id: Int, val millis: Int)

    /** Whether the sensor is under the screen and this SystemUI knows all of the settings. */
    fun available(context: Context): Boolean = runCatching {
        Settings.System::class.java.getField("UDFPS_ICON_PICTURE")
        context.packageManager.getPackageInfo(ICONS, 0)
        context.packageManager.getPackageInfo(ANIMATIONS, 0)
        context.getSystemService(FingerprintManager::class.java)
            ?.sensorPropertiesInternal.orEmpty().any { it.isAnyUdfpsType }
    }.getOrDefault(false)

    private fun resources(context: Context, pkg: String): Resources =
        context.packageManager.getResourcesForApplication(pkg)

    private fun names(context: Context, pkg: String, array: String): List<String> = runCatching {
        val res = resources(context, pkg)
        res.getStringArray(res.getIdentifier(array, "array", pkg)).toList()
    }.onFailure { Log.w(TAG, "No $array in $pkg", it) }.getOrDefault(emptyList())

    fun icons(context: Context): List<String> = names(context, ICONS, "udfps_icons")

    fun animations(context: Context): List<String> = names(context, ANIMATIONS, "udfps_animation_styles")

    fun animationTitles(context: Context): List<String> = names(context, ANIMATIONS, "udfps_animation_titles")

    fun animationPreviews(context: Context): List<String> = names(context, ANIMATIONS, "udfps_animation_previews")

    fun icon(context: Context, name: String, px: Int): Bitmap? = picture(context, ICONS, name, px)

    fun animationPreview(context: Context, name: String, px: Int): Bitmap? = picture(context, ANIMATIONS, name, px)

    private fun picture(context: Context, pkg: String, name: String, px: Int): Bitmap? = runCatching {
        val res = resources(context, pkg)
        val id = res.getIdentifier(name, "drawable", pkg)
        // A vector is not for BitmapFactory
        if (id == 0) null else decode(res, id, px) ?: res.getDrawable(id, null).toBitmap(px, px)
    }.getOrNull()

    /** About [px] wide, some of the pictures have more than 2000 pixels on each side. */
    private fun decode(res: Resources, id: Int, px: Int): Bitmap? {
        val options = BitmapFactory.Options().apply {
            inScaled = false
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeResource(res, id, options)
        if (options.outWidth <= 0) return null
        options.inJustDecodeBounds = false
        options.inSampleSize = Integer.highestOneBit((options.outWidth / px).coerceAtLeast(1))
        return BitmapFactory.decodeResource(res, id, options)
    }

    fun frame(context: Context, frame: Frame, px: Int): Bitmap? =
        runCatching { decode(resources(context, ANIMATIONS), frame.id, px) }.getOrNull()

    /** The frames of an animation; none for the entry that stands for no animation. */
    fun frames(context: Context, name: String): List<Frame> = runCatching {
        val res = resources(context, ANIMATIONS)
        val id = res.getIdentifier(name, "drawable", ANIMATIONS)
        buildList {
            res.getXml(id).use { xml ->
                while (xml.next() != XmlPullParser.END_DOCUMENT) {
                    if (xml.eventType != XmlPullParser.START_TAG || xml.name != "item") continue
                    val frame = xml.getAttributeResourceValue(ANDROID_NS, "drawable", 0)
                    val millis = xml.getAttributeIntValue(ANDROID_NS, "duration", MIN_FRAME_MS)
                    if (frame != 0) add(Frame(frame, millis.coerceAtLeast(MIN_FRAME_MS)))
                }
            }
        }
    }.getOrDefault(emptyList())

    fun ownPicture(path: String): Bitmap? = runCatching { BitmapFactory.decodeFile(path) }.getOrNull()

    /**
     * Cuts a circle out of the middle of the picture, unless it is see-through already, and puts it
     * where SystemUI can read it, also before the first unlock. Each one gets a name of its own, so
     * that SystemUI notices the change.
     */
    fun savePicture(context: Context, uri: Uri): String? {
        val photo = LockStudioStore.decodeUriBitmap(context, uri, PICTURE_PX * 2) ?: return null
        val side = minOf(photo.width, photo.height)
        val square = Bitmap.createScaledBitmap(
            Bitmap.createBitmap(photo, (photo.width - side) / 2, (photo.height - side) / 2, side, side),
            PICTURE_PX, PICTURE_PX, true,
        )
        val icon = if (hasClearCorner(square)) square else circle(square)
        return runCatching {
            val dir = LockStudioConst.DATA_DIR.apply { mkdirs() }
            val file = File(dir, "$PICTURE_NAME${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { icon.compress(Bitmap.CompressFormat.PNG, 100, it) }
            file.setReadable(true, false)
            dir.listFiles { f -> f.name.startsWith(PICTURE_NAME) && f != file }?.forEach { it.delete() }
            file.absolutePath
        }.onFailure { Log.e(TAG, "Cannot save the picture", it) }.getOrNull()
    }

    private fun hasClearCorner(bitmap: Bitmap): Boolean =
        bitmap.hasAlpha() && bitmap.getPixel(2, 2) ushr 24 < 16

    private fun circle(square: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(square.width, square.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val r = square.width / 2f
        Canvas(out).drawCircle(r, r, r, paint)
        return out
    }

    private const val PICTURE_NAME = "fingerprint_icon_"
}
