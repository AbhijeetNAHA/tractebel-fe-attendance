package com.tractebel.feattendance

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.io.File
import java.util.UUID

class SelfieCameraActivity : ComponentActivity() {

    private var imageCapture: ImageCapture? = null
    private var capturedFile: File? = null
    private var confirmed = false

    private lateinit var previewView: PreviewView
    private lateinit var photoPreview: ImageView
    private lateinit var captureButton: Button
    private lateinit var retakeButton: Button
    private lateinit var confirmButton: Button

    // Modern permission API.
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->

        if (granted) {
            startCamera()
        } else {
            showMessage("Camera permission is required")
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        createCameraScreen()

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun createCameraScreen() {

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(20, 30, 20, 20)
        }

        val title = TextView(this).apply {
            text = "TRACTEBEL FE SELFIE"
            textSize = 22f
            gravity = Gravity.CENTER
        }

        val instruction = TextView(this).apply {
            text = "Take a live selfie using the front camera"
            textSize = 15f
            gravity = Gravity.CENTER
        }

        previewView = PreviewView(this)

        photoPreview = ImageView(this).apply {
            visibility = View.GONE
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        captureButton = Button(this).apply {
            text = "CAPTURE SELFIE"
            isEnabled = false
        }

        retakeButton = Button(this).apply {
            text = "RETAKE"
            visibility = View.GONE
        }

        confirmButton = Button(this).apply {
            text = "CONFIRM SELFIE"
            visibility = View.GONE
        }

        layout.addView(title)
        layout.addView(instruction)

        layout.addView(
            previewView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        layout.addView(
            photoPreview,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        layout.addView(captureButton)
        layout.addView(retakeButton)
        layout.addView(confirmButton)

        setContentView(layout)

        captureButton.setOnClickListener {
            captureSelfie()
        }

        retakeButton.setOnClickListener {

            capturedFile?.delete()
            capturedFile = null

            photoPreview.setImageDrawable(null)
            photoPreview.visibility = View.GONE
            previewView.visibility = View.VISIBLE

            captureButton.visibility = View.VISIBLE
            captureButton.isEnabled = imageCapture != null

            retakeButton.visibility = View.GONE
            confirmButton.visibility = View.GONE
        }

        confirmButton.setOnClickListener {

            val file = capturedFile

            if (file == null || !file.isFile || file.length() == 0L) {
                showMessage("Please capture a selfie")
                return@setOnClickListener
            }

            val result = Intent().apply {
                putExtra("selfie_path", file.absolutePath)
            }

            confirmed = true

            setResult(Activity.RESULT_OK, result)
            finish()
        }
    }

    private fun startCamera() {

        val cameraProviderFuture =
            ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({

            if (isFinishing || isDestroyed) {
                return@addListener
            }

            try {

                val cameraProvider = cameraProviderFuture.get()

                val cameraSelector =
                    CameraSelector.DEFAULT_FRONT_CAMERA

                if (!cameraProvider.hasCamera(cameraSelector)) {
                    showMessage("Front camera unavailable")
                    finish()
                    return@addListener
                }

                val preview = Preview.Builder()
                    .build()
                    .apply {
                        surfaceProvider = previewView.surfaceProvider
                    }

                val capture = ImageCapture.Builder()
                    .setCaptureMode(
                        ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
                    )
                    .build()

                cameraProvider.unbindAll()

                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    capture
                )

                imageCapture = capture
                captureButton.isEnabled = true

            } catch (e: Exception) {

                captureButton.isEnabled = false

                showMessage(
                    "Camera initialization failed: ${e.message}"
                )
            }

        }, ContextCompat.getMainExecutor(this))
    }

    private fun captureSelfie() {

        val capture = imageCapture ?: run {
            showMessage("Camera is not ready")
            return
        }

        captureButton.isEnabled = false

        val file = File(
            cacheDir,
            "FE_SELFIE_${UUID.randomUUID()}.jpg"
        )

        val outputOptions =
            ImageCapture.OutputFileOptions.Builder(file).build()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {

                override fun onImageSaved(
                    outputFileResults: ImageCapture.OutputFileResults
                ) {

                    if (isFinishing || isDestroyed) {
                        file.delete()
                        return
                    }

                    capturedFile = file

                    photoPreview.setImageURI(Uri.fromFile(file))

                    previewView.visibility = View.GONE
                    photoPreview.visibility = View.VISIBLE

                    captureButton.visibility = View.GONE
                    retakeButton.visibility = View.VISIBLE
                    confirmButton.visibility = View.VISIBLE
                }

                override fun onError(
                    exception: ImageCaptureException
                ) {

                    file.delete()

                    captureButton.isEnabled = true

                    showMessage(
                        "Selfie capture failed: ${exception.message}"
                    )
                }
            }
        )
    }

    override fun onDestroy() {

        if (!confirmed) {
            capturedFile?.delete()
        }

        super.onDestroy()
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}