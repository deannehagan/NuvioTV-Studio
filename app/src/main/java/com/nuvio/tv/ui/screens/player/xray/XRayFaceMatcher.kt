package com.nuvio.tv.ui.screens.player.xray

import android.content.Context
import android.graphics.Bitmap
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.nuvio.tv.domain.model.MetaCastMember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import org.opencv.objdetect.FaceDetectorYN
import org.opencv.objdetect.FaceRecognizerSF
import kotlin.coroutines.coroutineContext

private const val MAX_GALLERY_SIZE = 40
private const val MAX_FACES_PER_FRAME = 8
private const val DETECTION_SCORE = 0.8f

/**
 * Names the faces in a video frame, choosing only among the given cast: a face that does not match
 * one of their profile photos stays unnamed. Everything runs on the device.
 */
internal object XRayFaceMatcher {
    // The OpenCV objects are not thread safe.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val dispatcher = Dispatchers.Default.limitedParallelism(1)

    private var detector: FaceDetectorYN? = null
    private var recognizer: FaceRecognizerSF? = null

    /** Feature per profile photo URL; an empty Mat marks a photo with no usable face. */
    private val gallery = object : LinkedHashMap<String, Mat>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Mat>?) = size > 200
    }

    /** The cast members visible in [frame], ordered left to right. */
    suspend fun match(context: Context, frame: Bitmap, cast: List<MetaCastMember>): List<MetaCastMember> =
        withContext(dispatcher) {
            load(context)
            val faces = features(frame)
            if (faces.isEmpty()) return@withContext emptyList()

            val known = cast.filter { !it.photo.isNullOrBlank() }
                .take(MAX_GALLERY_SIZE)
                .mapNotNull { member ->
                    coroutineContext.ensureActive()
                    galleryFeature(context, member.photo!!)?.let { member to it }
                }
            val recognizer = requireNotNull(recognizer)
            val scores = faces.map { face ->
                FloatArray(known.size) { index ->
                    recognizer.match(face.feature, known[index].second, FaceRecognizerSF.FR_COSINE).toFloat()
                }
            }
            val assigned = assignFacesToCast(scores)
            faces.indices.sortedBy { faces[it].left }
                .mapNotNull { face -> assigned[face]?.let { known[it].first } }
                .also { faces.forEach { it.feature.release() } }
        }

    private fun load(context: Context) {
        if (detector != null && recognizer != null) return
        check(OpenCVLoader.initLocal()) { "OpenCV could not be loaded" }
        detector = FaceDetectorYN.create(
            XRayModels.detectorFile(context).absolutePath,
            "",
            Size(320.0, 320.0),
            DETECTION_SCORE,
            0.3f,
            MAX_FACES_PER_FRAME * 4
        )
        recognizer = FaceRecognizerSF.create(XRayModels.recognizerFile(context).absolutePath, "")
    }

    private class Face(val left: Float, val area: Float, val feature: Mat)

    /** The largest faces in [bitmap] with their recognition features. */
    private fun features(bitmap: Bitmap): List<Face> {
        val detector = requireNotNull(detector)
        val recognizer = requireNotNull(recognizer)
        val rgba = Mat()
        val bgr = Mat()
        val found = Mat()
        try {
            Utils.bitmapToMat(bitmap, rgba)
            Imgproc.cvtColor(rgba, bgr, Imgproc.COLOR_RGBA2BGR)
            detector.inputSize = bgr.size()
            detector.detect(bgr, found)
            // Each row: x, y, width, height, five landmarks, score.
            return (0 until found.rows())
                .sortedByDescending { found.get(it, 2)[0] * found.get(it, 3)[0] }
                .take(MAX_FACES_PER_FRAME)
                .map { row ->
                    val aligned = Mat()
                    val feature = Mat()
                    val box = found.row(row)
                    recognizer.alignCrop(bgr, box, aligned)
                    recognizer.feature(aligned, feature)
                    val face = Face(
                        left = found.get(row, 0)[0].toFloat(),
                        area = (found.get(row, 2)[0] * found.get(row, 3)[0]).toFloat(),
                        // feature() reuses its output buffer between calls.
                        feature = feature.clone()
                    )
                    aligned.release()
                    feature.release()
                    box.release()
                    face
                }
        } finally {
            rgba.release()
            bgr.release()
            found.release()
        }
    }

    private suspend fun galleryFeature(context: Context, url: String): Mat? {
        gallery[url]?.let { return it.takeUnless(Mat::empty) }
        val request = ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false)
            .build()
        val image = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image
            ?: return null // A failed load is retried next time.
        val bitmap = image.toBitmap().let {
            if (it.config == Bitmap.Config.ARGB_8888) it else it.copy(Bitmap.Config.ARGB_8888, false)
        }
        val faces = features(bitmap)
        val main = faces.maxByOrNull { it.area }
        faces.filter { it !== main }.forEach { it.feature.release() }
        val feature = main?.feature ?: Mat()
        gallery[url] = feature
        return feature.takeUnless(Mat::empty)
    }
}
