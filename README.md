# mojZemljak 🇷🇸

Mobilna Android aplikacija za brzo skeniranje bar-kodova proizvoda radi provere **stvarnog vlasništva brenda** (domaće vs. strano vlasništvo), zemlje porekla, nutritivnog sastava (dobre i loše supstance) i predloga domaćih alternativa.

---

## 📱 Glavne funkcionalnosti

- **Početni ekran (`MainActivity`)** – Pokretanje skenera putem `ActivityResultLauncher`-a, ručni unos bar-koda, praćenje procenta domaćih proizvoda u korpi i brza donja navigacija.
- **Skener kamere (`ScannerActivity` + `BarcodeAnalyzer`)** – Ekran sa kamerom u realnom vremenu (CameraX + Google ML Kit), okvirom za pozicioniranje bar-koda, haptičkim odzivom pri očitavanju i kontrolom blica (EAN-13 / EAN-8).
- **Informacije o proizvodu (`ProductInfoActivity`)** – Prikaz pravog vlasnika kapitala, zemlje porekla, statusa (*Domaći* / *Strani vlasnik*) i liste domaćih alternativa iz iste kategorije.
- **Detaljan sastav (`MorePInfoActivity`)** – Pregled dobrih i loših supstanci, aditiva i nutritivnih napomena.
- **Lokalna istorija i omiljeni (`HistoryActivity`, `FavoritesActivity`)** – Brz offline uvid u ranije skenirane i sačuvane proizvode putem `SharedPreferences` (`LocalStorageManager`).
- **Prijava i predlog proizvoda (`ReportActivity`)** – Prijava netačnih podataka o proizvodu ili slanje predloga za unos novog bar-koda direktno u Cloud Firestore.

---

## 🛠️ Tehnologije i biblioteke

- **Jezik & UI:** Kotlin, XML (Material Design 3, ConstraintLayout, RecyclerView, Edge-to-Edge sistem)
- **Kamera i skeniranje:** AndroidX CameraX (`1.4.2`), Google ML Kit Barcode Scanning (`17.3.0`), Guava (`33.3.1-android`)
- **Backend & Baza:** Firebase Cloud Firestore
- **Lokalno skladište:** Android `SharedPreferences` + JSON serijalizacija (`Gson`)

---

## 🏗️ Arhitektura i UML dijagram (Navigacija + Klase)

