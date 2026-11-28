package com.example.mojzemljak.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.example.mojzemljak.R

class ScannerActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private var isFlashlightOn = false

    private val requestPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startCamera()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_scanner)

        previewView = findViewById(R.id.previewView)

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            requestPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({

            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build()
            preview.surfaceProvider = previewView.surfaceProvider

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            cameraProvider.unbindAll()

            // Pokrećemo kameru i čuvamo njen objekat
            val camera = cameraProvider.bindToLifecycle(
                this@ScannerActivity,
                cameraSelector,
                preview
            )

            // Podešavanje Flash dugmeta
            val btnFlash = findViewById<Button>(R.id.buttonFlash)

            btnFlash.setOnClickListener {

                if (camera.cameraInfo.hasFlashUnit()) {

                    isFlashlightOn = !isFlashlightOn

                    camera.cameraControl.enableTorch(isFlashlightOn)

                    btnFlash.text = if (isFlashlightOn) {
                        "Ugasi blic"
                    } else {
                        "Upali blic"
                    }

                } else {
                    btnFlash.text = "Blic nije dostupan"
                }
            }

        }, ContextCompat.getMainExecutor(this))
    }
}