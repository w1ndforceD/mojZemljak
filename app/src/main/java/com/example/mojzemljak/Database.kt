package com.example.mojzemljak.database

import android.util.Log
import android.widget.TextView
import com.example.mojzemljak.LocalProductItem
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.PropertyName

// Polja su "var" da bi Firestore mogao da ih postavi pri toObject().
// Kotlin getter za "isDomestic" se zove isDomestic(), pa bi ga Firestore bez
// @PropertyName mapirao na polje "domestic" i vrednost bi uvek bila false.
data class FirestoreProduct(
    var barcode: String = "",
    var name: String = "",
    var brand: String = "",
    var category: String = "",
    @get:PropertyName("isDomestic") @set:PropertyName("isDomestic")
    var isDomestic: Boolean = false,
    var ownerCompany: String = "",
    var ownerCountry: String = "",
    var originCountry: String = "",
    var description: String = "",
    var goodSubstances: List<String> = emptyList(),
    var badSubstances: List<String> = emptyList()
)

// Kolegina originalna test funkcija (ostavljamo je da mu ništa ne pukne)
fun ucitajProizvode(tekst: TextView) {
    FirebaseFirestore.getInstance()
        .collection("proizvod")
        .get()
        .addOnSuccessListener { result ->
            val sb = StringBuilder()
            for (doc in result) {
                sb.append("${doc.id} => ${doc.data}\n")
            }
            tekst.text = sb.toString()
        }
        .addOnFailureListener { e ->
            Log.e("FIRESTORE", "Greska", e)
        }
}

object FirebaseDatabaseHelper {

    private val db = FirebaseFirestore.getInstance()

    // Traži proizvod po polju "barcode" (ili po ID-ju dokumenta u kolekciji "proizvod")
    fun getProductByBarcode(
        barcode: String,
        onFound: (FirestoreProduct, List<LocalProductItem>) -> Unit,
        onNotFound: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        db.collection("proizvod")
            .whereEqualTo("barcode", barcode)
            .limit(1)
            .get()
            .addOnSuccessListener { querySnapshot ->
                val doc = querySnapshot.documents.firstOrNull()
                if (doc != null) {
                    val product = doc.toObject(FirestoreProduct::class.java)?.copy(barcode = barcode)
                    if (product != null) {
                        loadDomesticAlternatives(product.category, barcode) { alternatives ->
                            onFound(product, alternatives)
                        }
                    } else {
                        onNotFound()
                    }
                } else {
                    // Fallback: proveri da li je kolega stavio sam bar-kod kao ID dokumenta
                    db.collection("proizvod").document(barcode).get()
                        .addOnSuccessListener { directDoc ->
                            val product = directDoc.toObject(FirestoreProduct::class.java)?.copy(barcode = barcode)
                            if (directDoc.exists() && product != null) {
                                loadDomesticAlternatives(product.category, barcode) { alternatives ->
                                    onFound(product, alternatives)
                                }
                            } else {
                                onNotFound()
                            }
                        }
                        .addOnFailureListener { onError(it) }
                }
            }
            .addOnFailureListener { onError(it) }
    }

    // Učitava domaće alternative iz iste kategorije
    private fun loadDomesticAlternatives(
        category: String,
        excludeBarcode: String,
        onResult: (List<LocalProductItem>) -> Unit
    ) {
        if (category.isBlank()) {
            onResult(emptyList())
            return
        }

        db.collection("proizvod")
            .whereEqualTo("category", category)
            .whereEqualTo("isDomestic", true)
            .limit(5)
            .get()
            .addOnSuccessListener { result ->
                val list = result.documents.mapNotNull { doc ->
                    val p = doc.toObject(FirestoreProduct::class.java) ?: return@mapNotNull null
                    val code = p.barcode.ifBlank { doc.id }
                    if (code == excludeBarcode) return@mapNotNull null
                    LocalProductItem(
                        barcode = code,
                        name = p.name,
                        brand = p.brand,
                        category = p.category,
                        isDomestic = true
                    )
                }
                onResult(list)
            }
            .addOnFailureListener {
                onResult(emptyList())
            }
    }

    // Šalje prijavu korisnika u kolekciju "prijave"
    fun sendReport(
        barcode: String,
        productName: String,
        reportType: String,
        comment: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val reportData = hashMapOf(
            "barcode" to barcode,
            "productName" to productName,
            "reportType" to reportType,
            "comment" to comment,
            "timestamp" to System.currentTimeMillis()
        )
        db.collection("prijave")
            .add(reportData)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onError(it) }
    }
}