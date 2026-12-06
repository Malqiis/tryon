package com.fyp.artryon

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.imageLoader
import coil.request.ImageRequest
import com.fyp.artryon.databinding.ActivityTryOnBinding
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class TryOnActivity : AppCompatActivity() {

    private lateinit var b: ActivityTryOnBinding
    private lateinit var executor: ExecutorService
    private var pose: PoseHelper? = null
    private var frontCamera = true
    private var lastHint: String? = "init"

    private val thumbs = ThumbAdapter { selectCloth(it) }

    private val cameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startCamera()
            } else {
                Toast.makeText(this, "Camera permission is required for AR try-on", Toast.LENGTH_LONG).show()
                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTryOnBinding.inflate(layoutInflater)
        setContentView(b.root)

        executor = Executors.newSingleThreadExecutor()

        b.strip.layoutManager = LinearLayoutManager(this, RecyclerView.HORIZONTAL, false)
        b.strip.adapter = thumbs

        pose = PoseHelper(this) { landmarks, w, h -> b.overlay.onLandmarks(landmarks, w, h) }
        if (pose?.isReady != true) {
            Toast.makeText(this, "Pose model failed to load (see Logcat: PoseHelper)", Toast.LENGTH_LONG).show()
        }

        b.overlay.onStatus = { msg -> runOnUiThread { showHint(msg) } }
        b.btnFlip.setOnClickListener {
            frontCamera = !frontCamera
            b.overlay.reset()
            startCamera()
        }

        loadClothes()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun loadClothes() {
        lifecycleScope.launch {
            try {
                val list = Api.fetchClothes()
                thumbs.submitList(list)
                val wanted = intent.getIntExtra(EXTRA_CLOTH_ID, -1)
                (list.firstOrNull { it.id == wanted } ?: list.firstOrNull())?.let { selectCloth(it) }
            } catch (e: Exception) {
                Toast.makeText(this@TryOnActivity, "Cannot load clothes: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun selectCloth(c: Cloth) {
        lifecycleScope.launch {
            val request = ImageRequest.Builder(this@TryOnActivity)
                .data(c.imageUrl)
                .allowHardware(false) // we need a software bitmap for drawBitmapMesh
                .size(1024)
                .build()
            val drawable = imageLoader.execute(request).drawable
            val bmp = (drawable as? BitmapDrawable)?.bitmap
            if (bmp != null) {
                b.overlay.setCloth(c, bmp)
            } else {
                Toast.makeText(this@TryOnActivity, "Could not load ${c.name}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()

                val preview = Preview.Builder().build()
                    .also { it.setSurfaceProvider(b.previewView.surfaceProvider) }

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                    .also { a ->
                        val mirror = frontCamera
                        a.setAnalyzer(executor) { proxy ->
                            val helper = pose
                            if (helper == null) proxy.close() else helper.detect(proxy, mirror)
                        }
                    }

                val selector = if (frontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                else CameraSelector.DEFAULT_BACK_CAMERA

                provider.unbindAll()
                provider.bindToLifecycle(this, selector, preview, analysis)
            } catch (e: Exception) {
                Toast.makeText(this, "Camera error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun showHint(msg: String?) {
        if (msg == lastHint) return
        lastHint = msg
        b.hint.text = msg
        b.hint.visibility = if (msg == null) View.GONE else View.VISIBLE
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
        pose?.close()
        pose = null
    }

    companion object {
        const val EXTRA_CLOTH_ID = "cloth_id"
    }
}
