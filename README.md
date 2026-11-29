# 🇷🇸 mojZemljak

**mojZemljak** je Android aplikacija razvijena u Kotlinu koja korisnicima omogućava da skeniranjem bar-koda ili pretragom baze u sekundi provere da li je proizvod u domaćem (srpskom) ili stranom vlasništvu, saznaju više o njegovom poreklu i sastavu i pronađu domaće alternative.

> Verzija 1.0 • Novium Hackathon 2026

---

## ✨ Glavne funkcionalnosti

- **📷 Skeniranje bar-koda (CameraX + ML Kit):** očitavanje `EAN-13` i `EAN-8` kodova u realnom vremenu, direktno na uređaju, uz blic i haptički odziv (vibraciju) pri uspešnom skeniranju.
- **🔍 Pretraga proizvoda:** pretraga cele baze po nazivu, brendu, kategoriji ili bar-kodu. Radi i bez dijakritika (`cokolada` → `čokolada`), sa više reči odjednom, a rezultati se osvežavaju tek kad korisnik zastane sa kucanjem (*debounce*).
- **⌨️ Ručni unos bar-koda:** direktna provera unošenjem bar-koda (8–13 cifara) sa početnog ekrana.
- **🏭 Vlasništvo i poreklo:** jasan zeleni (domaće) ili crveni (strano) prikaz vlasništva, uz stvarnog vlasnika (`manufacturer`), državu kapitala (`ownerCompany`) i zemlju porekla (`originCountry`). Ako proizvod nije u bazi, primenjuje se heuristika prefiksa bar-koda (`860` → Srbija).
- **🔄 Domaće alternative:** za proizvod u stranom vlasništvu prikazuje se dugme **„Prikaži slične srpske proizvode“** koje otvara listu svih domaćih proizvoda iz iste kategorije, a na samom ekranu proizvoda i kratka lista do 5 alternativa.
- **🧪 Sastav i aditivi:** pregled dobrih (`goodSubstances`) i loših (`badSubstances`) supstanci, sa brojem jednih i drugih na ekranu proizvoda.
- **📊 Istorija, omiljeni i statistika:** lokalno čuvanje do 50 poslednjih proizvoda pronađenih u bazi, lista omiljenih i procenat domaćih proizvoda na početnom ekranu.
- **📢 Prijava proizvoda / ispravke:** predlog novog proizvoda ili prijava netačnih podataka direktno u bazu.

---

## 🎨 Dizajn

- Uvek tamna tema u jednoj paleti boja: **Slate** (pozadine i tekst) i **Emerald** zelena za domaće i glavne akcije, crvena za strano vlasništvo i plava za državu kapitala.
- Sve boje su centralizovane u `res/values/colors.xml`, a stilovi (kartice, dugmad, polja, tekst) u `res/values/themes.xml` (`Widget.MZ.*`, `MZ.Text.*`).
- Moderne kartice bez senke sa tankim okvirom, gradijenti sa blagim sjajem, „pill“ bedževi, vektorske ikonice i plutajuća donja navigacija.
- Skener sa zelenim uglovima nišana i providnim prelazima preko kamere.
- Polja za unos dobijaju zeleni okvir u fokusu; opcije prijave izgledaju kao kartice koje pozelene kada su izabrane.
- Prazne liste (istorija, omiljeni, pretraga, slični proizvodi) imaju ikonicu i poruku.
- *Edge-to-Edge* prikaz preko celog ekrana na novijim verzijama Androida.

---

## 🗺️ Arhitektura i tok kroz aplikaciju

Dijagram je Mermaid *flowchart* (dijagram toka ekrana i pristupa podacima). Pune strelice su navigacija između ekrana, a isprekidane pristup podacima.

