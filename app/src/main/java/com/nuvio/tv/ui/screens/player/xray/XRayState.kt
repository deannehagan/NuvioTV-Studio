package com.nuvio.tv.ui.screens.player.xray

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.nuvio.tv.domain.model.MetaCastMember
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class XRayStatus {
    /** The models are not on the device; the user can ask for them. */
    AVAILABLE,
    DOWNLOADING,
    DOWNLOAD_FAILED,
    SCANNING,
    /** [XRayUiState.cast] holds the actors in the paused frame. */
    IN_SCENE,
    /** Nothing to name, or no frame to look at: [XRayUiState.cast] is the episode's cast. */
    EPISODE_CAST
}

internal data class XRayUiState(
    val status: XRayStatus,
    val cast: List<MetaCastMember>,
    val downloadProgress: Float = 0f,
    val onDownload: () -> Unit = {}
)

/**
 * Drives X-Ray for one pause. [episodeCast] is asked for while paused; [fallbackCast] stands in
 * when it has nothing. [videoView] is the surface showing the paused frame.
 */
@Composable
internal fun rememberXRayState(
    active: Boolean,
    episodeKey: String,
    fallbackCast: List<MetaCastMember>,
    episodeCast: suspend () -> List<MetaCastMember>,
    videoView: () -> View?
): XRayUiState {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var cast by remember(episodeKey) { mutableStateOf<List<MetaCastMember>?>(null) }
    var status by remember(episodeKey) { mutableStateOf(XRayStatus.EPISODE_CAST) }
    var inScene by remember(episodeKey) { mutableStateOf<List<MetaCastMember>>(emptyList()) }
    var progress by remember { mutableFloatStateOf(0f) }
    var downloading by remember { mutableStateOf(false) }
    var downloadFailed by remember { mutableStateOf(false) }
    var downloads by remember { mutableIntStateOf(0) }

    LaunchedEffect(active, episodeKey, downloads, fallbackCast) {
        if (!active) {
            status = XRayStatus.EPISODE_CAST
            return@LaunchedEffect
        }
        val people = cast ?: episodeCast().ifEmpty { null }?.also { cast = it } ?: fallbackCast
        if (people.none { !it.photo.isNullOrBlank() }) return@LaunchedEffect
        if (!XRayModels.isDownloaded(context)) {
            status = XRayStatus.AVAILABLE
            return@LaunchedEffect
        }
        status = XRayStatus.SCANNING
        status = try {
            // Right as the pause screen appears, the surface can still be mid-transition (the
            // decoder settling on the frozen frame, or the view briefly resized), so an
            // immediate capture can come back empty even though a frame is there a moment
            // later. Give it a beat, then retry a couple of times before giving up — this is
            // the main reason X-Ray would silently fall back to the generic episode cast.
            delay(150)
            var frame = captureVideoFrame(videoView())
            var attempt = 0
            while (frame == null && attempt < 2) {
                delay(120)
                frame = captureVideoFrame(videoView())
                attempt++
            }
            inScene = if (frame == null) emptyList() else XRayFaceMatcher.match(context, frame, people)
            if (inScene.isEmpty()) XRayStatus.EPISODE_CAST else XRayStatus.IN_SCENE
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            android.util.Log.w("XRay", "Face matching failed", e)
            XRayStatus.EPISODE_CAST
        }
    }

    val download: () -> Unit = {
        if (!downloading) {
            downloading = true
            downloadFailed = false
            // Outlives the pause screen being dismissed, but not the player.
            scope.launch {
                try {
                    XRayModels.download(context) { progress = it }
                    downloads++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.w("XRay", "Model download failed", e)
                    downloadFailed = true
                } finally {
                    downloading = false
                }
            }
        }
    }

    val shownStatus = when {
        downloading -> XRayStatus.DOWNLOADING
        downloadFailed && status == XRayStatus.AVAILABLE -> XRayStatus.DOWNLOAD_FAILED
        else -> status
    }
    return XRayUiState(
        status = shownStatus,
        cast = if (shownStatus == XRayStatus.IN_SCENE) inScene else cast ?: fallbackCast,
        downloadProgress = progress,
        onDownload = download
    )
}
