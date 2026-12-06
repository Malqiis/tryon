package com.fyp.artryon

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult

/**
 * Wraps MediaPipe Pose Landmarker (live-stream mode).
 * [onResult] receives the 33 landmarks of the first person (or null if nobody is found)
 * plus the width/height of the image they are normalized to.
 * It is called on a MediaPipe background thread, not the UI thread.
 */
class PoseHelper(
    context: Context,
    private val onResult: (List<NormalizedLandmark>?, Int, Int) -> Unit,
) {
    @Volatile
    private var landmarker: PoseLandmarker? = null

    init {
        try {
            val base = BaseOptions.builder()
                .setModelAssetPath(MODEL_FILE)
                .setDelegate(Delegate.CPU) // CPU is the safest; the lite model is fast enough
                .build()

            val options = PoseLandmarker.PoseLandmarkerOptions.builder()
                .setBaseOptions(base)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumPoses(1)
                .setMinPoseDetectionConfidence(0.5f)
                .setMinPosePresenceConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .setResultListener(this::handleResult)
                .setErrorListener(this::handleError)
                .build()

            landmarker = PoseLandmarker.createFromOptions(context, options)
        } catch (e: Exception) {
            Log.e(TAG, "Could not start pose model. Is $MODEL_FILE in app/src/main/assets?", e)
        }
    }

    val isReady: Boolean get() = landmarker != null

    /** Feed one camera frame. [mirror] must be true for the front camera. */
    fun detect(proxy: ImageProxy, mirror: Boolean) {
        val lm = landmarker
        if (lm == null) {
            proxy.close()
            return
        }
        val w = proxy.width
        val h = proxy.height
        val rotation = proxy.imageInfo.rotationDegrees.toFloat()

        val raw = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        proxy.use { raw.copyPixelsFromBuffer(it.planes[0].buffer) }

        // Rotate to upright, and mirror for the front camera so it matches the mirrored preview.
        val matrix = Matrix().apply {
            postRotate(rotation)
            if (mirror) postScale(-1f, 1f)
        }
        val upright = Bitmap.createBitmap(raw, 0, 0, w, h, matrix, true)

        try {
            lm.detectAsync(BitmapImageBuilder(upright).build(), SystemClock.uptimeMillis())
        } catch (e: Exception) {
            Log.w(TAG, "detectAsync failed", e)
        }
    }

    private fun handleResult(result: PoseLandmarkerResult, input: MPImage) {
        onResult(result.landmarks().firstOrNull(), input.width, input.height)
    }

    private fun handleError(e: RuntimeException) {
        Log.e(TAG, "Pose error", e)
    }

    fun close() {
        val lm = landmarker
        landmarker = null
        lm?.close()
    }

    companion object {
        private const val TAG = "PoseHelper"
        private const val MODEL_FILE = "pose_landmarker_lite.task"
    }
}
