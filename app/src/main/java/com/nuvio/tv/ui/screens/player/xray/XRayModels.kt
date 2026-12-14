package com.nuvio.tv.ui.screens.player.xray

import android.content.Context
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlin.coroutines.coroutineContext

/**
 * The face detection and recognition models from the OpenCV model zoo (YuNet, MIT; SFace,
 * Apache 2.0). They are downloaded on request rather than shipped in the APK, and checked against
 * a pinned hash.
 */
internal object XRayModels {
    private class Model(val fileName: String, val path: String, val sizeBytes: Long, val sha256: String)

    private const val BASE_URL = "https://github.com/opencv/opencv_zoo/raw/main/models/"

    private val detector = Model(
        fileName = "face_detection_yunet_2023mar.onnx",
        path = "face_detection_yunet/face_detection_yunet_2023mar.onnx",
        sizeBytes = 232_589L,
        sha256 = "8f2383e4dd3cfbb4553ea8718107fc0423210dc964f9f4280604804ed2552fa4"
    )
    private val recognizer = Model(
        fileName = "face_recognition_sface_2021dec.onnx",
        path = "face_recognition_sface/face_recognition_sface_2021dec.onnx",
        sizeBytes = 38_696_353L,
        sha256 = "0ba9fbfa01b5270c96627c4ef784da859931e02f04419c829e83484087c34e79"
    )
    private val all = listOf(detector, recognizer)

    val downloadSizeMb: Int = (all.sumOf { it.sizeBytes } / 1_000_000L).toInt()

    private fun directory(context: Context) = File(context.filesDir, "xray")

    fun detectorFile(context: Context) = File(directory(context), detector.fileName)

    fun recognizerFile(context: Context) = File(directory(context), recognizer.fileName)

    // Files only get their final name after the hash matched.
    fun isDownloaded(context: Context): Boolean =
        all.all { File(directory(context), it.fileName).length() == it.sizeBytes }

    suspend fun download(context: Context, onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
        val client = OkHttpClient()
        val directory = directory(context).apply { mkdirs() }
        val total = all.sumOf { it.sizeBytes }.toFloat()
        var done = 0L
        for (model in all) {
            val target = File(directory, model.fileName)
            if (target.length() == model.sizeBytes) {
                done += model.sizeBytes
                continue
            }
            val partial = File(directory, "${model.fileName}.part")
            try {
                val digest = MessageDigest.getInstance("SHA-256")
                client.newCall(Request.Builder().url(BASE_URL + model.path).build()).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                    val body = response.body ?: throw IOException("Empty response")
                    body.byteStream().use { input ->
                        partial.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                coroutineContext.ensureActive()
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                digest.update(buffer, 0, read)
                                done += read
                                onProgress((done / total).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (actual != model.sha256) throw IOException("Checksum mismatch for ${model.fileName}")
                if (!partial.renameTo(target)) throw IOException("Could not save ${model.fileName}")
            } finally {
                partial.delete()
            }
        }
    }
}
