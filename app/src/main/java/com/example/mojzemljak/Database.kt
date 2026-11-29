package com.example.mojzemljak.database

import android.os.Handler
import android.os.Looper
import com.example.mojzemljak.LocalProductItem
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.PropertyName
import java.util.concurrent.Executors

// Model 1:1 sa dokumentom u kolekciji "proizvod".
// Polja su "var" da bi Firestore mogao da ih postavi pri toObject().
// Kotlin getter za "isDomestic" se zove isDomestic(), pa bi ga Firestore bez
// @PropertyName mapirao na polje "domestic" i vrednost bi uvek bila false.
// "producedInSerbia" nema prefiks "is" (getter je getProducedInSerbia()), pa se
// mapira ispravno i bez anotacije — anotacija je tu samo radi eksplicitnosti.
data class FirestoreProduct(
    var barcode: String = "",
    var name: String = "",
    var brand: String = "",
    var category: String = "",
    var description: String = "",
    var manufacturer: String = "",   // naziv proizvođača / kompanije
    var ownerCompany: String = "",   // država vlasništva kapitala (npr. "Velika Britanija")
    var originCountry: String = "",  // zemlja porekla sirovine / proizvoda
    @get:PropertyName("isDomestic") @set:PropertyName("isDomestic")
    var isDomestic: Boolean = false,
    @get:PropertyName("producedInSerbia") @set:PropertyName("producedInSerbia")
    var producedInSerbia: Boolean = false,
    var goodSubstances: List<String> = emptyList(),
    var badSubstances: List<String> = emptyList(),
    var alternativeBarcodes: List<String> = emptyList()
)

fun FirestoreProduct.toLocalItem() = LocalProductItem(
    barcode = barcode,
    name = name,
    brand = brand,
    category = category,
    isDomestic = isDomestic
)

object FirebaseDatabaseHelper {

    private val db = FirebaseFirestore.getInstance()
    private val background = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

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

    // Učitava sve proizvode iz kolekcije "proizvod" (za lokalni indeks pretrage, SearchIndexRepository).
    // Hiljade dokumenata se obrađuju na pozadinskoj niti, i čitaju se samo polja potrebna za
    // pretragu (bez toObject() refleksije nad celim dokumentom), pa se ekran ne zamrzava.
    // Callback-ovi stižu na glavnoj niti.
    fun getAllProducts(
        onResult: (List<LocalProductItem>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        db.collection("proizvod")
            .get()
            .addOnSuccessListener(background) { result ->
                val list = result.documents.mapNotNull { doc ->
                    try {
                        LocalProductItem(
                            // Ako polje barcode nije popunjeno, bar-kod je ID dokumenta
                            barcode = doc.get("barcode")?.toString().orEmpty().ifBlank { doc.id },
                            name = doc.get("name")?.toString().orEmpty(),
                            brand = doc.get("brand")?.toString().orEmpty(),
                            category = doc.get("category")?.toString().orEmpty(),
                            isDomestic = doc.get("isDomestic") as? Boolean ?: false
                        )
                    } catch (e: Exception) {
                        null // Jedan neispravan dokument ne sme da obori celu pretragu
                    }
                }
                mainHandler.post { onResult(list) }
            }
            .addOnFailureListener { onError(it) }
    }

    // Svi domaći proizvodi iz date kategorije (category == category && isDomestic == true),
    // bez proizvoda čiji je bar-kod excludeBarcode. Koristi ga SimilarProductsActivity.
    fun getDomesticProductsByCategory(
        category: String,
        excludeBarcode: String,
        onResult: (List<FirestoreProduct>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        queryDomesticByCategory(category, excludeBarcode, limit = null, onResult, onError)
    }

    // Kratka lista (do 5) domaćih alternativa za sekciju na ekranu proizvoda
    private fun loadDomesticAlternatives(
        category: String,
        excludeBarcode: String,
        onResult: (List<LocalProductItem>) -> Unit
    ) {
        queryDomesticByCategory(
            category, excludeBarcode, limit = 6,
            onResult = { list -> onResult(list.take(5).map { it.toLocalItem() }) },
            onError = { onResult(emptyList()) }
        )
    }

    private fun queryDomesticByCategory(
        category: String,
        excludeBarcode: String,
        limit: Long?,
        onResult: (List<FirestoreProduct>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        if (category.isBlank()) {
            onResult(emptyList())
            return
        }

        var query = db.collection("proizvod")
            .whereEqualTo("category", category)
            .whereEqualTo("isDomestic", true)
        if (limit != null) query = query.limit(limit)

        query.get()
            .addOnSuccessListener { result ->
                val list = result.documents.mapNotNull { doc ->
                    val p = doc.toObject(FirestoreProduct::class.java) ?: return@mapNotNull null
                    // Ako polje barcode nije popunjeno, bar-kod je ID dokumenta
                    val code = p.barcode.ifBlank { doc.id }
                    if (code == excludeBarcode) null else p.copy(barcode = code)
                }
                onResult(list)
            }
            .addOnFailureListener { onError(it) }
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