package com.example.mojzemljak

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class HowToUseActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_how_to_use)
        applySystemBarInsets(R.id.mainHowToUse)

        findViewById<MaterialButton>(R.id.btnBackFromHowToUse).setOnClickListener {
            finish()
        }
    }
}