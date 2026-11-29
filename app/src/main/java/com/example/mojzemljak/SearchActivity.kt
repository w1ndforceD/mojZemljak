package com.example.mojzemljak

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import java.text.Normalizer
import java.util.concurrent.Executors

class SearchActivity : AppCompatActivity() {

    // Proizvod + unapred pripremljen (normalizovan) tekst za pretragu,
    // da se normalizacija ne radi za svaki proizvod na svaki pritisak tastera
    private class SearchEntry(val item: LocalProductItem, val haystack: String)

    private lateinit var etSearch: EditText
    private lateinit var rvResults: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var progress: ProgressBar
    private lateinit var adapter: ProductAdapter

    private var allEntries: List<SearchEntry> = emptyList()
    private var isLoaded = false

    // Poslednji upit i njegovi rezultati — ako korisnik samo dopisuje slova,
    // filtriramo već suženu listu umesto cele baze
    private var lastQuery: String? = null
    private var lastResults: List<SearchEntry> = emptyList()

    // Priprema (normalizacija) hiljada proizvoda radi se van glavne niti
    private val worker = Executors.newSingleThreadExecutor()

    // Debounce: pretraga kreće tek kad korisnik zastane sa kucanjem
    private val handler = Handler(Looper.getMainLooper())
    private val searchRunnable = Runnable { applyFilter(etSearch.text.toString()) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)
        applySystemBarInsets(R.id.mainSearch)

        etSearch = findViewById(R.id.etSearch)
        rvResults = findViewById(R.id.rvSearchResults)
        tvEmpty = findViewById(R.id.tvEmptySearch)
        progress = findViewById(R.id.progressSearch)

        findViewById<MaterialButton>(R.id.btnBackFromSearch).setOnClickListener { finish() }

        adapter = ProductAdapter(emptyList()) { item ->
            val intent = Intent(this, ProductInfoActivity::class.java)
            intent.putExtra("EXTRA_BARCODE", item.barcode)
            startActivity(intent)
        }
        rvResults.layoutManager = LinearLayoutManager(this)
        rvResults.setHasFixedSize(true)
        rvResults.itemAnimator = null
        rvResults.adapter = adapter

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                handler.removeCallbacks(searchRunnable)
                handler.postDelayed(searchRunnable, SEARCH_DELAY_MS)
            }
        })

        loadProducts()
    }

    override fun onDestroy() {
        handler.removeCallbacks(searchRunnable)
        worker.shutdownNow()
        super.onDestroy()
    }

    // Lista stiže iz lokalnog indeksa (memorija / fajl) skoro odmah; sa servera se čeka samo
    // pri prvom pokretanju aplikacije. onData može stići i drugi put, posle pozadinskog osvežavanja.
    private fun loadProducts() {
        progress.visibility = View.VISIBLE
        tvEmpty.visibility = View.GONE

        SearchIndexRepository.load(
            context = this,
            onData = { list -> prepareEntries(list) },
            onError = {
                if (isFinishing || isDestroyed) return@load
                progress.visibility = View.GONE
                showEmpty("Greška pri učitavanju proizvoda. Proveri internet konekciju.")
            }
        )
    }

    private fun prepareEntries(list: List<LocalProductItem>) {
        if (isFinishing || isDestroyed) return
        val isRefresh = isLoaded
        worker.execute {
            val entries = list
                .sortedBy { it.name.lowercase() }
                .map { SearchEntry(it, normalize("${it.name} ${it.brand} ${it.category} ${it.barcode}")) }
            handler.post {
                if (isFinishing || isDestroyed) return@post
                allEntries = entries
                isLoaded = true
                lastQuery = null
                progress.visibility = View.GONE
                // Kod pozadinskog osvežavanja ne vraćaj korisnika na vrh liste
                applyFilter(etSearch.text.toString(), scrollToTop = !isRefresh)
            }
        }
    }

    // Firestore ne podržava pretragu po delu teksta, pa filtriramo lokalno
    private fun applyFilter(rawQuery: String, scrollToTop: Boolean = true) {
        if (!isLoaded) return

        val query = normalize(rawQuery.trim())
        val previous = lastQuery
        if (query == previous) return

        val results = if (query.isEmpty()) {
            allEntries
        } else {
            // Ako je novi upit samo produžen stari, dovoljno je pretražiti prethodne rezultate
            val source =
                if (!previous.isNullOrEmpty() && query.startsWith(previous)) lastResults else allEntries
            val words = query.split(WHITESPACE)
            source.filter { e -> words.all { e.haystack.contains(it) } }
        }
        lastQuery = query
        lastResults = results

        adapter.updateData(results.map { it.item })
        if (results.isEmpty()) {
            showEmpty(
                if (query.isEmpty()) "Baza proizvoda je prazna."
                else "Nema rezultata za \"${rawQuery.trim()}\"."
            )
        } else {
            tvEmpty.visibility = View.GONE
            rvResults.visibility = View.VISIBLE
            if (scrollToTop) rvResults.scrollToPosition(0)
        }
    }

    private fun showEmpty(message: String) {
        tvEmpty.text = message
        tvEmpty.visibility = View.VISIBLE
        rvResults.visibility = View.GONE
    }

    // Mala slova + uklanja dijakritike (č, ć, š, ž, đ) da "cokolada" nađe "čokolada"
    private fun normalize(text: String): String {
        val lower = text.lowercase().replace("đ", "dj")
        return Normalizer.normalize(lower, Normalizer.Form.NFD).replace(DIACRITICS, "")
    }

    companion object {
        private const val SEARCH_DELAY_MS = 250L
        private val WHITESPACE = Regex("\\s+")
        private val DIACRITICS = Regex("\\p{Mn}+")
    }
}
