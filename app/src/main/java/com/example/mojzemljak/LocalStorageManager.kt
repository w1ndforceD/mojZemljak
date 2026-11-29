package com.example.mojzemljak

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class LocalStorageManager(context: Context) {

    private val prefs = context.getSharedPreferences("moj_zemljak_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_HISTORY = "history_list"
        private const val KEY_FAVORITES = "favorites_list"
    }

    // --- ISTORIJA ---
    fun addToHistory(item: LocalProductItem) {
        val list = getHistory().toMutableList()
        // Ukloni ako već postoji da bi se prebacio na sam vrh liste
        list.removeAll { it.barcode == item.barcode }
        list.add(0, item)
        // Čuvaj poslednjih 50 skeniranih proizvoda
        val trimmed = if (list.size > 50) list.take(50) else list
        saveList(KEY_HISTORY, trimmed)
    }

    fun getHistory(): List<LocalProductItem> = loadList(KEY_HISTORY)

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    // --- OMILJENI ---
    fun toggleFavorite(item: LocalProductItem): Boolean {
        val list = getFavorites().toMutableList()
        val exists = list.any { it.barcode == item.barcode }
        if (exists) {
            list.removeAll { it.barcode == item.barcode }
        } else {
            list.add(0, item)
        }
        saveList(KEY_FAVORITES, list)
        return !exists // vraća true ako je sada u omiljenim
    }

    fun isFavorite(barcode: String): Boolean {
        return getFavorites().any { it.barcode == barcode }
    }

    fun getFavorites(): List<LocalProductItem> = loadList(KEY_FAVORITES)

    // --- STATISTIKA ZA POČETNI EKRAN ---
    fun getDomesticPercentage(): Int {
        val history = getHistory()
        if (history.isEmpty()) return 0
        val domesticCount = history.count { it.isDomestic }
        return (domesticCount * 100) / history.size
    }

    // --- INTERNA JSON SERIJALIZACIJA (bez dodatnih biblioteka) ---
    private fun saveList(key: String, list: List<LocalProductItem>) {
        val jsonArray = JSONArray()
        for (item in list) {
            val obj = JSONObject().apply {
                put("barcode", item.barcode)
                put("name", item.name)
                put("brand", item.brand)
                put("category", item.category)
                put("isDomestic", item.isDomestic)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(key, jsonArray.toString()).apply()
    }

    private fun loadList(key: String): List<LocalProductItem> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        val result = mutableListOf<LocalProductItem>()
        // Oštećen ili zastareo JSON ne sme da sruši aplikaciju — samo vrati praznu listu
        val jsonArray = try {
            JSONArray(raw)
        } catch (e: JSONException) {
            return emptyList()
        }
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.optJSONObject(i) ?: continue
            val barcode = obj.optString("barcode")
            if (barcode.isBlank()) continue
            result.add(
                LocalProductItem(
                    barcode = barcode,
                    name = obj.optString("name"),
                    brand = obj.optString("brand"),
                    category = obj.optString("category"),
                    isDomestic = obj.optBoolean("isDomestic", false)
                )
            )
        }
        return result
    }
}