```mermaid
flowchart TD
    subgraph UI["📱 Ekrani"]
        Main["MainActivity<br/>Početni ekran i % domaćih"]
        Scanner["ScannerActivity<br/>CameraX + ML Kit"]
        Search["SearchActivity<br/>Pretraga baze"]
        Info["ProductInfoActivity<br/>Detalji proizvoda"]
        MoreInfo["MorePInfoActivity<br/>Dobre i loše supstance"]
        Similar["SimilarProductsActivity<br/>Slični srpski proizvodi"]
        Lists["HistoryActivity / FavoritesActivity"]
        Report["ReportActivity<br/>Prijava proizvoda / greške"]
        Static["HowToUseActivity / AboutUsActivity"]
    end

    subgraph DATA["🗄️ Podaci"]
        Helper["FirebaseDatabaseHelper<br/>(Database.kt)"]
        Local["LocalStorageManager<br/>SharedPreferences + JSON"]
        Proizvod[("Firestore: proizvod")]
        Prijave[("Firestore: prijave")]
    end

    Main -->|Skeniraj bar-kod| Scanner
    Scanner -->|"Vraća očitani bar-kod"| Main
    Main -->|"Skeniran ili ručno unet bar-kod (8+ cifara)"| Info
    Main -->|Pretraga| Search
    Main -->|Istorija / Omiljeni| Lists
    Main -->|Prijavi| Report
    Main -->|Uputstvo / O aplikaciji| Static

    Search -->|Klik na proizvod| Info
    Lists -->|Klik na stavku| Info

    Info -->|Više o sastavu| MoreInfo
    Info -->|"isDomestic == false"| Similar
    Info -->|"Domaća alternativa (do 5)"| Info
    Info -->|Prijavi grešku| Report
    Similar -->|Klik na proizvod| Info

    Info -.->|"getProductByBarcode()"| Helper
    Search -.->|"getAllProducts()"| Helper
    Similar -.->|"getDomesticProductsByCategory()"| Helper
    Report -.->|"sendReport()"| Helper
    Helper -.-> Proizvod
    Helper -.-> Prijave

    Info -.->|Upis istorije / omiljenih| Local
    Lists -.->|Čita / briše listu| Local
    Main -.->|Čita % domaćih| Local
```

### Pravila prikaza na ekranu proizvoda

- **Proizvod pronađen u bazi:** prikazuje se vlasništvo (`isDomestic`), stvarni vlasnik (`manufacturer`), država kapitala (`ownerCompany`), zemlja porekla (`originCountry`), opis i broj dobrih i loših supstanci. Proizvod se upisuje u istoriju.
- **Dugme „Prikaži slične srpske proizvode“:** vidljivo samo kada je proizvod pronađen, `isDomestic == false` i ima popunjen `category`. Otvara `SimilarProductsActivity` sa kategorijom i bar-kodom (taj proizvod se izbacuje iz liste).
- **Sekcija „Domaće alternative iz iste kategorije“:** do 5 domaćih proizvoda iz iste kategorije, direktno na ekranu proizvoda. Ako ih nema, sekcija je sakrivena.
- **Proizvod nije u bazi (ili greška mreže):** primenjuje se heuristika prefiksa (`860` → Srbija), ali se proizvod **ne upisuje u istoriju** (da ne kvari procenat domaćih), a dugme za slične proizvode je sakriveno. Prijava tada automatski postaje „predlog novog proizvoda“.

---

## 📂 Struktura projekta

| Fajl / Komponenta | Uloga |
| :--- | :--- |
| `MainActivity.kt` | Početni ekran: pokretanje skenera, pretrage, ručni unos bar-koda, navigacija i procenat domaćih proizvoda iz istorije. |
| `scanner/scannerActivity.kt` (`ScannerActivity`) & `BarcodeAnalyzer.kt` | Kamera (CameraX), analiza slike pomoću ML Kit-a (`EAN-13` / `EAN-8`), blic, haptički odziv i vraćanje bar-koda početnom ekranu. |
| `SearchActivity.kt` | Učitava sve proizvode iz Firestore-a i filtrira ih lokalno (bez dijakritika, više reči, *debounce*). |
| `ProductInfoActivity.kt` | Glavni ekran rezultata: vlasništvo, poreklo, opis, sastav, domaće alternative, omiljeni i upis u istoriju. |
| `SimilarProductsActivity.kt` | Svi domaći proizvodi (`isDomestic == true`) iz iste kategorije kada je proizvod strani. |
| `MorePInfoActivity.kt` | Liste dobrih (`goodSubstances`) i loših (`badSubstances`) supstanci. |
| `HistoryActivity.kt` & `FavoritesActivity.kt` | Pregled lokalno sačuvane istorije (uz brisanje) i omiljenih proizvoda. |
| `ReportActivity.kt` | Forma za predlog novog proizvoda ili prijavu netačnih podataka u kolekciju `prijave`. |
| `HowToUseActivity.kt` & `AboutUsActivity.kt` | Uputstvo za korišćenje i informacije o aplikaciji i timu. |
| `Database.kt` (paket `database`) | `FirebaseDatabaseHelper` i model `FirestoreProduct`: upit po bar-kodu, svi proizvodi, domaći po kategoriji, slanje prijava. |
| `LocalStorageManager.kt` & `LocalProductItem.kt` | Istorija (maks. 50 stavki), omiljeni i procenat domaćih, preko `SharedPreferences` i JSON-a. |
| `ProductAdapter.kt` | `RecyclerView` adapter za sve liste proizvoda (zeleni / crveni status). |
| `EdgeToEdgeHelper.kt` | Boje sistemskih traka i razmaci za *Edge-to-Edge* prikaz. |
| `res/values/colors.xml` & `themes.xml` | Paleta boja, tema i stilovi komponenti. |
| `res/layout/`, `res/drawable/` | XML izgled ekrana, vektorske ikonice, gradijenti i pozadine. |

