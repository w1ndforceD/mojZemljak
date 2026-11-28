# mojZemljak 🇷🇸

Mobilna Android aplikacija za brzo skeniranje bar-kodova proizvoda radi provere **stvarnog vlasništva brenda** (domaće vs. strano vlasništvo), porekla, nutritivnog sastava (dobre i loše supstance) i predloga domaćih alternativa.

---

## 📱 Glavne funkcionalnosti

* **Skeniranje bar-koda (`MainView`)** – Trenutno očitavanje EAN-13 / EAN-8 bar-koda kamerom i prepoznavanje GS1 prefiksa zemlje.
* **Informacije o proizvodu (`ProductInfoView`)** – Prikaz pravog vlasnika kapitala, zemlje porekla, statusa (*Domaći* / *Strani vlasnik*) i preporuka domaćih alternativa iz iste kategorije.
* **Detaljan sastav (`MorePInfoView`)** – Pregled dobrih i loših supstanci, aditiva i ključnih nutritivnih napomena.
* **Lokalna istorija i omiljeni (`HistoryView`, `FavoritesView`)** – Brz offline uvid u ranije skenirane i sačuvane domaće proizvode putem `SharedPreferences`.
* **Prijava i predlog proizvoda (`ReportView`)** – Prijava netačnih podataka ili slanje predloga za unos novog bar-koda u bazu.

---

## 🧭 Tok navigacije (Activity Flow)

```mermaid
flowchart TD
    Main["MainView<br/>(Početni ekran & Skener bar-koda)"]
    
    Main -->|Skeniran bar-kod| PInfo["ProductInfoView<br/>(Poreklo, pravi vlasnik, domaća alternativa)"]
    Main -->|Meni / Dugme| How["HowToUseView<br/>(Kratko uputstvo)"]
    Main -->|Meni / Dugme| About["AboutUsView<br/>(O aplikaciji i timu)"]
    Main -->|Meni / Dugme| Hist["HistoryView<br/>(Istorija skeniranja - lokalno)"]
    Main -->|Meni / Dugme| Fav["FavoritesView<br/>(Omiljeni proizvodi - lokalno)"]
    
    PInfo -->|"Dugme: Više o..."| MoreP["MorePInfoView<br/>(Sastav: dobre i loše supstance, aditivi)"]
    PInfo -->|"Dugme: Nešto ne valja / Predloži"| Rep["ReportView<br/>(Prijava greške ili predlog po ID/imenu)"]
    PInfo -->|"Dodaj u omiljene"| Fav
    
    Hist -->|Klik na stavku| PInfo
    Fav -->|Klik na stavku| PInfo
```
---
## 🏗️ Arhitektura i UML dijagram klasa

classDiagram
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
    }

    class MainView {
        +startScanner()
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

    MainView --> ProductInfoView : šalje EXTRA_BARCODE
    ProductInfoView --> MorePInfoView : prosleđuje Product
    ProductInfoView --> ReportView : prosleđuje barcode
    ProductInfoView --> FirebaseRepository : čita iz Firestore
    ProductInfoView --> LocalStorageManager : čuva u History / Favorites
    ReportView --> FirebaseRepository : upisuje u Firestore
    HistoryView --> LocalStorageManager : čita SharedPreferences
    FavoritesView --> LocalStorageManager : čita SharedPreferences
    FirebaseRepository ..> Product : vraća
    FirebaseRepository ..> Report : šalje
    LocalStorageManager ..> LocalProductItem : kešira
    ```
