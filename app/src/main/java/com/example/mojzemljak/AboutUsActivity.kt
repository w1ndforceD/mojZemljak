package com.example.mojzemljak

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class AboutUsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about_us)
        applySystemBarInsets(R.id.mainAboutUs)

        findViewById<MaterialButton>(R.id.btnBackFromAboutUs).setOnClickListener {
            finish()
        }
    }
}