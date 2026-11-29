package com.example.mojzemljak.scanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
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
import com.example.mojzemljak.applySystemBarInsets
import com.google.android.material.button.MaterialButton
import java.util.concurrent.Executors

class ScannerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_BARCODE = "EXTRA_BARCODE"
    }

    private lateinit var previewView: PreviewView
    private var isFlashlightOn = false
    private val cameraExecutor = Executors.newSingleThreadExecutor()
    private var barcodeAnalyzer: BarcodeAnalyzer? = null

    private val requestPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startCamera()
            } else {
                Toast.makeText(this, "Dozvola za kameru je neophodna.", Toast.LENGTH_LONG).show()
                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scanner)
        applySystemBarInsets(R.id.mainScanner)

        previewView = findViewById(R.id.previewView)

        findViewById<MaterialButton>(R.id.btnCloseScanner).setOnClickListener {
            finish()
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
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

            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            barcodeAnalyzer = BarcodeAnalyzer { barcode ->
                runOnUiThread {
                    // CONFIRM postoji tek od Androida 11 (API 30); na starijim koristimo VIRTUAL_KEY
                    val haptic = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.VIRTUAL_KEY
                    }
                    previewView.performHapticFeedback(haptic)
                    val resultIntent = Intent().apply {
                        putExtra(EXTRA_BARCODE, barcode)
                    }
                    setResult(RESULT_OK, resultIntent)
                    finish()
                }
            }

            imageAnalysis.setAnalyzer(cameraExecutor, barcodeAnalyzer!!)
            cameraProvider.unbindAll()

            val camera = cameraProvider.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageAnalysis
            )

            val btnFlash = findViewById<MaterialButton>(R.id.buttonFlash)
            btnFlash.setOnClickListener {
                if (camera.cameraInfo.hasFlashUnit()) {
                    isFlashlightOn = !isFlashlightOn
                    camera.cameraControl.enableTorch(isFlashlightOn)
                    btnFlash.text = if (isFlashlightOn) "⚡ Ugasi blic" else "⚡ Upali blic"
                } else {
                    Toast.makeText(this, "Blic nije dostupan na ovom uređaju", Toast.LENGTH_SHORT).show()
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