package com.example.mojzemljak

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

class FavoritesActivity : AppCompatActivity() {

    private lateinit var storageManager: LocalStorageManager
    private lateinit var adapter: ProductAdapter
    private lateinit var rvFavorites: RecyclerView
    private lateinit var tvEmptyFavorites: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorites)
        applySystemBarInsets(R.id.mainFavorites)

        storageManager = LocalStorageManager(this)
        rvFavorites = findViewById(R.id.rvFavorites)
        tvEmptyFavorites = findViewById(R.id.tvEmptyFavorites)

        findViewById<MaterialButton>(R.id.btnBackFromFavorites).setOnClickListener {
            finish()
        }

        adapter = ProductAdapter(emptyList()) { item ->
            val intent = Intent(this, ProductInfoActivity::class.java)
            intent.putExtra("EXTRA_BARCODE", item.barcode)
            startActivity(intent)
        }

        rvFavorites.layoutManager = LinearLayoutManager(this)
        rvFavorites.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        val list = storageManager.getFavorites()
        adapter.updateData(list)
        if (list.isEmpty()) {
            tvEmptyFavorites.visibility = View.VISIBLE
            rvFavorites.visibility = View.GONE
        } else {
            tvEmptyFavorites.visibility = View.GONE
            rvFavorites.visibility = View.VISIBLE
        }
    }
}