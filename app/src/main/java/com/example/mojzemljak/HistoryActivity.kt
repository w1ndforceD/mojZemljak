package com.example.mojzemljak

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

class HistoryActivity : AppCompatActivity() {

    private lateinit var storageManager: LocalStorageManager
    private lateinit var adapter: ProductAdapter
    private lateinit var rvHistory: RecyclerView
    private lateinit var tvEmptyHistory: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)
        applySystemBarInsets(R.id.mainHistory)

        storageManager = LocalStorageManager(this)
        rvHistory = findViewById(R.id.rvHistory)
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory)

        findViewById<MaterialButton>(R.id.btnBackFromHistory).setOnClickListener {
            finish()
        }

        findViewById<MaterialButton>(R.id.btnClearHistory).setOnClickListener {
            storageManager.clearHistory()
            loadHistory()
            Toast.makeText(this, "Istorija je obrisana", Toast.LENGTH_SHORT).show()
        }

        adapter = ProductAdapter(emptyList()) { item ->
            val intent = Intent(this, ProductInfoActivity::class.java)
            intent.putExtra("EXTRA_BARCODE", item.barcode)
            startActivity(intent)
        }

        rvHistory.layoutManager = LinearLayoutManager(this)
        rvHistory.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        loadHistory()
    }

    private fun loadHistory() {
        val list = storageManager.getHistory()
        adapter.updateData(list)
        if (list.isEmpty()) {
            tvEmptyHistory.visibility = View.VISIBLE
            rvHistory.visibility = View.GONE
        } else {
            tvEmptyHistory.visibility = View.GONE
            rvHistory.visibility = View.VISIBLE
        }
    }
}