```mermaid
classDiagram
    direction TB

    namespace UI_Ekrani {
        class MainActivity {
            -ActivityResultLauncher scannerLauncher
            +openScanner()
            +handleManualSearch()
            +openProductInfo(barcode: String)
        }

        class ScannerActivity {
            +String EXTRA_BARCODE
            -PreviewView previewView
            -BarcodeAnalyzer barcodeAnalyzer
            -Boolean isFlashlightOn
            +startCamera()
            +toggleFlash()
        }

        class BarcodeAnalyzer {
            -BarcodeScanner scanner
            -Boolean hasScanned
            +analyze(imageProxy: ImageProxy)
            +close()
        }

        class ProductInfoActivity {
            -Product currentProduct
            +loadProduct(barcode: String)
            +loadAlternatives(barcodes: List~String~)
            +openMoreInfo()
            +openReport()
            +toggleFavorite()
        }

        class MorePInfoActivity {
            +displayGoodSubstances(list: List~String~)
            +displayBadSubstances(list: List~String~)
        }

        class ReportActivity {
            +submitReport(type, barcode, productName, comment)
        }

        class HistoryActivity {
            +loadHistoryList()
        }

        class FavoritesActivity {
            +loadFavoritesList()
        }

        class HowToUseActivity
        class AboutUsActivity
    }

    namespace Logika_i_Baza {
        class Database {
            -FirebaseFirestore db
            +getProductByBarcode(barcode: String, callback)
            +getAlternatives(barcodes: List~String~, callback)
            +sendReport(reportData: Map, callback)
        }

        class LocalStorageManager {
            +saveToHistory(item: LocalProductItem)
            +getHistory() List~LocalProductItem~
            +toggleFavorite(item: LocalProductItem)
            +getFavorites() List~LocalProductItem~
            +getDomesticPercentage() Int
        }
    }

    namespace Modeli_Podataka {
        class Product {
            +String barcode
            +String name
            +String brand
            +String category
            +String originCountry
            +String ownerCompany
            +Boolean isDomestic
            +String description
            +List~String~ goodSubstances
            +List~String~ badSubstances
            +List~String~ alternativeBarcodes
        }

        class LocalProductItem {
            +String barcode
            +String name
            +String brand
            +String category
            +Boolean isDomestic
            +Long scannedAt
        }
    }

    MainActivity --> ScannerActivity : 1. Pokreće kameru (forResult)
    ScannerActivity *-- BarcodeAnalyzer : Analizira frejmove (ML Kit)
    ScannerActivity --> MainActivity : 2. Vraća EXTRA_BARCODE
    MainActivity --> ProductInfoActivity : 3. Otvara detalje (EXTRA_BARCODE)
    MainActivity --> HistoryActivity : Donja navigacija
    MainActivity --> FavoritesActivity : Donja navigacija
    MainActivity --> ReportActivity : Donja navigacija
    MainActivity --> HowToUseActivity : Gornji meni
    MainActivity --> AboutUsActivity : Gornji meni

    ProductInfoActivity --> MorePInfoActivity : Dugme "Više o sastavu"
    ProductInfoActivity --> ReportActivity : Dugme "Prijavi grešku"
    HistoryActivity --> ProductInfoActivity : Klik na stavku
    FavoritesActivity --> ProductInfoActivity : Klik na stavku

    MainActivity --> LocalStorageManager : Čita % domaćih
    ProductInfoActivity --> Database : Čita proizvod i alternative
    ProductInfoActivity --> LocalStorageManager : Upisuje History / Favorites
    ReportActivity --> Database : Upisuje prijavu
    HistoryActivity --> LocalStorageManager : Čita istoriju
    FavoritesActivity --> LocalStorageManager : Čita omiljene

    Database ..> Product : Firestore (proizvod)
    Database ..> ReportActivity : Firestore (prijave)
    LocalStorageManager ..> LocalProductItem : SharedPreferences
```

---

## 🗄️ Struktura baze podataka (Cloud Firestore)

### 1. Kolekcija `proizvod` (ID dokumenta = `barcode`)
| Polje | Tip | Opis |
| :--- | :--- | :--- |
| `barcode` | `String` | EAN-13 / EAN-8 bar-kod proizvoda |
| `name` | `String` | Naziv proizvoda |
| `brand` | `String` | Brend proizvoda |
| `category` | `String` | Kategorija (za povezivanje domaćih alternativa) |
| `originCountry` | `String` | Zemlja proizvodnje / porekla |
| `ownerCompany` | `String` | Stvarni vlasnik kapitala / matična kompanija |
| `isDomestic` | `Boolean` | `true` ako je u domaćem vlasništvu, `false` ako je u stranom |
| `description` | `String` | Kratak opis i napomena o vlasništvu |
| `goodSubstances` | `Array<String>` | Lista korisnih sastojaka i nutritivnih prednosti |
| `badSubstances` | `Array<String>` | Lista štetnih aditiva, šećera ili alergena |
| `alternativeBarcodes` | `Array<String>` | Lista bar-kodova domaćih zamenskih proizvoda |

### 2. Kolekcija `prijave` (automatski generisan ID dokumenta)
| Polje | Tip | Opis |
| :--- | :--- | :--- |
| `barcode` | `String` | Bar-kod proizvoda na koji se prijava odnosi |
| `productName` | `String` | Predloženi ili postojeći naziv proizvoda |
| `reportType` | `String` | Tip prijave (npr. `MISSING_PRODUCT`, `WRONG_INFO`) |
| `comment` | `String` | Dodatni opis ili napomena korisnika |
| `timestamp` | `Number` | Vremenska oznaka slanja prijave (Unix timestamp) |

---

## 🚀 Pokretanje projekta lokalno

1. Kloniraj repozitorijum:
   ```bash
   git clone [https://github.com/w1ndforceD/mojZemljak.git](https://github.com/w1ndforceD/mojZemljak.git)
   ```
2. Otvori projekat u **Android Studio**-u.
3. Ubaci svoj Firebase konfiguracioni fajl `google-services.json` u folder `app/`.
4. Klikni **Sync Project with Gradle Files** i pokreni aplikaciju na uređaju (**Run ▶**).
