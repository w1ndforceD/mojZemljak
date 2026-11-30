# ***mojZemljak***

![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84?logo=android&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Firestore-FFCA28?logo=firebase&logoColor=black)
![ML Kit](https://img.shields.io/badge/ML%20Kit-Barcode%20Scanning-4285F4?logo=google&logoColor=white)

**mojZemljak** je Android aplikacija razvijena u Kotlinu koja korisnicima omogućava da skeniranjem bar-koda ili pretragom baze u sekundi provere da li je proizvod u domaćem (srpskom) ili stranom vlasništvu, saznaju više o njegovom poreklu i sastavu i pronađu domaće alternative *(projekat nastao u okviru Novium Hackathon-a 2026)*.

---

## Glavne funkcionalnosti

- **Skeniranje bar-koda (CameraX + ML Kit):** Očitavanje `EAN-13` i `EAN-8` kodova u realnom vremenu direktno na uređaju, uz podršku za blic i haptički odziv pri uspešnom skeniranju.
- **Pretraga baze:** Pretraga proizvoda po nazivu, brendu, kategoriji ili bar-kodu. Podržava unos bez dijakritika (`cokolada` → `čokolada`), višestruke ključne reči i *debounce* filtriranje prilikom kucanja.
- **Ručni unos bar-koda:** Direktna provera unošenjem bar-koda (8–13 cifara) sa početnog ekrana.
- **Vlasništvo i poreklo:** Jasan vizuelni prikaz domaćeg (zeleno) ili stranog (crveno) vlasništva, uz podatke o stvarnom vlasniku (`manufacturer`), državi kapitala (`ownerCompany`) i zemlji porekla (`originCountry`). Za proizvode koji nisu u bazi primenjuje se heuristika prefiksa bar-koda (`860` → Srbija).
- **Domaće alternative:** Za proizvode u stranom vlasništvu prikazuje se kratka lista do 5 domaćih alternativa direktno na ekranu proizvoda, kao i opcija za pregled svih domaćih proizvoda iz iste kategorije.
- **Sastav i aditivi:** Pregled korisnih (`goodSubstances`) i štetnih (`badSubstances`) sastojaka sa prikazom njihovog broja na ekranu detalja.
- **Istorija, omiljeni i statistika:** Lokalno čuvanje do 50 poslednje skeniranih proizvoda iz baze, lista omiljenih artikala i obračun procenta domaćih proizvoda na početnom ekranu.
- **Prijava proizvoda i ispravki:** Slanje predloga za dodavanje novog proizvoda ili prijavljivanje netačnih podataka direktno u bazu.

---

## Dizajn i korisnički interfejs

- **Tamna paleta boja:** Zasnovana na **Slate** nijansama za pozadinu i tipografiju, uz **Emerald** zelenu za domaće proizvode i primarne akcije, crvenu za strano vlasništvo i plavu za državu kapitala.
- **Centralizovani resursi:** Sve boje su definisane u `res/values/colors.xml`, dok su stilovi kartica, dugmadi, polja i teksta organizovani u `res/values/themes.xml` (`Widget.MZ.*`, `MZ.Text.*`).
- **Komponente i navigacija:** Kartice bez senke sa tankim okvirom, suptilni gradijenti, „pill“ bedževi, vektorske ikonice, plutajuća donja navigacija i prilagođeni ekran skenera sa nišanom.
- **Interaktivna stanja i *Edge-to-Edge*:** Dinamički fokus okvira na poljima za unos, namenski ekrani za prazne liste (istorija, omiljeni, pretraga, slični proizvodi) i prikaz preko celog ekrana na novijim verzijama Androida.

---

## Arhitektura i tok kroz aplikaciju

Dijagram prikazuje navigaciju između ekrana (pune linije) i tok podataka između lokalnog skladišta i Cloud Firestore baze (isprekidane linije).

```mermaid
flowchart TD
    subgraph UI["Ekrani"]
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

    subgraph DATA["Podaci"]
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

- **Proizvod pronađen u bazi:** Prikazuju se vlasništvo (`isDomestic`), stvarni vlasnik (`manufacturer`), država kapitala (`ownerCompany`), zemlja porekla (`originCountry`), opis i broj dobrih/loših supstanci. Proizvod se automatski upisuje u istoriju.
- **Dugme „Prikaži slične srpske proizvode“:** Vidljivo isključivo kada je proizvod pronađen u bazi, ima `isDomestic == false` i definisanu kategoriju (`category`). Otvara `SimilarProductsActivity` sa svim domaćim proizvodima iz te kategorije (bez trenutno otvorenog artikla).
- **Sekcija „Domaće alternative iz iste kategorije“:** Prikazuje do 5 domaćih proizvoda iz iste kategorije direktno na ekranu detalja (skrivena ako nema rezultata).
- **Proizvod nije u bazi (ili greška mreže):** Primenjuje se heuristika prefiksa (`860` → Srbija). Artikal se **ne upisuje u istoriju** kako ne bi uticao na statistiku domaćih proizvoda, opcija za slične proizvode je skrivena, a ekran prijave se automatski prebacuje u režim predloga novog proizvoda.

---

## Struktura projekta

| Fajl / Komponenta | Uloga |
| :--- | :--- |
| `MainActivity.kt` | Početni ekran: pokretanje skenera i pretrage, ručni unos bar-koda, navigacija i procenat domaćih proizvoda iz istorije. |
| `scanner/scannerActivity.kt` & `BarcodeAnalyzer.kt` | Upravljanje kamerom (CameraX), detekcija `EAN-13` / `EAN-8` kodova putem ML Kit-a, kontrola blica i haptički odziv. |
| `SearchActivity.kt` | Učitavanje proizvoda iz Firestore-a i lokalno filtriranje (bez dijakritika, više reči, *debounce*). |
| `ProductInfoActivity.kt` | Glavni ekran rezultata: vlasništvo, poreklo, opis, sastav, domaće alternative, omiljeni i upis u istoriju. |
| `SimilarProductsActivity.kt` | Lista svih domaćih proizvoda (`isDomestic == true`) iz iste kategorije kada je skenirani proizvod strani. |
| `MorePInfoActivity.kt` | Detaljan prikaz dobrih (`goodSubstances`) i loših (`badSubstances`) supstanci. |
| `HistoryActivity.kt` & `FavoritesActivity.kt` | Pregled i upravljanje lokalno sačuvanom istorijom i listom omiljenih proizvoda. |
| `ReportActivity.kt` | Forma za predlog novog proizvoda ili prijavu netačnih podataka u kolekciju `prijave`. |
| `HowToUseActivity.kt` & `AboutUsActivity.kt` | Uputstvo za korišćenje i informacije o aplikaciji i autorima. |
| `Database.kt` (`database`) | `FirebaseDatabaseHelper` i model `FirestoreProduct`: upiti po bar-kodu, kategoriji i slanje prijava. |
| `LocalStorageManager.kt` & `LocalProductItem.kt` | Lokalno skladištenje istorije (maks. 50 stavki), omiljenih i statistike preko `SharedPreferences` i JSON-a. |
| `ProductAdapter.kt` | `RecyclerView` adapter za prikaz lista proizvoda sa indikatorima domaćeg/stranog statusa. |
| `EdgeToEdgeHelper.kt` | Podešavanje sistemskih traka i margina za *Edge-to-Edge* prikaz. |
| `res/values/colors.xml` & `themes.xml` | Definicija palete boja, teme i stilova UI komponenti. |
| `res/layout/`, `res/drawable/` | XML definicije ekrana, vektorske ikonice, gradijenti i pozadine. |

---

## Struktura Firebase Firestore baze

Aplikacija koristi **Cloud Firestore** sa dve kolekcije.

### 1. Kolekcija `proizvod`

Svaki dokument predstavlja jedan proizvod. Pretraga se vrši po polju `barcode`, a kao *fallback* po ID-ju dokumenta (koji je najčešće sam bar-kod).

| Polje | Tip | Opis |
| :--- | :--- | :--- |
| `barcode` | `String` | EAN-13 ili EAN-8 bar-kod proizvoda |
| `name` | `String` | Pun naziv proizvoda |
| `brand` | `String` | Naziv brenda |
| `category` | `String` | Kategorija proizvoda (npr. `"čaj"`, `"sokovi"`, `"slatkiši"`) |
| `description` | `String` | Kratak opis proizvoda i vlasničke pozadine brenda |
| `manufacturer` | `String` | Stvarni vlasnik / matična kompanija |
| `ownerCompany` | `String` | Država vlasništva kapitala (npr. `"Srbija"`, `"Velika Britanija"`) |
| `originCountry` | `String` | Zemlja porekla proizvoda |
| `isDomestic` | `Boolean` | `true` ako je brend u domaćem vlasništvu, `false` ako je u stranom |
| `goodSubstances` | `Array<String>` | Lista korisnih sastojaka |
| `badSubstances` | `Array<String>` | Lista štetnih ili nepoželjnih sastojaka |
| `producedInSerbia` | `Boolean` | *Opciono (rezervisano za buduće verzije):* da li se proizvod fizički proizvodi u Srbiji |
| `alternativeBarcodes` | `Array<String>` | *Opciono (rezervisano za buduće verzije):* bar-kodovi preporučenih alternativa |

> **Napomene za rad sa bazom:**
> - **Alternative** se dohvaćaju dinamičkim upitom po istom `category` polju i uslovu `isDomestic == true`. Upit zahteva **tačno poklapanje** naziva kategorije (npr. dosledno `"čaj"`, a ne mešovito `"Čaj"`).
> - **Kotlin mapiranje (`FirestoreProduct`):** Polja koja počinju sa `is` (npr. `isDomestic`) moraju biti anotirana sa `@get:PropertyName("isDomestic") @set:PropertyName("isDomestic")`, kako ih Firestore ne bi mapirao kao `domestic` sa podrazumevanom vrednošću `false`.

### 2. Kolekcija `prijave`

Čuva korisničke prijave poslate kroz `ReportActivity`:

| Polje | Tip | Opis |
| :--- | :--- | :--- |
| `barcode` | `String` | Bar-kod proizvoda (može biti prazan) |
| `productName` | `String` | Naziv proizvoda i brend |
| `reportType` | `String` | `MISSING_PRODUCT` (novi proizvod) ili `WRONG_INFO` (netačni podaci) |
| `comment` | `String` | Komentar korisnika |
| `timestamp` | `Number` | Vreme slanja u milisekundama |

---

## Tehnologije

| Oblast | Tehnologija |
| :--- | :--- |
| Jezik | **Kotlin** 2.0.21 |
| Platforma | **Android** (`minSdk 24` / Android 7.0, `targetSdk` / `compileSdk 36`) |
| Korisnički interfejs | XML layout-i, **Material Design 3** (Material Components 1.14.0), ConstraintLayout, RecyclerView |
| Kamera i skeniranje | **AndroidX CameraX** 1.4.2, **Google ML Kit Barcode Scanning** 17.3.0 (*on-device*) |
| Backend i baza | **Firebase Cloud Firestore** (Firebase BoM 33.7.0) |
| Lokalno skladište | **SharedPreferences** + JSON (`org.json`) |
| Build sistem | **Gradle** 8.13 (Kotlin DSL + Version Catalog), Android Gradle Plugin 8.13.2, Gradle JDK 21 |

**Dozvole:** `CAMERA` i `INTERNET`. Kamera je deklarisana sa `required="false"`, tako da ručni unos bar-koda i pretraga baze rade i na uređajima bez kamere.

---

## Lokalno pokretanje

1. Kloniraj repozitorijum:
   ```bash
   git clone [https://github.com/w1ndforceD/mojZemljak.git](https://github.com/w1ndforceD/mojZemljak.git)
   ```
2. Kreiraj Firebase projekat (ili preuzmi postojeći konfiguracioni fajl), preuzmi **`google-services.json`** i ubaci ga u direktorijum `app/` *(fajl je u `.gitignore` i nije uključen u repozitorijum)*.
3. Otvori projekat u **Android Studiju** i podesi **Gradle JDK** na verziju **21** (*Settings → Build, Execution, Deployment → Build Tools → Gradle*).
4. Pokreni **Sync Project with Gradle Files**, a zatim pokreni aplikaciju (**Run**) na emulatoru ili fizičkom uređaju.
