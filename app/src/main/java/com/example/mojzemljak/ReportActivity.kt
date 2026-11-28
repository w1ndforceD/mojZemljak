package com.example.mojzemljak

import android.os.Bundle
import android.widget.EditText
import android.widget.RadioButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.mojzemljak.database.FirebaseDatabaseHelper
import com.google.android.material.button.MaterialButton

class ReportActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report)
        applySystemBarInsets(R.id.mainReport)

        findViewById<MaterialButton>(R.id.btnBackFromReport).setOnClickListener {
            finish()
        }

        val rbMissing = findViewById<RadioButton>(R.id.rbMissingProduct)
        val rbWrongInfo = findViewById<RadioButton>(R.id.rbWrongInfo)
        val etBarcode = findViewById<EditText>(R.id.etReportBarcode)
        val etName = findViewById<EditText>(R.id.etReportProductName)
        val etComment = findViewById<EditText>(R.id.etReportComment)
        val btnSubmit = findViewById<MaterialButton>(R.id.btnSubmitReport)

        val passedBarcode = intent.getStringExtra("EXTRA_BARCODE")
        val passedName = intent.getStringExtra("EXTRA_NAME")
        val isWrongInfo = intent.getBooleanExtra("EXTRA_IS_WRONG_INFO", false)

        if (!passedBarcode.isNullOrEmpty()) etBarcode.setText(passedBarcode)
        if (!passedName.isNullOrEmpty()) etName.setText(passedName)
        if (isWrongInfo) {
            rbWrongInfo.isChecked = true
        } else {
            rbMissing.isChecked = true
        }

        btnSubmit.setOnClickListener {
            val barcode = etBarcode.text.toString().trim()
            val name = etName.text.toString().trim()
            val comment = etComment.text.toString().trim()
            val reportType = if (rbWrongInfo.isChecked) "WRONG_INFO" else "MISSING_PRODUCT"

            if (name.isEmpty() || comment.isEmpty()) {
                Toast.makeText(this, "Popuni naziv proizvoda i komentar", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnSubmit.isEnabled = false
            FirebaseDatabaseHelper.sendReport(
                barcode = barcode,
                productName = name,
                reportType = reportType,
                comment = comment,
                onSuccess = {
                    Toast.makeText(this, "Hvala! Prijava je uspešno poslata u bazu.", Toast.LENGTH_LONG).show()
                    finish()
                },
                onError = { e ->
                    btnSubmit.isEnabled = true
                    Toast.makeText(this, "Greška pri slanju: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}