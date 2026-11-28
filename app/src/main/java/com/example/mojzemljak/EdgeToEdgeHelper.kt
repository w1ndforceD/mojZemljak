package com.example.mojzemljak

import android.app.Activity
import android.graphics.Color
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

fun Activity.applySystemBarInsets(rootViewId: Int) {
    // Bele ikonice sata i baterije na tamnoj pozadini
    WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
    window.statusBarColor = Color.parseColor("#0F172A")
    window.navigationBarColor = Color.parseColor("#0F172A")

    val rootView = findViewById<View>(rootViewId)
    ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, insets ->
        val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
        insets
    }
}