package com.example.mojzemljak

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mojzemljak.database.FirebaseDatabaseHelper
import com.example.mojzemljak.database.toLocalItem
import com.google.android.material.button.MaterialButton

// Lista domaćih proizvoda iz iste kategorije kao (strani) proizvod sa kog je korisnik došao
class SimilarProductsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CATEGORY = "EXTRA_CATEGORY"
        const val EXTRA_EXCLUDE_BARCODE = "EXTRA_BARCODE"
    }

    private lateinit var adapter: ProductAdapter
    private lateinit var rvSimilar: RecyclerView
    private lateinit var pbLoading: ProgressBar
    private lateinit var tvEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_similar_products)
        applySystemBarInsets(R.id.mainSimilarProducts)

        val category = intent.getStringExtra(EXTRA_CATEGORY).orEmpty()
        val excludeBarcode = intent.getStringExtra(EXTRA_EXCLUDE_BARCODE).orEmpty()

        rvSimilar = findViewById(R.id.rvSimilarProducts)
        pbLoading = findViewById(R.id.pbSimilarLoading)
        tvEmpty = findViewById(R.id.tvEmptySimilar)

        findViewById<TextView>(R.id.tvSimilarCategory).text =
            "Kategorija: ${category.ifBlank { "nepoznata" }}"

        findViewById<MaterialButton>(R.id.btnBackFromSimilar).setOnClickListener {
            finish()
        }

        adapter = ProductAdapter(emptyList()) { item ->
            val intent = Intent(this, ProductInfoActivity::class.java)
            intent.putExtra("EXTRA_BARCODE", item.barcode)
            startActivity(intent)
        }
        rvSimilar.layoutManager = LinearLayoutManager(this)
        rvSimilar.adapter = adapter

        loadProducts(category, excludeBarcode)
    }

    private fun loadProducts(category: String, excludeBarcode: String) {
        showLoading()
        FirebaseDatabaseHelper.getDomesticProductsByCategory(
            category = category,
            excludeBarcode = excludeBarcode,
            onResult = { products ->
                if (isFinishing || isDestroyed) return@getDomesticProductsByCategory
                val items = products.map { it.toLocalItem() }
                if (items.isEmpty()) {
                    showMessage("Trenutno nema unetih domaćih proizvoda\nza ovu kategoriju.")
                } else {
                    adapter.updateData(items)
                    pbLoading.visibility = View.GONE
                    tvEmpty.visibility = View.GONE
                    rvSimilar.visibility = View.VISIBLE
                }
            },
            onError = { e ->
                if (isFinishing || isDestroyed) return@getDomesticProductsByCategory
                showMessage("Greška pri učitavanju iz baze.\n${e.localizedMessage.orEmpty()}")
            }
        )
    }

    private fun showLoading() {
        pbLoading.visibility = View.VISIBLE
        tvEmpty.visibility = View.GONE
        rvSimilar.visibility = View.GONE
    }

    private fun showMessage(text: String) {
        tvEmpty.text = text
        pbLoading.visibility = View.GONE
        tvEmpty.visibility = View.VISIBLE
        rvSimilar.visibility = View.GONE



    }
}
