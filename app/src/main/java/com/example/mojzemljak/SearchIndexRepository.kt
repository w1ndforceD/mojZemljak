package com.example.mojzemljak

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.mojzemljak.database.FirebaseDatabaseHelper
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

/**
 * Lokalni indeks za pretragu (SearchActivity).
 *
 * Umesto da se pri svakom otvaranju pretrage skida cela kolekcija "proizvod" (hiljade
 * dokumenata = spor ekran i hiljade Firestore čitanja), lista sa poljima potrebnim za
 * pretragu čuva se:
 *  1. u memoriji — ponovno otvaranje u istoj sesiji je trenutno,
 *  2. u fajlu na telefonu — svako sledeće pokretanje aplikacije čita mali lokalni fajl.
 *
 * Sa servera se lista osvežava u pozadini, i to samo kada je starija od [MAX_AGE_MS].
 * Detalji proizvoda (ProductInfoActivity) se i dalje uvek čitaju sveži iz baze.
 */
object SearchIndexRepository {

    private const val FILE_NAME = "search_index.json"
    private const val FILE_VERSION = 1
    private const val MAX_AGE_MS = 12 * 60 * 60 * 1000L // 12 sati

    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private class Snapshot(val items: List<LocalProductItem>, val savedAt: Long) {
        fun isStale() = System.currentTimeMillis() - savedAt > MAX_AGE_MS
    }

    // Pristupa im se samo sa glavne niti
    private var memory: Snapshot? = null
    private var refreshInFlight = false
    private val refreshWaiters = mutableListOf<Pair<(List<LocalProductItem>) -> Unit, (Exception) -> Unit>>()

    /**
     * Isporučuje listu proizvoda što je brže moguće (memorija → fajl → server).
     * [onData] može biti pozvan i DRUGI put, kada pozadinsko osvežavanje donese izmenjenu listu.
     * [onError] se poziva samo ako nema nikakvih podataka za prikaz (ni lokalnih ni sa servera).
     * Svi callback-ovi stižu na glavnoj niti.
     */
    fun load(
        context: Context,
        onData: (List<LocalProductItem>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val appContext = context.applicationContext

        memory?.let { cached ->
            onData(cached.items)
            if (cached.isStale()) refreshInBackground(appContext, onData)
            return
        }

        io.execute {
            val fromDisk = readFromDisk(appContext)
            main.post {
                // Dok se fajl čitao, neko drugi je možda već napunio memoriju
                val snapshot = memory ?: fromDisk?.also { memory = it }
                if (snapshot != null) {
                    onData(snapshot.items)
                    if (snapshot.isStale()) refreshInBackground(appContext, onData)
                } else {
                    // Prvo pokretanje: nema lokalnog indeksa, mora da se sačeka server
                    refresh(appContext, onData, onError)
                }
            }
        }
    }

    // Osvežavanje dok korisnik već gleda stare podatke: greška se tiho ignoriše
    private fun refreshInBackground(context: Context, onData: (List<LocalProductItem>) -> Unit) {
        refresh(context, onData, onError = {})
    }

    private fun refresh(
        context: Context,
        onData: (List<LocalProductItem>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val previous = memory?.items
        refreshWaiters.add({ items: List<LocalProductItem> ->
            // Ne osvežavaj ekran ako se ništa nije promenilo
            if (items != previous) onData(items)
        } to onError)
        if (refreshInFlight) return
        refreshInFlight = true

        FirebaseDatabaseHelper.getAllProducts(
            onResult = { items ->
                memory = Snapshot(items, System.currentTimeMillis())
                io.execute { writeToDisk(context, items) }
                finishRefresh { (success, _) -> success(items) }
            },
            onError = { e ->
                finishRefresh { (_, failure) -> failure(e) }
            }
        )
    }

    private fun finishRefresh(notify: (Pair<(List<LocalProductItem>) -> Unit, (Exception) -> Unit>) -> Unit) {
        refreshInFlight = false
        val waiters = refreshWaiters.toList()
        refreshWaiters.clear()
        waiters.forEach(notify)
    }

    // --- Fajl: {"v":1,"savedAt":..., "items":[[barcode,name,brand,category,isDomestic], ...]} ---

    private fun writeToDisk(context: Context, items: List<LocalProductItem>) {
        try {
            val array = JSONArray()
            for (item in items) {
                array.put(
                    JSONArray()
                        .put(item.barcode)
                        .put(item.name)
                        .put(item.brand)
                        .put(item.category)
                        .put(item.isDomestic)
                )
            }
            val root = JSONObject()
                .put("v", FILE_VERSION)
                .put("savedAt", System.currentTimeMillis())
                .put("items", array)

            // Upis u privremeni fajl pa preimenovanje, da prekid upisa ne ostavi oštećen indeks
            val target = File(context.filesDir, FILE_NAME)
            val tmp = File(context.filesDir, "$FILE_NAME.tmp")
            tmp.writeText(root.toString())
            if (!tmp.renameTo(target)) {
                target.delete()
                tmp.renameTo(target)
            }
        } catch (e: Exception) {
            // Keš nije obavezan — u najgorem slučaju sledeći put se ponovo čita sa servera
        }
    }

    private fun readFromDisk(context: Context): Snapshot? {
        return try {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) return null
            val root = JSONObject(file.readText())
            if (root.optInt("v") != FILE_VERSION) return null
            val array = root.getJSONArray("items")
            val items = ArrayList<LocalProductItem>(array.length())
            for (i in 0 until array.length()) {
                val row = array.optJSONArray(i) ?: continue
                val barcode = row.optString(0)
                if (barcode.isBlank()) continue
                items.add(
                    LocalProductItem(
                        barcode = barcode,
                        name = row.optString(1),
                        brand = row.optString(2),
                        category = row.optString(3),
                        isDomestic = row.optBoolean(4, false)
                    )
                )
            }
            Snapshot(items, root.optLong("savedAt", 0L))
        } catch (e: Exception) {
            // Oštećen fajl ne sme da sruši pretragu — samo ga ignoriši
            null
        }
    }
}
