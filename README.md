# GlucoGuide <img src="https://github.com/user-attachments/assets/ec80e176-fad5-4c84-a502-b30810ace9a5" alt="logo" width="40">

### An Android health companion for people with diabetes

[![Release](https://img.shields.io/badge/Release-3.14.0-2C997A)](https://github.com/Shib-Sankar-Das/GlucoGuide/releases)
![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-24-blue)
![Build](https://img.shields.io/badge/Build-Gradle%208.7-02303A?logo=gradle&logoColor=white)
[![License](https://img.shields.io/badge/License-GPLv3-orange)](LICENSE.txt)

GlucoGuide combines a private diabetes diary with an AI risk check, food analysis, lab bookings, a medicine store, a doctor directory and health articles.

The diary works without an internet connection and stays on the phone. Everything that belongs to an account, such as orders and appointments, is stored in Firebase.

<p align="center">
  <img src="docs/screenshots/home.webp" alt="Home screen" width="200">
  <img src="docs/screenshots/dashboard.webp" alt="Diary dashboard" width="200">
  <img src="docs/screenshots/diary_timeline.webp" alt="Diary timeline" width="200">
  <img src="docs/screenshots/medicare.webp" alt="MediCare screen" width="200">
</p>

> **Medical disclaimer:** GlucoGuide is an educational and self-management aid. Its risk check, statistics and insulin calculator are **not** a medical diagnosis or treatment advice. A result such as "You are safe!" only describes the output of a statistical model. Always ask a healthcare professional before you make a health decision.

## Contents

- [Features](#features)
- [Architecture](#architecture)
- [Security and privacy](#security-and-privacy)
- [Download](#download)
- [Build from source](#build-from-source)
- [Test](#test)
- [Set up the backend](#set-up-the-backend)
- [Publish a release](#publish-a-release)
- [Known limitations](#known-limitations)
- [Credits and license](#credits-and-license)

---

## Features

| Area | What you can do | Needs internet |
|------|-----------------|:---:|
| [Account](#1-account) | Sign up, confirm your email address, log in, reset your password | Yes |
| [AI risk check](#2-ai-diabetes-risk-check) | Estimate the diabetes risk from eight health values | Yes |
| [Health diary](#3-health-diary) | Record nine kinds of measurements, see trends, set reminders, export and back up | No |
| [Nutrition](#4-nutrition) | Analyze a photo of your food, scan a code, search a food database | Partly |
| [Lab tests](#5-lab-tests) | Compare labs, book and cancel appointments | Yes |
| [Medicine store](#6-medicine-store) | Search medicines, fill a cart, place and cancel orders | Yes |
| [Doctors](#7-doctors) | Keep the contact details of your doctors | Yes |
| [Articles](#8-health-articles) | Read and search current health news | Yes |

The screenshots were taken in an emulator. Their people, labs, medicines, prices and food results are sample data.

### 1. Account

Sign up with an email address or with Google. An account with an email address can only be used after the address has been confirmed. Passwords need at least eight characters with letters and digits.

| Log in | Sign up | Confirm the address | Profile and logout |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/login.webp" alt="Login" width="190"> | <img src="docs/screenshots/signup.webp" alt="Sign up" width="190"> | <img src="docs/screenshots/verify_email.webp" alt="Email confirmation dialog" width="190"> | <img src="docs/screenshots/profile.webp" alt="Profile with logout button" width="190"> |

### 2. AI diabetes risk check

Enter your age, BMI, blood pressure, glucose, insulin, diabetes pedigree function, number of pregnancies and skin thickness. A hosted machine learning model, trained on the Pima Indians Diabetes dataset, returns its estimate. Each value has to be within a plausible range before it is sent.

The model runs on a server that sleeps when nobody uses it, so the first answer can take up to two minutes. The training notebooks are in [`ml/`](ml/).

| Enter values | Result |
|:---:|:---:|
| <img src="docs/screenshots/predictor.webp" alt="Risk check form" width="190"> | <img src="docs/screenshots/prediction.webp" alt="Risk check result" width="190"> |

### 3. Health diary

Open the diary with **Tracker** on the home screen. It works offline and is available in English, German, Spanish, French and Italian.

**Overview, timeline and log.** The overview shows the latest blood sugar value, today's counts, averages, an estimated HbA1c and the trend of the week. The timeline draws one day as a chart, and the log lists all entries.

| Overview | Timeline | Log | Menu |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/dashboard.webp" alt="Overview" width="190"> | <img src="docs/screenshots/diary_timeline.webp" alt="Timeline" width="190"> | <img src="docs/screenshots/diary_log.webp" alt="Log" width="190"> | <img src="docs/screenshots/drawer.webp" alt="Menu" width="190"> |

**Entries.** One entry can hold blood sugar, insulin, meal, activity, HbA1c, weight, pulse, blood pressure and oxygen saturation, plus a note, tags and the food you ate. Carbohydrates are calculated from the food. You can search entries by note or tag.

| New entry | Measurements | Edit an entry | Search |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/entry_filled.webp" alt="New entry" width="190"> | <img src="docs/screenshots/entry_categories.webp" alt="Available measurements" width="190"> | <img src="docs/screenshots/entry_edit.webp" alt="Edit an entry" width="190"> | <img src="docs/screenshots/diary_search.webp" alt="Search entries" width="190"> |

**Statistics and reminders.** Averages, trend and distribution are available for a week, a month, a quarter or a year. A reminder notifies you when it is time for the next measurement. It is restored after the phone restarts or the app is updated.

| Statistics | Reminder | Tags | Settings |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/diary_statistics.webp" alt="Statistics" width="190"> | <img src="docs/screenshots/reminder.webp" alt="Reminder notification" width="190"> | <img src="docs/screenshots/tags.webp" alt="Tags" width="190"> | <img src="docs/screenshots/diary_settings.webp" alt="Settings" width="190"> |

In the settings you can change units, target ranges, meal and correction factors, basal rate, theme, start screen and the order of measurements.

**Export and backup.** Export any period as PDF or CSV, then open or share the file. A backup contains the whole diary, including tags and food, and can be restored on another phone.

| Export | History | Share |
|:---:|:---:|:---:|
| <img src="docs/screenshots/diary_export.webp" alt="Export options" width="190"> | <img src="docs/screenshots/export_history.webp" alt="Export history" width="190"> | <img src="docs/screenshots/export_share.webp" alt="Share an export" width="190"> |

**One diary per account.** The diary belongs to the first account that opens it. Anyone else who logs in on the same phone can't read it. They can only erase it and start their own.

**Insulin calculator.** The `beta` build also suggests a bolus from your blood sugar, carbohydrates and personal factors.

| Diary of another account | Insulin calculator (`beta` only) |
|:---:|:---:|
| <img src="docs/screenshots/diary_locked.webp" alt="Locked diary" width="190"> | <img src="docs/screenshots/calculator.webp" alt="Insulin calculator" width="190"> |

### 4. Nutrition

- **Photo:** take a picture of your food and get the glycemic index, carbohydrates, fiber, sugar, protein and fat. This needs the [food scan service](#food-scan-service).
- **Barcode and QR code:** scan a package to read its code.
- **Food database:** open **Food** in the diary to search common foods offline and more products in Open Food Facts, or add your own.

| Nutrition | Photo analysis | Code scanner |
|:---:|:---:|:---:|
| <img src="docs/screenshots/nutrition.webp" alt="Nutrition menu" width="190"> | <img src="docs/screenshots/food_scan.webp" alt="Photo analysis in the virtual room of the emulator" width="190"> | <img src="docs/screenshots/code_scanner.webp" alt="Code scanner in the virtual room of the emulator" width="190"> |

| Food search | Your own food | Nutrients |
|:---:|:---:|:---:|
| <img src="docs/screenshots/food_search.webp" alt="Food search" width="190"> | <img src="docs/screenshots/food_new.webp" alt="Add food" width="190"> | <img src="docs/screenshots/food_nutriments.webp" alt="Nutrients of a food" width="190"> |

### 5. Lab tests

Choose a lab, compare its tests and prices, and read how to prepare. Then pick a date and time. Dates in the past can't be selected, and you are told if the price has changed before you book. Appointments can be cancelled.

| Labs | Tests and prices | Book | Appointments | Details |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/labs.webp" alt="Labs" width="160"> | <img src="docs/screenshots/lab_packages.webp" alt="Tests of a lab" width="160"> | <img src="docs/screenshots/lab_booking.webp" alt="Book a test" width="160"> | <img src="docs/screenshots/appointments.webp" alt="Appointments" width="160"> | <img src="docs/screenshots/appointment_details.webp" alt="Appointment details" width="160"> |

### 6. Medicine store

Search the catalogue, check price and availability, and add up to ten medicines to the cart. Sold-out medicines can't be ordered. Enter an address and a delivery time, then choose UPI or cash on delivery. Single items of an order can be cancelled until it has been delivered.

The app only records the chosen payment method. It doesn't process payments.

| Store | Medicine | Cart | Orders | Order details |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/store.webp" alt="Store" width="160"> | <img src="docs/screenshots/medicine_details.webp" alt="Medicine details" width="160"> | <img src="docs/screenshots/cart.webp" alt="Cart" width="160"> | <img src="docs/screenshots/orders.webp" alt="Orders" width="160"> | <img src="docs/screenshots/order_details.webp" alt="Order details" width="160"> |

### 7. Doctors

Save the name, speciality, address, hospital, email address and phone number of each doctor, and mark the one who is treating you at the moment.

| Doctors | Add a doctor | Details |
|:---:|:---:|:---:|
| <img src="docs/screenshots/doctors.webp" alt="Doctors" width="190"> | <img src="docs/screenshots/doctor_form.webp" alt="Add a doctor" width="190"> | <img src="docs/screenshots/doctor_details.webp" alt="Doctor details" width="190"> |

### 8. Health articles

Read current articles from the Health Shots news feed, search them by title, and open the full text in your browser.

| Articles | Search | Article |
|:---:|:---:|:---:|
| <img src="docs/screenshots/articles.webp" alt="Articles" width="190"> | <img src="docs/screenshots/articles_search.webp" alt="Search articles" width="190"> | <img src="docs/screenshots/article_detail.webp" alt="Article" width="190"> |

---

## Architecture

GlucoGuide is a native Android app written in Java. It has two parts with separate storage:

- the **online part** (account, store, labs, doctors, articles), which uses Firebase and a few web services
- the **diary**, which is based on the open source app Diaguard and stores its data in SQLite on the phone

### System overview

```mermaid
flowchart LR
    subgraph phone["Android app"]
        online["Online features"]
        diary["Health diary"]
        sqlite[("SQLite database")]
        cache[("Firestore cache")]
        diary --> sqlite
        online --> cache
    end

    subgraph firebase["Firebase"]
        auth["Authentication"]
        rules{{"Security rules"}}
        firestore[("Cloud Firestore")]
        rules --> firestore
    end

    proxy["Food scan service<br/>Cloudflare Worker"]
    foodvisor["Foodvisor"]
    model["Risk model<br/>hosted on Render"]
    off["Open Food Facts"]
    rss["Health Shots RSS"]

    online -- "log in" --> auth
    online -- "orders, bookings, doctors" --> rules
    online -- "photo + ID token" --> proxy
    proxy -- "photo + secret API key" --> foodvisor
    online -- "eight health values" --> model
    online -- "read news" --> rss
    diary -- "name of the food" --> off
```

### Screens

```mermaid
flowchart TD
    splash["Splash"] --> signedIn{"Logged in and<br/>email confirmed?"}
    signedIn -- no --> login["Log in / Sign up"]
    login --> home
    signedIn -- yes --> home["Home"]

    home --> ai["AI risk check"] --> result["Result"]
    home --> access{"Diary belongs to<br/>this account?"}
    access -- yes --> diary["Health diary"]
    access -- no --> locked["Diary locked"]
    home --> nutrition["Nutrition"]
    nutrition --> photo["Photo analysis"]
    nutrition --> barcode["Code scanner"]
    home --> medicare["MediCare"]

    medicare --> labs["Labs"] --> tests["Tests"] --> booking["Booking"] --> appointments["Appointments"]
    medicare --> store["Store"] --> medicine["Medicine"] --> cart["Cart"] --> orders["Orders"]
    medicare --> doctors["Doctors"]
    medicare --> articles["Articles"]

    diary --> views["Overview, timeline, log"]
    diary --> entry["Entry"] --> food["Food search"]
    diary --> statistics["Statistics"]
    diary --> export["Export"]
    diary --> settings["Settings, tags, backup"]
```

### Code layers

```mermaid
flowchart TB
    subgraph ui["User interface"]
        activities["Online screens<br/>diaguard/*.java"]
        fragments["Diary screens<br/>feature/*"]
    end
    subgraph logic["Shared logic"]
        session["Session, DbQuery<br/>account and Firestore access"]
        security["shared/security<br/>validation, links, diary access"]
        jobs["feature/export, feature/alarm<br/>export, backup, reminders"]
        networking["shared/networking<br/>web services"]
    end
    subgraph data["Data"]
        repository["shared/data/repository"]
        dao["shared/data/database/dao<br/>ORMLite"]
        db[("SQLite")]
        cloud[("Firestore")]
    end

    activities --> session --> cloud
    activities --> security
    fragments --> security
    fragments --> jobs --> dao
    fragments --> repository --> dao --> db
    repository --> networking
```

| Folder | Content |
|--------|---------|
| [`app/src/main/java/com/faltenreich/diaguard`](app/src/main/java/com/faltenreich/diaguard) | Online screens, such as `LoginPage`, `PradictorActivity`, `StoreActivity` and `LabTestActivity` |
| [`…/feature`](app/src/main/java/com/faltenreich/diaguard/feature) | Diary features: dashboard, timeline, log, entry, food, statistics, export, alarm, preferences, calculator |
| [`…/shared`](app/src/main/java/com/faltenreich/diaguard/shared) | Database, files, networking, security checks and reusable views |
| [`pdfjet`](pdfjet) | Library that writes the PDF export |
| [`firebase`](firebase) | Firestore and Storage rules with their tests |
| [`server/food-scan`](server/food-scan) | Service that keeps the key of the food recognition out of the app |
| [`ml`](ml) | Notebooks and data behind the risk model |

### Diary database

All values are stored on the phone. Each measurement belongs to one entry.

```mermaid
erDiagram
    ENTRY ||--o{ MEASUREMENT : contains
    ENTRY ||--o{ ENTRY_TAG : "is tagged with"
    TAG ||--o{ ENTRY_TAG : "is used in"
    MEASUREMENT ||--o| MEAL : "can be a"
    MEAL ||--o{ FOOD_EATEN : "consists of"
    FOOD ||--o{ FOOD_EATEN : "is eaten as"

    ENTRY {
        long id
        datetime date
        string note
    }
    MEASUREMENT {
        long id
        long entry
        float value "depends on the kind of measurement"
    }
    MEAL {
        float carbohydrates
    }
    FOOD_EATEN {
        float amountInGrams
        long meal
        long food
    }
    FOOD {
        string name
        string brand
        float carbohydrates
        string languageCode
    }
    TAG {
        string name
    }
```

`MEASUREMENT` stands for nine tables: blood sugar, insulin, meal, activity, HbA1c, weight, pulse, pressure and oxygen saturation.

### Online database

```mermaid
flowchart LR
    root(("Firestore"))
    root --> users["USERS/{uid}<br/>name, email"]
    root --> medicines["MEDICINES/{name}<br/>price, availability"]
    root --> labs["LAB_TEST_DATA/{lab}<br/>name, address, contact"]
    labs --> offers["LAB_INFO/{package}<br/>test, price, preparation"]
    users --> doctor["DOCTOR/{email}"]
    users --> cart["CART/{medicine}"]
    users --> orders["ORDERS/{order}"]
    users --> appointments["Appointments/{appointment}"]

    classDef private fill:#fde2e2,stroke:#b91c1c,color:#111
    classDef catalogue fill:#e0f2ee,stroke:#2c997a,color:#111
    class users,doctor,cart,orders,appointments private
    class medicines,labs,offers catalogue
```

Red: only the owner can read and write. Green: read-only for everyone who is logged in.

### How an order is checked

The cart only holds copies of the medicines. The price always comes from the catalogue, first in the app and then again on the server.

```mermaid
sequenceDiagram
    actor User
    participant App
    participant Rules as Firestore rules
    participant DB as Firestore

    User->>App: Order
    App->>App: Check address, time and payment method
    App->>DB: Read all medicines from the server
    DB-->>App: Current price and availability
    alt Sold out or price changed
        App-->>User: Show what has changed
    else Unchanged
        App->>Rules: Save the order and empty the cart
        Rules->>DB: Compare owner, price and availability
        alt Matches the catalogue
            Rules-->>App: Saved
            App-->>User: Order placed
        else Manipulated
            Rules-->>App: Permission denied
            App-->>User: Order failed
        end
    end
```

### How a photo is analyzed

```mermaid
sequenceDiagram
    participant App
    participant Service as Food scan service
    participant Foodvisor

    App->>Service: Photo + Firebase ID token
    Service->>Service: Verify the token and the account
    Service->>Service: Limit to 5 photos per minute
    Service->>Service: Accept only JPEG up to 5 MB
    Service->>Foodvisor: Photo + API key
    Foodvisor-->>Service: Recognized food
    Service-->>App: Nutrients
```

### Technology

| Purpose | Used |
|---------|------|
| Language and tools | Java 11, Android Gradle Plugin 8.6, Gradle 8.7, SDK 34 |
| Account and online data | Firebase Authentication, Cloud Firestore |
| Diary storage | SQLite with ORMLite |
| Network | OkHttp, Retrofit, Volley |
| Charts | MPAndroidChart |
| Barcode | ZXing |
| Export | PDFjet, opencsv |
| Articles | jsoup |
| Food scan service | Cloudflare Workers |

---

## Security and privacy

| Topic | Measure |
|-------|---------|
| Access to data | [Firestore rules](firebase/firestore.rules) deny everything by default. Each account can only reach its own data, and needs a confirmed email address for doctors, cart, orders and appointments |
| Prices and availability | Compared with the catalogue by the rules, not only by the app |
| API keys | The key of the food recognition is stored on the server and is never part of the app |
| Food scan service | Verifies the signature and claims of the login token, limits requests, accepts only small JPEG images |
| Diary | Bound to one account. Not part of Android backups or device transfers |
| Logout | Removes everything that was loaded for the account |
| Input | Checked for format, length and range. Values are passed to database queries as parameters |
| Links and images from the internet | Only opened if they use HTTPS |
| Exports | Only the export folder can be shared. Spreadsheet formulas in CSV files are escaped |
| Network | HTTPS only. Release builds trust only the certificates of the system |
| Release build | Shrunk and obfuscated. Debug output is removed, and a modified or re-signed app closes itself |
| Dependencies | Checked by Dependabot. The Gradle download is verified by checksum |

### Where your data goes

| Data | Receiver |
|------|----------|
| Diary entries, tags, exports and backups | Stay on your phone unless you share them |
| Name, email address, doctors, cart, orders, appointments | Firebase, in your account |
| The eight values of the risk check | Risk model on Render, without name or account |
| Food photo | Food scan service, then Foodvisor |
| Search terms in the food database | Open Food Facts, without name or account |

Please report security problems privately to the [owner of the repository](https://github.com/Shib-Sankar-Das) and not in a public issue.

---

## Download

Get the latest signed APK from the [Releases](https://github.com/Shib-Sankar-Das/GlucoGuide/releases) page. It runs on Android 7.0 (API 24) or newer. Android may ask you to allow your browser or file manager to install apps.

---

## Build from source

You need JDK 17 or newer and the Android SDK with Platform 34.

```bash
git clone -b release https://github.com/Shib-Sankar-Das/GlucoGuide.git
cd GlucoGuide
```

Create `local.properties`. It is ignored by Git.

```properties
sdk.dir=/absolute/path/to/Android/Sdk
# Optional: address of your food scan service. Without it, the photo analysis is switched off.
FOOD_SCAN_URL=https://glucoguide-food-scan.example.workers.dev
```

Then build a debug version:

```bash
./gradlew assembleStoreDebug
```

| Flavor | Purpose |
|--------|---------|
| `store` | The published app |
| `beta` | Separate app id, with the insulin calculator |
| `demo` | Fills an empty diary with sample entries, for trying the app and for screenshots |

| Build option | Effect |
|--------------|--------|
| `-PfirebaseEmulatorHost=10.0.2.2` | Debug builds use Firebase on your computer instead of the online project |
| `-PminifyDebug` | Shrinks a debug build like a release, to find problems with R8 early |

`app/google-services.json` points to the Firebase project of GlucoGuide. Replace it if you use your own project.

---

## Test

| Command | Checks |
|---------|--------|
| `./gradlew testStoreDebugUnitTest` | Validation, links, CSV, diary access, news feed |
| `./gradlew connectedBetaDebugAndroidTest` | The diary on a device or emulator |
| `cd firebase/tests && npm ci && npm test` | Firestore rules. Needs the Firebase CLI and Java 21 |
| `cd server/food-scan && npm test` | Food scan service |

GitHub Actions runs all of them for each change on `release`.

### Try the online features without touching real data

```bash
cd firebase/tests
npm ci
npm run emulators        # keep it running
npm run seed             # in a second terminal: sample labs and medicines
cd ../..
./gradlew installDemoDebug -PfirebaseEmulatorHost=10.0.2.2
```

Start an Android emulator first. The links to confirm an email address appear in the terminal of the Firebase emulators.

---

## Set up the backend

### Firestore

The rules only protect a project after they have been deployed. Do this before you publish the app:

```bash
firebase login
firebase deploy --only firestore:rules --project <your-project>
```

Labs and medicines are maintained in the Firebase console. The app and its users can't change them. The structure is shown in [`firebase/tests/seed.js`](firebase/tests/seed.js).

For Google Sign-In, add the SHA-1 and SHA-256 fingerprints of your signing certificate to the Firebase project.

### Food scan service

```bash
cd server/food-scan
npx wrangler secret put FOODVISOR_API_KEY
npx wrangler deploy
```

Enter the address of the deployed service as `FOOD_SCAN_URL` in `local.properties`. If you use your own Firebase project, change `FIREBASE_PROJECT_ID` in `wrangler.toml`.

---

## Publish a release

1. Increase `versionCode` and `versionName` in [`app/build.gradle`](app/build.gradle).
2. Create `keystore.properties`, which is ignored by Git:

   ```properties
   storeFile=glucoguide-release.jks
   storePassword=your_store_password
   keyAlias=your_key_alias
   keyPassword=your_key_password
   ```
3. Build with `./gradlew assembleStoreRelease`. The APK is in `app/build/outputs/apk/store/release/`.
4. Install it over the previous version and check the login, the diary and the store.

Always use the same keystore. Android rejects updates with a different signature, and `SecurityGuard` closes the app if the certificate doesn't match. If you publish through Google Play App Signing, enter the certificate of Google Play in [`SecurityGuard.java`](app/src/main/java/com/faltenreich/diaguard/shared/security/SecurityGuard.java).

---

## Known limitations

- The risk check only distinguishes between two results and doesn't explain them.
- The code scanner shows the content of a barcode but doesn't look up the product.
- Payments aren't processed, and orders aren't sent to a pharmacy.
- The number of available medicines isn't reduced automatically after an order.
- The diary isn't synchronized between phones. Use the backup to move it.
- The online screens are only available in English.
- Reminders can arrive a little late, because Android bundles them to save battery.

---

## Credits and license

GlucoGuide is based on the open source diabetes diary [Diaguard](https://github.com/Faltenreich/Diaguard) by Philipp Fahlteich.

It uses Firebase, [Open Food Facts](https://world.openfoodfacts.org), Foodvisor and the news feed of Health Shots.

Licensed under the [GNU General Public License v3.0](LICENSE.txt). Please read the [Code of Conduct](CODE_OF_CONDUCT.md) before you contribute.
