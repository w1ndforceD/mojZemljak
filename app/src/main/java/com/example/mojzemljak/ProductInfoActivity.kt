package com.example.mojzemljak

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class ProductInfoActivity : AppCompatActivity() {

    private lateinit var storageManager: LocalStorageManager

    // Čuvamo trenutne podatke proizvoda da bismo ih prosledili u MorePInfoActivity i ReportActivity
    private var currentBarcode: String = ""
    private var currentName: String = "Učitavanje..."
    private var currentGoodSubstances: ArrayList<String> = arrayListOf()
    private var currentBadSubstances: ArrayList<String> = arrayListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_info)
        applySystemBarInsets(R.id.mainProductInfo)

        storageManager = LocalStorageManager(this)
        currentBarcode = intent.getStringExtra("EXTRA_BARCODE") ?: ""

        findViewById<TextView>(R.id.tvBarcodeValue).text = "Bar-kod: $currentBarcode"

        // TODO: Ovde pozovi kolegin FirebaseRepository.getProductByBarcode(currentBarcode)
        // i u callback-u samo pozovi displayProduct(...) i displayAlternatives(...)
        showWaitingForDatabaseState(currentBarcode)

        setupButtons()
    }

    private fun showWaitingForDatabaseState(barcode: String) {
        val isSerbianPrefix = barcode.startsWith("860")
        displayProduct(
            barcode = barcode,
            name = "Proizvod ($barcode)",
            brand = "Čeka se baza",
            category = "Skenirano",
            isDomestic = isSerbianPrefix,
            ownerCompany = "Biće učitano iz Firebase-a",
            ownerCountry = if (isSerbianPrefix) "Srbija (prefiks 860)" else "Inostranstvo",
            originCountry = if (isSerbianPrefix) "Srbija" else "Uvoz",
            description = "Povezivanje sa Firebase bazom je u toku. Kada kolega spoji bazu, ovde će se automatski prikazati podaci.",
            goodSubstances = emptyList(),
            badSubstances = emptyList()
        )
        displayAlternatives(emptyList())
    }

    // Ovu metodu pozivaš čim stigne odgovor iz koleginog FirebaseRepository-ja
    fun displayProduct(
        barcode: String,
        name: String,
        brand: String,
        category: String,
        isDomestic: Boolean,
        ownerCompany: String,
        ownerCountry: String,
        originCountry: String,
        description: String,
        goodSubstances: List<String>,
        badSubstances: List<String>
    ) {
        currentBarcode = barcode
        currentName = name
        currentGoodSubstances = ArrayList(goodSubstances)
        currentBadSubstances = ArrayList(badSubstances)

        val cardStatus = findViewById<MaterialCardView>(R.id.cardOwnershipStatus)
        val tvStatusBadge = findViewById<TextView>(R.id.tvStatusBadge)

        if (isDomestic) {
            cardStatus.setCardBackgroundColor(Color.parseColor("#065F46"))
            cardStatus.strokeColor = Color.parseColor("#10B981")
            tvStatusBadge.text = "✓ DOMAĆE VLASNIŠTVO"
            tvStatusBadge.setTextColor(Color.parseColor("#34D399"))
        } else {
            cardStatus.setCardBackgroundColor(Color.parseColor("#7F1D1D"))
            cardStatus.strokeColor = Color.parseColor("#EF4444")
            tvStatusBadge.text = "✕ STRANI VLASNIK KAPITALA"
            tvStatusBadge.setTextColor(Color.parseColor("#FCA5A5"))
        }

        findViewById<TextView>(R.id.tvProductName).text = name
        findViewById<TextView>(R.id.tvBrandAndCategory).text = "$brand • $category"
        findViewById<TextView>(R.id.tvBarcodeValue).text = "Bar-kod: $barcode"

        findViewById<TextView>(R.id.tvOwnerCompany).text = ownerCompany
        findViewById<TextView>(R.id.tvOwnerCountry).text = "Država: $ownerCountry"
        findViewById<TextView>(R.id.tvOriginCountry).text = originCountry
        findViewById<TextView>(R.id.tvProductDescription).text = description

        findViewById<TextView>(R.id.tvGoodCountBadge).text = "✓ Dobre supstance: ${goodSubstances.size}"
        findViewById<TextView>(R.id.tvBadCountBadge).text = "⚠ Loše supstance: ${badSubstances.size}"

        // Sačuvaj u lokalnu istoriju i osveži dugme za omiljene
        val localItem = LocalProductItem(barcode, name, brand, category, isDomestic)
        storageManager.addToHistory(localItem)
        bindFavoriteButton(localItem)
    }

    // Ovu metodu pozivaš kada kolega učita listu domaćih alternativa iz baze
    fun displayAlternatives(alternatives: List<LocalProductItem>) {
        val tvAlternativesHeader = findViewById<TextView>(R.id.tvAlternativesHeader)
        val llAlternatives = findViewById<LinearLayout>(R.id.llAlternativesContainer)
        llAlternatives.removeAllViews()

        if (alternatives.isEmpty()) {
            tvAlternativesHeader.visibility = View.GONE
            llAlternatives.visibility = View.GONE
            return
        }

        tvAlternativesHeader.visibility = View.VISIBLE
        llAlternatives.visibility = View.VISIBLE

        for (alt in alternatives) {
            val itemView = LayoutInflater.from(this)
                .inflate(R.layout.item_product, llAlternatives, false)
            itemView.findViewById<TextView>(R.id.tvItemName).text = alt.name
            itemView.findViewById<TextView>(R.id.tvItemBrandCategory).text = "${alt.brand} • ${alt.category}"
            itemView.findViewById<TextView>(R.id.tvItemOwnershipLabel).text = "Domaće vlasništvo"
            itemView.setOnClickListener {
                val intent = Intent(this, ProductInfoActivity::class.java)
                intent.putExtra("EXTRA_BARCODE", alt.barcode)
                startActivity(intent)
            }
            llAlternatives.addView(itemView)
        }
    }

    private fun bindFavoriteButton(localItem: LocalProductItem) {
        val btnFav = findViewById<MaterialButton>(R.id.btnToggleFavorite)
        btnFav.text = if (storageManager.isFavorite(localItem.barcode)) "♥" else "♡"

        btnFav.setOnClickListener {
            val isNowFav = storageManager.toggleFavorite(localItem)
            btnFav.text = if (isNowFav) "♥" else "♡"
            val msg = if (isNowFav) "Dodato u omiljene" else "Uklonjeno iz omiljenih"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupButtons() {
        findViewById<MaterialButton>(R.id.btnBackFromInfo).setOnClickListener {
            finish()
        }

        findViewById<MaterialButton>(R.id.btnMoreProductInfo).setOnClickListener {
            val intent = Intent(this, MorePInfoActivity::class.java).apply {
                putExtra("EXTRA_NAME", currentName)
                putStringArrayListExtra("EXTRA_GOOD", currentGoodSubstances)
                putStringArrayListExtra("EXTRA_BAD", currentBadSubstances)
            }
            startActivity(intent)
        }

        findViewById<MaterialButton>(R.id.btnReportWrongInfo).setOnClickListener {
            val intent = Intent(this, ReportActivity::class.java).apply {
                putExtra("EXTRA_BARCODE", currentBarcode)
                putExtra("EXTRA_NAME", currentName)
                putExtra("EXTRA_IS_WRONG_INFO", true)
            }
            startActivity(intent)
        }
    }
}