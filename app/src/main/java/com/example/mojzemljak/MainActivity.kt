package com.example.mojzemljak

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {

    private lateinit var tvDomesticScore: TextView
    private lateinit var etBarcodeInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        applySystemBarInsets(R.id.main)

        tvDomesticScore = findViewById(R.id.tvDomesticScore)
        etBarcodeInput = findViewById(R.id.etBarcodeInput)

        val btnHowToUse = findViewById<MaterialButton>(R.id.btnHowToUse)
        val btnAboutUs = findViewById<MaterialButton>(R.id.btnAboutUs)
        val btnOpenScanner = findViewById<MaterialButton>(R.id.btnOpenScanner)
        val btnSearchBarcode = findViewById<MaterialButton>(R.id.btnSearchBarcode)
        val btnNavHistory = findViewById<MaterialButton>(R.id.btnNavHistory)
        val btnNavFavorites = findViewById<MaterialButton>(R.id.btnNavFavorites)
        val btnNavReport = findViewById<MaterialButton>(R.id.btnNavReport)

        // Gornja dugmad
        btnHowToUse.setOnClickListener {
            startActivity(Intent(this, HowToUseActivity::class.java))
        }

        btnAboutUs.setOnClickListener {
            startActivity(Intent(this, AboutUsActivity::class.java))
        }

        // Glavno dugme za skener (privremeno šalje test bar-kod dok kolega ne spoji ScannerActivity)
        btnOpenScanner.setOnClickListener {
            openProductInfo("8600101234567")
        }

        // Ručni unos bar-koda
        btnSearchBarcode.setOnClickListener {
            handleManualSearch()
        }

        etBarcodeInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                handleManualSearch()
                true
            } else {
                false
            }
        }

        // Donja navigacija
        btnNavHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        btnNavFavorites.setOnClickListener {
            startActivity(Intent(this, FavoritesActivity::class.java))
        }

        btnNavReport.setOnClickListener {
            startActivity(Intent(this, ReportActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        val percentage = LocalStorageManager(this).getDomesticPercentage()
        tvDomesticScore.text = "$percentage%"
        // Ovde ćemo u sledećem koraku osvežiti tvDomesticScore iz LocalStorageManager-a
    }

    private fun handleManualSearch() {
        val barcode = etBarcodeInput.text.toString().trim()
        if (barcode.length < 8) {
            Toast.makeText(this, "Unesi ispravan bar-kod (minimum 8 cifara)", Toast.LENGTH_SHORT).show()
            return
        }
        openProductInfo(barcode)
    }

    private fun openProductInfo(barcode: String) {
        val intent = Intent(this, ProductInfoActivity::class.java)
        intent.putExtra("EXTRA_BARCODE", barcode)
        startActivity(intent)
    }
}