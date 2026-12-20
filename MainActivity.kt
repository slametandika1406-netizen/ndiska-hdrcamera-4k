package com.ndiska.hdrcamera

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.io.OutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.min

class MainActivity : AppCompatActivity() {
    private lateinit var previewView: PreviewView
    private var imageCapture: ImageCapture? = null
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var status: TextView

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startCamera() else status.text = "Izin kamera diperlukan untuk mengambil foto."
        }

    private val galleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { enhanceAndSave(it) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cameraExecutor = Executors.newSingleThreadExecutor()
        buildScreen()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED) startCamera()
        else permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private fun buildScreen() {
        val bg = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(15, 18, 24))
            setPadding(18, 16, 18, 16)
        }
        val heading = TextView(this).apply {
            text = "NDISKA  •  HDR CAMERA 4K"
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setPadding(4, 8, 4, 14)
        }
        previewView = PreviewView(this).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
        val previewParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ).apply { bottomMargin = 14 }
        status = TextView(this).apply {
            text = "Siap mengambil foto • kualitas mengikuti kemampuan kamera HP"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(4, 8, 4, 10)
        }
        val capture = makeButton("●  AMBIL FOTO", "#28A7D8") { takePhoto() }
        val gallery = makeButton("PILIH FOTO DARI GALERI", "#303B4B") {
            galleryLauncher.launch("image/*")
        }
        val flip = makeButton("BALIK KAMERA", "#303B4B") { switchCamera() }

        bg.addView(heading)
        bg.addView(previewView, previewParams)
        bg.addView(status)
        bg.addView(capture)
        bg.addView(gallery)
        bg.addView(flip)
        setContentView(bg)
    }

    private fun makeButton(label: String, color: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 14f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor(color))
            isAllCaps = false
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 54
            ).apply { bottomMargin = 8 }
        }
    }

    private var lensFacing = CameraSelector.LENS_FACING_BACK

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .setJpegQuality(100)
                .build()
            val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
            try {
                provider.unbindAll()
                provider.bindToLifecycle(this, selector, preview, imageCapture)
                status.text = "Kamera aktif • kualitas maksimum yang didukung perangkat"
            } catch (e: Exception) {
                status.text = "Kamera tidak dapat dibuka: ${e.localizedMessage}"
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun switchCamera() {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
            CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
        startCamera()
    }

    private fun takePhoto() {
        val capture = imageCapture ?: run {
            status.text = "Kamera belum siap."
            return
        }
        val name = "NDISKA_HDR_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= 29)
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/NDISKA HDR")
        }
        val output = ImageCapture.OutputFileOptions.Builder(
            contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
        ).build()
        capture.takePicture(output, ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                    status.text = "Foto tersimpan. Memproses hasil HDR..."
                    result.savedUri?.let { enhanceAndSave(it, true) }
                }
                override fun onError(exception: ImageCaptureException) {
                    status.text = "Gagal mengambil foto: ${exception.localizedMessage}"
                }
            })
    }

    private fun enhanceAndSave(uri: Uri, fromCamera: Boolean = false) {
        status.text = "Memproses foto..."
        Thread {
            try {
                val source = contentResolver.openInputStream(uri).use {
                    BitmapFactory.decodeStream(it)
                } ?: throw Exception("Foto tidak dapat dibaca")
                val enhanced = sharpenPreservingColor(source)
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME,
                        "NDISKA_HDR_4K_${System.currentTimeMillis()}.jpg")
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                    if (Build.VERSION.SDK_INT >= 29)
                        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/NDISKA HDR")
                }
                val outUri = contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
                ) ?: throw Exception("Tidak dapat menyimpan foto")
                val stream: OutputStream? = contentResolver.openOutputStream(outUri)
                stream.use { enhanced.compress(Bitmap.CompressFormat.JPEG, 100, it!!) }
                runOnUiThread {
                    status.text = "Selesai! Foto hasil tersimpan di Pictures/NDISKA HDR."
                    Toast.makeText(this, "Foto berhasil ditingkatkan dan disimpan", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "Gagal memproses foto: ${e.localizedMessage}" }
            }
        }.start()
    }

    // Detail sharpening ringan; tidak mengganti wajah atau mengubah hue/saturasi.
    private fun sharpenPreservingColor(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val input = IntArray(w * h)
        src.getPixels(input, 0, w, 0, 0, w, h)
        val output = input.copyOf()
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                val c = input[i]
                val neighbors = intArrayOf(input[i-w], input[i+w], input[i-1], input[i+1])
                fun channel(shift: Int): Int {
                    val center = (c shr shift) and 255
                    val avg = neighbors.sumOf { (it shr shift) and 255 } / 4
                    return (center + 0.35f * (center - avg)).toInt().coerceIn(0, 255)
                }
                output[i] = (Color.alpha(c) shl 24) or
                    (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
            it.setPixels(output, 0, w, 0, 0, w, h)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::cameraExecutor.isInitialized) cameraExecutor.shutdown()
    }
}