---

## 🔥 Struktura Firebase Firestore baze

Aplikacija koristi **Cloud Firestore** sa dve kolekcije.

### 1. Kolekcija `proizvod`
Svaki dokument je jedan proizvod. Proizvod se traži po polju `barcode`, a ako takav dokument ne postoji, po ID-ju dokumenta (zato je ID najčešće sam bar-kod).

| Polje | Tip | Opis |
| :--- | :--- | :--- |
| `barcode` | `String` | EAN-13 ili EAN-8 bar-kod proizvoda |
| `name` | `String` | Pun naziv proizvoda |
| `brand` | `String` | Naziv brenda |
| `category` | `String` | Kategorija proizvoda (npr. `"čaj"`, `"sokovi"`, `"slatkiši"`) |
| `description` | `String` | Kratak opis proizvoda i pozadine brenda |
| `manufacturer` | `String` | Stvarni vlasnik / kompanija |
| `ownerCompany` | `String` | Država vlasništva kapitala (npr. `"Srbija"`, `"Velika Britanija"`) |
| `originCountry` | `String` | Zemlja porekla proizvoda |
| `isDomestic` | `Boolean` | `true` ako je brend u domaćem vlasništvu, `false` ako je u stranom |
| `goodSubstances` | `Array<String>` | Lista korisnih sastojaka |
| `badSubstances` | `Array<String>` | Lista štetnih ili nepoželjnih sastojaka |
| `producedInSerbia` | `Boolean` | *Opciono, trenutno se ne prikazuje u aplikaciji:* da li se proizvod fizički proizvodi u Srbiji |
| `alternativeBarcodes` | `Array<String>` | *Opciono, trenutno se ne koristi u aplikaciji:* bar-kodovi preporučenih alternativa |

> **Alternative** se ne čitaju iz `alternativeBarcodes`, već upitom: isti `category` i `isDomestic == true`. Upit traži **tačno poklapanje** kategorije, pa ona mora biti upisana isto kod svih proizvoda (npr. uvek `"čaj"`, a ne jednom `"Čaj"`).
>
> **Napomena za Kotlin model (`FirestoreProduct`):** polja koja počinju sa `is` (npr. `isDomestic`) moraju imati `@get:PropertyName("isDomestic") @set:PropertyName("isDomestic")`, inače ih Firestore mapira kao `domestic` i vrednost je uvek `false`.

### 2. Kolekcija `prijave`
Čuva korisničke prijave poslate kroz `ReportActivity`:

| Polje | Tip | Opis |
| :--- | :--- | :--- |
| `barcode` | `String` | Bar-kod proizvoda (može biti prazan) |
| `productName` | `String` | Naziv proizvoda i brend |
| `reportType` | `String` | `MISSING_PRODUCT` (novi proizvod) ili `WRONG_INFO` (netačni podaci) |
| `comment` | `String` | Komentar korisnika |
| `timestamp` | `Number` | Vreme slanja (milisekunde) |

---

## 🛠️ Tehnologije

| Oblast | Tehnologija |
| :--- | :--- |
| Jezik | **Kotlin** 2.0.21 |
| Platforma | **Android**: `minSdk 24` (Android 7.0), `targetSdk` / `compileSdk 36` |
| UI | XML layout-i, **Material Design 3** (Material Components 1.14.0), ConstraintLayout, RecyclerView |
| Kamera i skeniranje | **AndroidX CameraX** 1.4.2, **Google ML Kit Barcode Scanning** 17.3.0 (radi na uređaju) |
| Backend | **Firebase Cloud Firestore** (Firebase BoM 33.7.0) |
| Lokalni podaci | **SharedPreferences** + JSON (`org.json`) |
| Build | **Gradle** 8.13 (Kotlin DSL + Version Catalog), Android Gradle Plugin 8.13.2, Gradle JDK 21 |
| Alati | Android Studio, Git + GitHub |

**Dozvole:** `CAMERA` i `INTERNET`. Kamera nije obavezna (`required="false"`), pa ručni unos i pretraga rade i na uređajima bez nje.

---

## 🚀 Lokalno pokretanje

1. Kloniraj repozitorijum:
   ```bash
   git clone https://github.com/w1ndforceD/mojZemljak.git
   ```
2. Preuzmi **`google-services.json`** iz Firebase konzole projekta i ubaci ga u folder `app/` *(fajl je u `.gitignore` i nije javno okačen na repozitorijum)*.
3. Otvori projekat u **Android Studiju** i podesi **Gradle JDK** na verziju **21** (*Settings → Build, Execution, Deployment → Build Tools → Gradle*).
4. Pokreni **Sync Project with Gradle Files**, a zatim **Run** na emulatoru ili telefonu.
