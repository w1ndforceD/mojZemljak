# 🇷🇸 mojZemljak

**mojZemljak** je Android aplikacija razvijena u Kotlinu koja korisnicima omogućava da brzim skeniranjem bar-koda ili pretragom baze provere da li je proizvod u domaćem (srpskom) ili stranom vlasništvu, saznaju više o njegovom poreklu i sastojcima i pronađu domaće alternative.

---

## ✨ Glavne funkcionalnosti

- **📷 Skeniranje bar-koda (CameraX + ML Kit):** Brzo očitavanje `EAN-13` i `EAN-8` kodova u realnom vremenu uz podršku za blic i vibraciju pri uspešnom skeniranju.
- **🔍 Pretraga proizvoda (Search Engine):** Pretraživanje baze proizvoda po nazivu, brendu, kategoriji ili bar-kodu bez potrebe za fizičkim skeniranjem.
- **⌨️ Ručni unos bar-koda:** Direktna provera unošenjem bar-koda (minimum 8 cifara) sa početnog ekrana.
- **🏭 Provera vlasničke strukture i porekla:** Jasan vizuelni prikaz da li je brend u domaćem (`isDomestic`) ili stranom vlasništvu, ko je proizvođač (`manufacturer`), gde se proizvodi (`producedInSerbia`) i iz koje zemlje potiče (`ownerCompany`, `originCountry`). Ako proizvod nije u bazi, primenjuje se heuristika prefiksa bar-koda (`860` → Srbija).
- **🔄 Slični srpski proizvodi:** Za svaki proizvod u stranom vlasništvu (`isDomestic == false`), aplikacija prikazuje dugme **„Prikaži slične srpske proizvode“** koje otvara listu domaćih alternativa iz iste kategorije.
- **🧪 Analiza sastojaka:** Detaljan pregled dobrih i loših supstanci u proizvodu (`MorePInfoActivity`).
- **📊 Istorija, omiljeni i statistika:** Lokalno čuvanje do 50 poslednje skeniranih proizvoda, lista omiljenih proizvoda i automatski proračun procenta domaćih proizvoda na početnom ekranu.
- **📢 Prijava proizvoda / ispravke:** Korisnici mogu direktno iz aplikacije da prijave nepostojeći proizvod ili netačne podatke u bazi.

---

## 🗺️ Arhitektura i tok kroz aplikaciju

```mermaid
flowchart TD
    Main[MainActivity<br/>Početni ekran i statistika] -->|Skeniraj bar-kod| Scanner[ScannerActivity<br/>CameraX + ML Kit]
    Main -->|Pretraži proizvode| Search[SearchActivity<br/>Pretraga baze]
    Main -->|Ručni unos 8+ cifara| Info[ProductInfoActivity<br/>Detalji proizvoda]
    Main -->|Istorija / Omiljeni| Lists[History / Favorites]
    Main -->|Prijavi proizvod| Report[ReportActivity]
    Main -->|Uputstvo / O nama| Static[HowToUse / AboutUs]

    Scanner -->|Vraća barcode| Info
    Search -->|Klik na proizvod| Info
    Lists -->|Klik na stavku| Info

    Info -->|Supstance| MoreInfo[MorePInfoActivity<br/>Dobre i loše supstance]
    Info -->|isDomestic == false| Similar[SimilarProductsActivity<br/>Slični srpski proizvodi]
    Info -->|Prijavi grešku| Report
    Similar -->|Klik na alternativu| Info
```

---

## 📂 Struktura projekta

