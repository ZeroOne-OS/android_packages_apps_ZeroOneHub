/*
 * SPDX-FileCopyrightText: 2027 bezke
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.hardware.display.AmbientDisplayConfiguration
import android.net.Uri
import android.os.UserHandle
import android.provider.Settings
import android.util.Log
import android.util.Size
import android.view.WindowManager
import com.android.internal.graphics.AmbientLook
import com.android.internal.graphics.AmbientPhoto
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/** The files behind the picture on the always-on display: the user's own photo and the cutout. */
internal object AmbientPictures {
    private const val TAG = "AmbientPictures"
    private const val JPEG_QUALITY = 93
    /** With less than this the model has only found specks. */
    private const val MIN_SUBJECT = 0.01f

    /** Settings that make sense on another phone, which has neither the photo nor the cutout. */
    val BACKUP_KEYS: List<String> =
        AmbientLook.KEYS.toList() -
            setOf(
                Settings.System.AMBIENT_PICTURE_SOURCE,
                Settings.System.AMBIENT_PICTURE_SUBJECT,
                Settings.System.AMBIENT_PICTURE_REVISION,
            )

    /** Of the screen when it is upright, in pixels. */
    fun screenSize(context: Context): Size {
        val bounds = context.getSystemService(WindowManager::class.java)!!.maximumWindowMetrics.bounds
        return Size(min(bounds.width(), bounds.height()), max(bounds.width(), bounds.height()))
    }

    fun hasOwnPhoto(): Boolean = File(AmbientLook.DIRECTORY, AmbientLook.OWN_FILE).isFile

    /** Keeps a copy of a picture, cut to the screen, and chooses it. */
    fun useOwnPhoto(context: Context, uri: Uri): Boolean {
        val screen = screenSize(context)
        val photo = runCatching { decode(context, uri, screen) }
            .onFailure { Log.w(TAG, "Cannot read the picture", it) }
            .getOrNull() ?: return false
        val cut = Bitmap.createBitmap(screen.width, screen.height, Bitmap.Config.ARGB_8888)
        val scale = max(screen.width / photo.width.toFloat(), screen.height / photo.height.toFloat())
        val x = (screen.width - photo.width * scale) / 2
        val y = (screen.height - photo.height * scale) / 2
        Canvas(cut).drawBitmap(
            photo,
            null,
            RectF(x, y, x + photo.width * scale, y + photo.height * scale),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        photo.recycle()
        val isSaved = write(cut, AmbientLook.OWN_FILE, Bitmap.CompressFormat.JPEG, JPEG_QUALITY)
        cut.recycle()
        if (!isSaved) return false
        // A cutout of the photo before this one does not fit any more
        if (AmbientLook.read(context.contentResolver).subject == AmbientLook.SUBJECT_OF_OWN) {
            writeSysInt(context, Settings.System.AMBIENT_PICTURE_SUBJECT, AmbientLook.NO_SUBJECT)
        }
        writeSysInt(context, Settings.System.AMBIENT_PICTURE_SOURCE, AmbientLook.SOURCE_OWN)
        addRevision(context)
        return true
    }

    /** ImageDecoder turns photos the right way up, which BitmapFactory does not. */
    private fun decode(context: Context, uri: Uri, screen: Size): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSampleSize(
                min(info.size.width / screen.width, info.size.height / screen.height).coerceAtLeast(1),
            )
        }

    /** Cuts the subject out of the photo that [look] shows. Takes a second or so. */
    fun cutOutSubject(context: Context, look: AmbientLook): Boolean {
        val screen = screenSize(context)
        val id = AmbientPhoto.getId(context, look.source)
        if (id == AmbientLook.NO_SUBJECT) return false
        val width = AmbientPhoto.getWidth(screen.width)
        val photo = AmbientPhoto.read(context, look.source, width, screen.height * width / screen.width)
            ?: return false
        val found = LockStudioAiSegmenter.segmentSubject(context, photo) as? LockStudioAiSegmenter.Result.Success
        if (found == null || found.foregroundRatio < MIN_SUBJECT) {
            photo.recycle()
            return false
        }
        val subject = Bitmap.createBitmap(photo.width, photo.height, Bitmap.Config.ARGB_8888)
        val area = RectF(0f, 0f, photo.width.toFloat(), photo.height.toFloat())
        Canvas(subject).apply {
            drawBitmap(photo, null, area, null)
            val mask = Paint(Paint.FILTER_BITMAP_FLAG)
            mask.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            drawBitmap(found.maskBitmap, null, area, mask)
        }
        photo.recycle()
        found.maskBitmap.recycle()
        val isSaved = write(subject, AmbientLook.SUBJECT_FILE, Bitmap.CompressFormat.PNG, 100)
        subject.recycle()
        if (!isSaved) return false
        writeSysInt(context, Settings.System.AMBIENT_PICTURE_SUBJECT, id)
        addRevision(context)
        return true
    }

    private fun addRevision(context: Context) {
        val revision = AmbientLook.read(context.contentResolver).revision
        writeSysInt(context, Settings.System.AMBIENT_PICTURE_REVISION, revision + 1)
    }

    /** Never leaves half a file behind, since SystemUI can read it at any time. */
    private fun write(bitmap: Bitmap, name: String, format: Bitmap.CompressFormat, quality: Int): Boolean {
        val part = File(AmbientLook.DIRECTORY, "$name.part")
        return runCatching {
            FileOutputStream(part).use {
                check(bitmap.compress(format, quality, it)) { "Cannot write the picture" }
                it.fd.sync()
            }
            // SystemUI is another user of the system
            check(part.setReadable(true, false)) { "Cannot share the picture" }
            check(part.renameTo(File(AmbientLook.DIRECTORY, name))) { "Cannot replace the picture" }
            true
        }.onFailure {
            Log.e(TAG, "Cannot save $name", it)
            part.delete()
        }.getOrDefault(false)
    }

    // --- The always-on display itself ----------------------------------------------------------

    fun isAlwaysOn(context: Context): Boolean =
        AmbientDisplayConfiguration(context).alwaysOnEnabledSetting(UserHandle.myUserId())

    fun setAlwaysOn(context: Context, on: Boolean) {
        Settings.Secure.putInt(context.contentResolver, Settings.Secure.DOZE_ALWAYS_ON, if (on) 1 else 0)
    }

    /** The dim wallpaper that Android shows there by itself. */
    fun hasDimWallpaper(context: Context): Boolean =
        Settings.Secure.getInt(context.contentResolver, Settings.Secure.DOZE_ALWAYS_ON_WALLPAPER_ENABLED, 1) == 1

    fun setDimWallpaper(context: Context, on: Boolean) {
        Settings.Secure.putInt(
            context.contentResolver, Settings.Secure.DOZE_ALWAYS_ON_WALLPAPER_ENABLED, if (on) 1 else 0,
        )
    }
}
