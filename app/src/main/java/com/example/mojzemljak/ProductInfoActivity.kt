package com.example.mojzemljak

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.TextViewCompat
import com.example.mojzemljak.database.FirebaseDatabaseHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class ProductInfoActivity : AppCompatActivity() {

    private lateinit var storageManager: LocalStorageManager

    private var currentBarcode: String = ""
    private var currentName: String = "Učitavanje..."
    private var currentGoodSubstances: ArrayList<String> = arrayListOf()
    private var currentBadSubstances: ArrayList<String> = arrayListOf()
    // false dok se proizvod ne učita iz baze; određuje tip prijave ("novi proizvod" ili "netačni podaci")
    private var isProductFound = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_info)
        applySystemBarInsets(R.id.mainProductInfo)

        storageManager = LocalStorageManager(this)
        currentBarcode = intent.getStringExtra("EXTRA_BARCODE") ?: ""

        findViewById<TextView>(R.id.tvBarcodeValue).text = "Bar-kod: $currentBarcode"

        FirebaseDatabaseHelper.getProductByBarcode(
            barcode = currentBarcode,
            onFound = { product, alternatives ->
                // Firestore callback može stići nakon što je korisnik već izašao sa ekrana
                if (isFinishing || isDestroyed) return@getProductByBarcode
                isProductFound = true
                displayProduct(
                    barcode = product.barcode,
                    name = product.name,
                    brand = product.brand,
                    category = product.category,
                    isDomestic = product.isDomestic,
                    manufacturer = product.manufacturer.ifBlank { "Nepoznat proizvođač" },
                    // U bazi polje ownerCompany sadrži DRŽAVU vlasništva kapitala
                    ownerCountry = product.ownerCompany.ifBlank { "nepoznato" },
                    originCountry = product.originCountry,
                    description = product.description,
                    goodSubstances = product.goodSubstances,
                    badSubstances = product.badSubstances,
                    saveToHistory = true
                )
                displayAlternatives(alternatives)
                bindSimilarProductsButton(product.isDomestic, product.category, product.barcode)
            },
            onNotFound = {
                if (isFinishing || isDestroyed) return@getProductByBarcode
                showNotFoundState(currentBarcode)
            },
            onError = { e ->
                if (isFinishing || isDestroyed) return@getProductByBarcode
                Toast.makeText(this, "Greška pri učitavanju iz baze: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                showNotFoundState(currentBarcode)
            }
        )

        setupButtons()
    }

    private fun showNotFoundState(barcode: String) {
        val isSerbianPrefix = barcode.startsWith("860")
        displayProduct(
            barcode = barcode,
            name = "Proizvod ($barcode)",
            brand = "Nije u bazi",
            category = "Nepoznato",
            isDomestic = isSerbianPrefix,
            manufacturer = "Nema podataka u bazi",
            ownerCountry = if (isSerbianPrefix) "Srbija (prefiks 860)" else "Inostranstvo",
            originCountry = if (isSerbianPrefix) "Srbija" else "Uvoz",
            description = "Proizvod još uvek nije u bazi. Klikni na 'Prijavi grešku' ispod da ga predložiš!",
            goodSubstances = emptyList(),
            badSubstances = emptyList(),
            // Nepoznat proizvod (ili greška mreže) ne ide u istoriju, da ne bi
            // kvario procenat domaćih na početnom ekranu pogađanjem po prefiksu
            saveToHistory = false
        )
        displayAlternatives(emptyList())
        // Nepoznat proizvod nema pravu kategoriju, pa nema po čemu da traži slične
        findViewById<MaterialButton>(R.id.btnShowSimilarProducts).visibility = View.GONE
    }

    // Dugme "Prikaži slične srpske proizvode" vidljivo je samo za proizvode u stranom vlasništvu
    private fun bindSimilarProductsButton(isDomestic: Boolean, category: String, barcode: String) {
        val btnSimilar = findViewById<MaterialButton>(R.id.btnShowSimilarProducts)
        if (isDomestic || category.isBlank()) {
            btnSimilar.visibility = View.GONE
            return
        }
        btnSimilar.visibility = View.VISIBLE
        btnSimilar.setOnClickListener {
            val intent = Intent(this, SimilarProductsActivity::class.java).apply {
                putExtra(SimilarProductsActivity.EXTRA_CATEGORY, category)
                putExtra(SimilarProductsActivity.EXTRA_EXCLUDE_BARCODE, barcode)
            }
            startActivity(intent)
        }
    }

    fun displayProduct(
        barcode: String,
        name: String,
        brand: String,
        category: String,
        isDomestic: Boolean,
        manufacturer: String,
        ownerCountry: String,
        originCountry: String,
        description: String,
        goodSubstances: List<String>,
        badSubstances: List<String>,
        saveToHistory: Boolean
    ) {
        currentBarcode = barcode
        currentName = name
        currentGoodSubstances = ArrayList(goodSubstances)
        currentBadSubstances = ArrayList(badSubstances)

        val cardStatus = findViewById<MaterialCardView>(R.id.cardOwnershipStatus)
        val tvStatusBadge = findViewById<TextView>(R.id.tvStatusBadge)

        val llOwnershipContent = findViewById<LinearLayout>(R.id.llOwnershipContent)

        if (isDomestic) {
            cardStatus.setCardBackgroundColor(color(R.color.mz_green_dark))
            cardStatus.strokeColor = color(R.color.mz_green)
            llOwnershipContent.setBackgroundResource(R.drawable.bg_status_domestic)
            styleStatusBadge(tvStatusBadge, "DOMAĆE VLASNIŠTVO", R.drawable.ic_check_sm,
                R.drawable.bg_pill_green, R.color.mz_green_light)
        } else {
            cardStatus.setCardBackgroundColor(color(R.color.mz_red_dark))
            cardStatus.strokeColor = color(R.color.mz_red)
            llOwnershipContent.setBackgroundResource(R.drawable.bg_status_foreign)
            styleStatusBadge(tvStatusBadge, "STRANI VLASNIK KAPITALA", R.drawable.ic_close_sm,
                R.drawable.bg_pill_red, R.color.mz_red_soft)
        }

        findViewById<TextView>(R.id.tvProductName).text = name
        findViewById<TextView>(R.id.tvBrandAndCategory).text = "$brand • $category"
        findViewById<TextView>(R.id.tvBarcodeValue).text = "Bar-kod: $barcode"

        findViewById<TextView>(R.id.tvOwnerCompany).text = manufacturer
        findViewById<TextView>(R.id.tvOwnerCountry).text = "Država: $ownerCountry"
        findViewById<TextView>(R.id.tvOriginCountry).text = originCountry
        findViewById<TextView>(R.id.tvProductDescription).text = description

        findViewById<TextView>(R.id.tvGoodCountBadge).text = "Dobre: ${goodSubstances.size}"
        findViewById<TextView>(R.id.tvBadCountBadge).text = "Loše: ${badSubstances.size}"

        val localItem = LocalProductItem(barcode, name, brand, category, isDomestic)
        if (saveToHistory) storageManager.addToHistory(localItem)
        bindFavoriteButton(localItem)
    }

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
        setFavoriteIcon(btnFav, storageManager.isFavorite(localItem.barcode))

        btnFav.setOnClickListener {
            val isNowFav = storageManager.toggleFavorite(localItem)
            setFavoriteIcon(btnFav, isNowFav)
            val msg = if (isNowFav) "Dodato u omiljene" else "Uklonjeno iz omiljenih"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setFavoriteIcon(button: MaterialButton, isFavorite: Boolean) {
        button.setIconResource(if (isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border)
    }

    // Pill bedž vlasništva: tekst, ikonica, pozadina i boja zavise od toga da li je domaće ili strano
    private fun styleStatusBadge(badge: TextView, text: String, iconRes: Int, backgroundRes: Int, colorRes: Int) {
        val tint = color(colorRes)
        badge.text = text
        badge.setTextColor(tint)
        badge.setBackgroundResource(backgroundRes)
        badge.setCompoundDrawablesRelativeWithIntrinsicBounds(iconRes, 0, 0, 0)
        TextViewCompat.setCompoundDrawableTintList(badge, ColorStateList.valueOf(tint))
    }

    private fun color(resId: Int): Int = ContextCompat.getColor(this, resId)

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
                if (isProductFound) {
                    // Proizvod postoji u bazi → prijava netačnih podataka, naziv je poznat
                    putExtra("EXTRA_NAME", currentName)
                    putExtra("EXTRA_IS_WRONG_INFO", true)
                } else {
                    // Proizvoda nema u bazi → predlog novog proizvoda; naziv unosi korisnik
                    // (ne šaljemo placeholder "Proizvod (bar-kod)")
                    putExtra("EXTRA_IS_WRONG_INFO", false)
                }
            }
            startActivity(intent)
        }
    }
}