| Fajl / Komponenta | Uloga |
| :--- | :--- |
| `MainActivity.kt` | Početni ekran: pokretanje skenera, pretrage, ručni unos bar-koda, navigacija i prikaz procenta domaćih proizvoda iz istorije. |
| `scanner/scannerActivity.kt` & `BarcodeAnalyzer.kt` | Kamera i analiza slike pomoću CameraX i Google ML Kit-a (`EAN-13` / `EAN-8`), kontrola blica. |
| `SearchActivity.kt` | Ekran za pretragu i filtriranje svih proizvoda iz Firestore baze. |
| `ProductInfoActivity.kt` | Glavni ekran rezultata: prikaz vlasništva, porekla, proizvođača, upis u istoriju i dugme za domaće alternative. |
| `SimilarProductsActivity.kt` | Prikaz svih domaćih proizvoda (`isDomestic == true`) iz iste kategorije kada je skenirani proizvod strani. |
| `MorePInfoActivity.kt` | Prikaz liste dobrih (`goodSubstances`) i loših (`badSubstances`) sastojaka proizvoda. |
| `HistoryActivity.kt` & `FavoritesActivity.kt` | Pregled lokalno sačuvane istorije skeniranja i omiljenih proizvoda. |
| `ReportActivity.kt` | Forma za slanje prijava novih proizvoda ili ispravki u Firestore kolekciju `prijave`. |
| `database/Database.kt` | `FirebaseDatabaseHelper` i data model `FirestoreProduct` (upiti po bar-kodu, pretraga svih proizvoda, filtriranje domaćih po kategoriji, slanje prijava). |
| `LocalStorageManager.kt` | Upravljanje lokalnom istorijom (maks. 50 stavki), omiljenim proizvodima i statistikom putem `SharedPreferences`. |
| `ProductAdapter.kt` | `RecyclerView` adapter za prikaz listi proizvoda (istorija, omiljeni, pretraga, slični proizvodi). |
| `EdgeToEdgeHelper.kt` | Prilagođavanje sistemskih traka (*Edge-to-Edge*) za moderne Android verzije. |

---

## 🔥 Struktura Firebase Firestore baze

Aplikacija koristi **Cloud Firestore** sa dve glavne kolekcije:

### 1. Kolekcija `proizvod`
Svaki dokument predstavlja jedan proizvod (ID dokumenta je najčešće sam bar-kod):

| Polje | Tip | Opis |
| :--- | :--- | :--- |
| `barcode` | `String` | EAN-13 ili EAN-8 bar-kod proizvoda |
| `name` | `String` | Pun naziv proizvoda |
| `brand` | `String` | Naziv brenda |
| `category` | `String` | Kategorija proizvoda (npr. `"čaj"`, `"sokovi"`, `"slatkiši"`) |
| `description` | `String` | Kratak opis proizvoda |
| `manufacturer` | `String` | Naziv proizvođača / kompanije |
| `ownerCompany` | `String` | Država vlasništva kapitala (npr. `"Srbija"`, `"Velika Britanija"`) |
| `originCountry` | `String` | Zemlja porekla sirovine ili proizvoda |
| `isDomestic` | `Boolean` | `true` ako je brend u domaćem vlasništvu, `false` ako je u stranom |
| `producedInSerbia` | `Boolean` | `true` ako se proizvod fizički proizvodi u Srbiji |
| `goodSubstances` | `Array<String>` | Lista korisnih sastojaka |
| `badSubstances` | `Array<String>` | Lista štetnih ili nepoželjnih sastojaka |
| `alternativeBarcodes` | `Array<String>` | Opciona lista bar-kodova preporučenih alternativa |

### 2. Kolekcija `prijave`
Čuva korisničke prijave poslate kroz `ReportActivity`:
- `barcode` (`String`), `productName` (`String`), `reportType` (`String`), `comment` (`String`), `timestamp` (`Number`)

---

## 🛠️ Tehnologije i pokretanje projekta

- **Jezik i UI:** Kotlin, XML Layouts, Material Design 3
- **Kamera i skeniranje:** AndroidX CameraX, Google ML Kit Barcode Scanning
- **Backend:** Firebase Cloud Firestore (`firebase-firestore`)
- **Build okruženje:** Gradle `8.13`, Gradle JDK `21`, `targetSdk = 36`

### Lokalno pokretanje
1. Kloniraj repozitorijum:
   ```bash
   git clone [https://github.com/w1ndforceD/mojZemljak.git](https://github.com/w1ndforceD/mojZemljak.git)
   ```
2. Preuzmi **`google-services.json`** iz Firebase konzole projekta i ubaci ga u folder `app/` *(fajl je u `.gitignore` i nije javno okačen na repozitorijum)*.
3. Otvori projekat u **Android Studiju**, podesi **Gradle JDK** na verziju **21** (*Settings → Build, Execution, Deployment → Build Tools → Gradle*), pokreni **Sync Project with Gradle Files** i klikni **Run**.
