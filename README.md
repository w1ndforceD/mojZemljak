# mojZemljak 🇷🇸

Mobilna Android aplikacija za brzo skeniranje bar-kodova proizvoda radi provere **stvarnog vlasništva brenda** (domaće vs. strano vlasništvo), porekla, nutritivnog sastava (dobre i loše supstance) i predloga domaćih alternativa.

---

## 📱 Glavne funkcionalnosti

- **Početni ekran (`MainView`)** – Pokretanje skenera, ručni unos bar-koda, uvid u procenat domaćih proizvoda u korpi i brza navigacija.
- **Skener kamere (`ScannerView`)** – Zaseban ekran sa kamerom za trenutno očitavanje EAN-13 / EAN-8 bar-kodova i prosleđivanje koda dalje.
- **Informacije o proizvodu (`ProductInfoView`)** – Prikaz pravog vlasnika kapitala, zemlje porekla, statusa (*Domaći* / *Strani vlasnik*) i preporuka domaćih alternativa iz iste kategorije.
- **Detaljan sastav (`MorePInfoView`)** – Pregled dobrih i loših supstanci, aditiva i ključnih nutritivnih napomena.
- **Lokalna istorija i omiljeni (`HistoryView`, `FavoritesView`)** – Brz offline uvid u ranije skenirane i sačuvane domaće proizvode putem `SharedPreferences`.
- **Prijava i predlog proizvoda (`ReportView`)** – Prijava netačnih podataka ili slanje predloga za unos novog bar-koda u bazu.

---

## 🏗️ Arhitektura i UML dijagram (Navigacija + Klase)

```mermaid
classDiagram
    direction TB

    namespace UI_Ekrani {
        class MainView {
            +openScanner()
            +searchManualBarcode(barcode: String)
            +updateDomesticScore()
        }

        class ScannerView {
            +startCamera()
            +toggleFlash()
            +onBarcodeDetected(barcode: String)
        }

        class ProductInfoView {
            +Product currentProduct
            +loadProduct(barcode: String)
            +openMoreInfo()
            +openReport()
            +toggleFavorite()
        }

        class MorePInfoView {
            +displayGoodSubstances(list: List~String~)
            +displayBadSubstances(list: List~String~)
        }

        class ReportView {
            +submitReport(type, barcode, name, comment)
        }

        class HistoryView {
            +loadHistoryList()
        }

        class FavoritesView {
            +loadFavoritesList()
        }

        class HowToUseView
        class AboutUsView
    }

    namespace Logika_i_Baza {
        class FirebaseRepository {
            +getProductByBarcode(barcode: String) Product?
            +getAlternatives(barcodes: List~String~) List~Product~
            +sendReport(report: Report) Boolean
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

        class Report {
            +String reportId
            +String type
            +String barcode
            +String suggestedName
            +String comment
            +Timestamp createdAt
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

    MainView --> ScannerView : 1. Pokreće kameru
    ScannerView --> ProductInfoView : 2. Šalje EXTRA_BARCODE
    MainView --> ProductInfoView : Ručni unos (EXTRA_BARCODE)
    MainView --> HistoryView : Meni
    MainView --> FavoritesView : Meni
    MainView --> ReportView : Meni
    MainView --> HowToUseView : Dugme (?)
    MainView --> AboutUsView : Dugme (i)

    ProductInfoView --> MorePInfoView : Dugme "Više o..." (Product)
    ProductInfoView --> ReportView : Dugme "Nešto ne valja" (barcode)
    HistoryView --> ProductInfoView : Klik na stavku
    FavoritesView --> ProductInfoView : Klik na stavku

    MainView --> LocalStorageManager : Čita % domaćih
    ProductInfoView --> FirebaseRepository : Čita proizvod i alternative
    ProductInfoView --> LocalStorageManager : Upisuje History / Favorites
    ReportView --> FirebaseRepository : Šalje prijavu
    HistoryView --> LocalStorageManager : Čita istoriju
    FavoritesView --> LocalStorageManager : Čita omiljene

    FirebaseRepository ..> Product : Firestore (proizvod)
    FirebaseRepository ..> Report : Firestore (prijave)
    LocalStorageManager ..> LocalProductItem : SharedPreferences
```

---

## 🗄️ Struktura baze podataka (Cloud Firestore)

### Kolekcija `proizvod` (proizvod se traži po polju `barcode`, a ako ga nema — po ID-ju dokumenta)
| Polje | Tip | Opis |
| :--- | :--- | :--- |
| `barcode` | `String` | EAN-13 / EAN-8 bar-kod proizvoda |
| `name` | `String` | Naziv proizvoda |
| `brand` | `String` | Brend proizvoda |
| `category` | `String` | Kategorija (za povezivanje domaćih alternativa) |
| `originCountry` | `String` | Zemlja porekla sirovine / proizvoda |
| `isDomestic` | `Boolean` | `true` ako je vlasnik kapitala domaći |
| `manufacturer` | `String` | Naziv proizvođača / kompanije |
| `ownerCompany` | `String` | Država vlasništva kapitala (npr. "Velika Britanija") |
| `producedInSerbia` | `Boolean` | Da li se proizvodi u Srbiji |
| `description` | `String` | Kratak opis proizvoda |
| `goodSubstances` | `Array<String>` | Dobre supstance / nutritivne napomene |
| `badSubstances` | `Array<String>` | Loše supstance i aditivi |
| `alternativeBarcodes` | `Array<String>` | Bar-kodovi preporučenih alternativa (trenutno se ne koristi u aplikaciji) |

> Domaće alternative se ne čuvaju po proizvodu, već se traže upitom: isti `category` i `isDomestic == true` (najviše 5).

### Kolekcija `prijave` (ID dokumenta se generiše automatski)
| Polje | Tip | Opis |
| :--- | :--- | :--- |
| `barcode` | `String` | Bar-kod na koji se prijava odnosi |
| `productName` | `String` | Naziv proizvoda |
| `reportType` | `String` | `MISSING_PRODUCT` ili `WRONG_INFO` |
| `comment` | `String` | Komentar korisnika |
| `timestamp` | `Number` | Vreme slanja (ms od epohe) |
