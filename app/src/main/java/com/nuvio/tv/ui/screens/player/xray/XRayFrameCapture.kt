package com.nuvio.tv.ui.screens.player.xray

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

private const val CAPTURE_MAX_WIDTH = 1280

/**
 * A copy of the frame on screen in [videoView], or null when the device will not give one up
 * (protected content, some tunneled or HDR output paths).
 */
internal suspend fun captureVideoFrame(videoView: View?): Bitmap? {
    if (videoView == null || videoView.width <= 0 || videoView.height <= 0) return null
    val width = minOf(videoView.width, CAPTURE_MAX_WIDTH)
    val height = (videoView.height.toLong() * width / videoView.width).toInt().coerceAtLeast(1)
    return when (videoView) {
        is TextureView -> videoView.getBitmap(width, height)
        is SurfaceView -> {
            if (!videoView.holder.surface.isValid) return null
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            suspendCancellableCoroutine { continuation ->
                try {
                    PixelCopy.request(
                        videoView,
                        bitmap,
                        { result -> continuation.resume(bitmap.takeIf { result == PixelCopy.SUCCESS }) },
                        Handler(Looper.getMainLooper())
                    )
                } catch (_: IllegalArgumentException) {
                    continuation.resume(null)
                }
            }
        }
        else -> null
    }
}
