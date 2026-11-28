package com.example.mojzemljak.scanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.example.mojzemljak.R
import java.util.concurrent.Executors
import android.util.Log
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class ScannerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_BARCODE = "EXTRA_BARCODE"
    }

    private lateinit var previewView: PreviewView

    private var isFlashlightOn = false

    private val cameraExecutor = Executors.newSingleThreadExecutor()

    private var barcodeAnalyzer: BarcodeAnalyzer? = null

    private val requestPermission =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                startCamera()
            } else {
                Toast.makeText(
                    this,
                    "Dozvola za kameru je neophodna.",
                    Toast.LENGTH_LONG
                ).show()

                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_scanner)

        previewView = findViewById(R.id.previewView)

        if (
            ContextCompat.checkSelfPermission(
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

        val cameraProviderFuture =
            ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({

            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build()

            preview.surfaceProvider = previewView.surfaceProvider

            val cameraSelector =
                CameraSelector.DEFAULT_BACK_CAMERA

            // Analiza slike sa kamere
            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(
                    ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                )
                .build()

            barcodeAnalyzer = BarcodeAnalyzer { barcode ->

                runOnUiThread {

                    val resultIntent = Intent().apply {
                        putExtra(EXTRA_BARCODE, barcode)
                    }

                    setResult(RESULT_OK, resultIntent)

                    finish()
                }
            }

            imageAnalysis.setAnalyzer(
                cameraExecutor,
                barcodeAnalyzer!!
            )

            cameraProvider.unbindAll()

            // Pokretanje kamere
            val camera = cameraProvider.bindToLifecycle(
                this,
                cameraSelector,
                preview,
                imageAnalysis
            )

            // Blic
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

    override fun onDestroy() {
        super.onDestroy()

        barcodeAnalyzer?.close()
        cameraExecutor.shutdown()
    }
}