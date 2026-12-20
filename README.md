# GlucoGuide <img src="https://github.com/user-attachments/assets/ec80e176-fad5-4c84-a502-b30810ace9a5" alt="logo" width="40">

### An Android health companion for people with diabetes

[![Release](https://img.shields.io/badge/Release-3.15.1-2C997A)](https://github.com/Shib-Sankar-Das/GlucoGuide/releases)
![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-24-blue)
![Build](https://img.shields.io/badge/Build-Gradle%208.14.9-02303A?logo=gradle&logoColor=white)
[![License](https://img.shields.io/badge/License-GPLv3-orange)](LICENSE.txt)

GlucoGuide combines a private diabetes diary with a risk check, food recognition, lab bookings, a pharmacy, your doctors and health articles.

The diary works without an internet connection and stays on the phone. Everything that belongs to an account, such as orders and appointments, is stored in Firebase. The whole app is available in English, German, Spanish, French and Italian, with a light and a dark design.

<p align="center">
  <img src="docs/screenshots/home.webp" alt="Home screen" width="190">
  <img src="docs/screenshots/home_dark.webp" alt="Home screen in the dark design" width="190">
  <img src="docs/screenshots/diary_timeline.webp" alt="Diary timeline" width="190">
  <img src="docs/screenshots/nutrition_facts.webp" alt="Nutrition facts of a scanned product" width="190">
</p>


https://github.com/user-attachments/assets/e65baf20-73ec-4aa0-820f-4e69378b374c


> **Medical disclaimer:** GlucoGuide is an educational and self-management aid. Its risk check, statistics and insulin calculator are **not** a medical diagnosis or treatment advice. Always ask a healthcare professional before you make a health decision.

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
| [Home](#1-home) | See your latest blood sugar and its trend, start everything else | No |
| [Account](#2-account) | Sign up, confirm your email address, log in, reset your password | Yes |
| [Risk check](#3-diabetes-risk-check) | Estimate the diabetes risk from eight values and compare them with reference ranges | Yes |
| [Health diary](#4-health-diary) | Record nine kinds of measurements, see trends, set reminders, export and back up | No |
| [Nutrition](#5-nutrition) | Recognize a dish, scan a barcode, search a food database, add food to the diary | Partly |
| [Lab tests](#6-lab-tests) | Find a lab, compare tests, book and cancel appointments | Yes |
| [Pharmacy](#7-pharmacy) | Search medicines, fill a cart, place and cancel orders | Yes |
| [Doctors](#8-doctors) | Keep the contact details of your doctors, call or email them | Yes |
| [Articles](#9-health-articles) | Read and search current health news | Yes |

The screenshots were taken in an emulator. Their people, labs, medicines, prices and measurements are sample data.

### 1. Home

The card at the top shows your latest blood sugar, whether it is in your target range, and a chart of the last 14 values. Values outside of the range are red. From here you can add an entry or open the diary with one tap.

Below are the four areas of the app, shortcuts for a barcode, a photo or the food database, and your next appointment. Your initials in the corner open the profile, where you choose the design and log out.

| Home | Dark design | Profile | Health services |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/home.webp" alt="Home with blood sugar and trend" width="190"> | <img src="docs/screenshots/home_dark.webp" alt="Home in the dark design" width="190"> | <img src="docs/screenshots/profile.webp" alt="Profile with design and logout" width="190"> | <img src="docs/screenshots/health_services.webp" alt="Labs, pharmacy, doctors, articles, orders and appointments" width="190"> |

### 2. Account

Sign up with an email address or with Google. An account with an email address can only be used after the address has been confirmed. While you type a new password, the app shows how strong it is.

| Log in | Sign up | Confirm the address |
|:---:|:---:|:---:|
| <img src="docs/screenshots/login.webp" alt="Login" width="190"> | <img src="docs/screenshots/signup.webp" alt="Sign up with password strength" width="190"> | <img src="docs/screenshots/verify_email.webp" alt="Dialog to confirm the email address" width="190"> |

### 3. Diabetes risk check

Enter your age, number of pregnancies, body mass index, glucose, blood pressure, insulin, skin fold thickness and the diabetes pedigree function. Every field explains where its value comes from, and a calculator derives the body mass index from height and weight.

A hosted machine learning model, trained on the Pima Indians Diabetes dataset, returns whether it sees signs of diabetes. Independent of it, the result compares glucose, blood pressure and body mass index with common reference ranges. Tap a value to learn more about it, or continue to the labs and your doctors.

The model runs on a server that sleeps when nobody uses it, so the first answer can take up to two minutes. The training notebooks are in [`ml/`](ml/).

| Enter values | Body mass index | Result | Your values |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/predictor.webp" alt="Risk check form" width="190"> | <img src="docs/screenshots/predictor_bmi.webp" alt="Calculator for the body mass index" width="190"> | <img src="docs/screenshots/prediction.webp" alt="Risk check result" width="190"> | <img src="docs/screenshots/prediction_values.webp" alt="Values compared with reference ranges" width="190"> |

### 4. Health diary

The diary is completely usable offline.

**Overview, timeline and log.** The overview shows the latest blood sugar, today's counts, averages, an estimated HbA1c and the trend of the week. The timeline draws one day as a chart: swipe to another day, or tap a point to open its entry. The log lists all entries. Swipe an entry away to delete it, and undo this if it was a mistake.

| Overview | Timeline | Log | Menu |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/dashboard.webp" alt="Overview" width="190"> | <img src="docs/screenshots/diary_timeline.webp" alt="Timeline" width="190"> | <img src="docs/screenshots/diary_log.webp" alt="Log" width="190"> | <img src="docs/screenshots/drawer.webp" alt="Menu" width="190"> |

**Entries.** One entry can hold blood sugar, insulin, a meal, activity, HbA1c, weight, pulse, blood pressure and oxygen saturation, plus a note and tags. A tap on a chip adds a measurement. Carbohydrates are calculated from the food you ate. An unfinished entry survives when the phone is rotated or Android closes the app in the background.

| New entry | Measurements | Edit an entry | Search |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/entry_filled.webp" alt="New entry" width="190"> | <img src="docs/screenshots/entry_categories.webp" alt="Chips for the available measurements" width="190"> | <img src="docs/screenshots/entry_edit.webp" alt="Edit an entry" width="190"> | <img src="docs/screenshots/diary_search.webp" alt="Search entries" width="190"> |

**Statistics.** Averages, trend and distribution of a week, a month, a quarter or a year, for each kind of measurement.

**Reminders.** A reminder notifies you when it is time for the next measurement. It survives a restart of the phone and an update of the app. Allow the app to set alarms if it should arrive at the exact minute.

**Tags and settings.** Tap a tag to find its entries. In the settings you can change units, target range, meal and correction factors, basal rate, design, start screen, and which measurements appear in which order.

| Statistics | Reminder | Tags | Settings |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/diary_statistics.webp" alt="Statistics" width="190"> | <img src="docs/screenshots/reminder.webp" alt="Reminder dialog" width="190"> | <img src="docs/screenshots/tags.webp" alt="Tags" width="190"> | <img src="docs/screenshots/diary_settings.webp" alt="Settings" width="190"> |

**Export and backup.** Export any period as PDF or CSV, then open or share the file, for example with your doctor. A backup contains the whole diary, including tags and food. It can be imported on another phone, and importing it twice doesn't double anything.

| Export | History | PDF | Share |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/diary_export.webp" alt="Export options" width="190"> | <img src="docs/screenshots/export_history.webp" alt="Export history" width="190"> | <img src="docs/screenshots/export_pdf.webp" alt="Exported PDF" width="190"> | <img src="docs/screenshots/export_share.webp" alt="Share an export" width="190"> |

**One diary per account.** The diary belongs to the first account that opens it. Anyone else who logs in on the same phone can't read it. They can only erase it and start their own.

**Insulin calculator.** The `beta` build also suggests a bolus from your blood sugar, carbohydrates and personal factors. It shows how the result is made up, warns you if your blood sugar is low, and never suggests a negative amount.

| Diary of another account | Calculator (`beta` only) | Suggested bolus |
|:---:|:---:|:---:|
| <img src="docs/screenshots/diary_locked.webp" alt="Locked diary" width="190"> | <img src="docs/screenshots/calculator.webp" alt="Insulin calculator" width="190"> | <img src="docs/screenshots/calculator_result.webp" alt="Result of the insulin calculator" width="190"> |

### 5. Nutrition

**Photo of a dish.** Take a photo or choose one. A neural network on the phone suggests up to five names, and the photo isn't sent anywhere. You confirm the right name, then choose the matching food from the database. The app never guesses nutrients from a photo.

**Barcode.** Scan a package, or enter the number below the barcode. The app shows the nutrition facts from Open Food Facts, converts them to your portion, and adds them to your diary. Products that are unknown can be added by hand. Other codes are shown as text, and links in them are only opened after a warning.

| Nutrition | Recognize a dish | Scan a code | Nutrition facts |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/nutrition.webp" alt="Nutrition menu" width="190"> | <img src="docs/screenshots/food_scan.webp" alt="Suggested names for a photo" width="190"> | <img src="docs/screenshots/code_scanner.webp" alt="Code scanner in the virtual room of the emulator" width="190"> | <img src="docs/screenshots/nutrition_facts.webp" alt="Nutrition facts for a portion" width="190"> |

**Food database.** Search common food offline and products in Open Food Facts, or add your own. The common food is listed in English, German, French or Italian, depending on the language of the app, and in English for all other languages.

| Food search | Your own food | Details of a food |
|:---:|:---:|:---:|
| <img src="docs/screenshots/food_search.webp" alt="Food search" width="190"> | <img src="docs/screenshots/food_new.webp" alt="Add food" width="190"> | <img src="docs/screenshots/food_nutriments.webp" alt="Nutrients of a food" width="190"> |

### 6. Lab tests

Search a lab by name or place, call it or get directions. Compare its tests and prices, and read how to prepare. Then choose a date and time. Times in the past can't be selected, and you are told if the price has changed before you book. An appointment can be added to your calendar or cancelled.

| Labs | Tests and prices | Book | Appointments | Details |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/labs.webp" alt="Labs" width="160"> | <img src="docs/screenshots/lab_packages.webp" alt="Tests of a lab" width="160"> | <img src="docs/screenshots/lab_booking.webp" alt="Book a test" width="160"> | <img src="docs/screenshots/appointments.webp" alt="Appointments" width="160"> | <img src="docs/screenshots/appointment_details.webp" alt="Appointment details" width="160"> |

### 7. Pharmacy

Search by medicine or ingredient, show only what is in stock, or sort by price. Labels show what is sold out, nearly sold out or expired. In the cart you change quantities, choose a delivery time, and pay with UPI or cash when the order arrives.

Placing an order takes its packages from the stock, and cancelling it returns them. Single medicines can be cancelled until the order has been delivered.

The app only records the chosen payment method. It doesn't process payments.

| Pharmacy | Medicine | Cart | Orders | Order details |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/store.webp" alt="Pharmacy" width="160"> | <img src="docs/screenshots/medicine_details.webp" alt="Medicine details" width="160"> | <img src="docs/screenshots/cart.webp" alt="Cart" width="160"> | <img src="docs/screenshots/orders.webp" alt="Orders" width="160"> | <img src="docs/screenshots/order_details.webp" alt="Order details" width="160"> |

### 8. Doctors

Save the name, speciality, address, hospital, email address and phone number of your doctors, and mark those who treat you at the moment. Then call them, write an email, get directions, or create a report from your diary to share with them.

| Doctors | Add a doctor | Details |
|:---:|:---:|:---:|
| <img src="docs/screenshots/doctors.webp" alt="Doctors" width="190"> | <img src="docs/screenshots/doctor_form.webp" alt="Add a doctor" width="190"> | <img src="docs/screenshots/doctor_details.webp" alt="Doctor details" width="190"> |

### 9. Health articles

Read current articles from the Health Shots news feed, search them, and open the full text in your browser. The articles are in English.

| Articles | Search | Article |
|:---:|:---:|:---:|
| <img src="docs/screenshots/articles.webp" alt="Articles" width="190"> | <img src="docs/screenshots/articles_search.webp" alt="Search articles" width="190"> | <img src="docs/screenshots/article_detail.webp" alt="Article" width="190"> |

---

## Architecture

GlucoGuide is a native Android app written in Java. It has two parts with separate storage:

- the **online part** (account, risk check, nutrition, pharmacy, labs, doctors, articles), which uses Firebase and a few web services
- the **diary**, which is based on the open source app Diaguard and stores its data in SQLite on the phone

### System overview

```mermaid
flowchart LR
    subgraph phone["Android app"]
        online["Online part"]
        diary["Health diary"]
        model["Food recognition<br/>neural network"]
        sqlite[("SQLite database")]
        cache[("Firestore cache")]
        online -- "photo" --> model
        online -- "latest blood sugar, food" --> diary
        diary --> sqlite
        online --> cache
    end

    subgraph firebase["Firebase"]
        auth["Authentication"]
        rules{{"Security rules"}}
        firestore[("Cloud Firestore")]
        rules --> firestore
    end

    risk["Risk model<br/>hosted on Render"]
    off["Open Food Facts"]
    rss["Health Shots RSS"]
    proxy["Food scan service<br/>optional"]
    foodvisor["Foodvisor"]

    online -- "log in" --> auth
    online -- "orders, bookings, doctors" --> rules
    online -- "eight values" --> risk
    online -- "barcode" --> off
    diary -- "name of the food" --> off
    online -- "read news" --> rss
    online -. "photo + ID token" .-> proxy
    proxy -. "photo + secret API key" .-> foodvisor
```

The food scan service is only used if its address is configured in the build. The app works without it.

### Screens

```mermaid
flowchart TD
    splash["Splash"] --> signedIn{"Logged in and<br/>email confirmed?"}
    signedIn -- no --> login["Log in / Sign up"]
    login --> home
    signedIn -- yes --> home["Home"]

    home --> profile["Profile"]
    home --> risk["Risk check"] --> result["Result"]
    home --> access{"Diary belongs to<br/>this account?"}
    access -- yes --> diary["Health diary"]
    access -- no --> locked["Diary locked"]
    home --> nutrition["Nutrition"]
    nutrition --> photo["Photo of a dish"]
    nutrition --> barcode["Code scanner"] --> facts["Nutrition facts"]
    home --> services["Health services"]

    services --> labs["Labs"] --> tests["Tests"] --> booking["Booking"] --> appointments["Appointments"]
    services --> store["Pharmacy"] --> medicine["Medicine"] --> cart["Cart"] --> orders["Orders"]
    services --> doctors["Doctors"]
    services --> articles["Articles"]

    diary --> views["Overview, timeline, log"]
    diary --> entry["Entry"] --> food["Food search"]
    diary --> statistics["Statistics"]
    diary --> export["Export"]
    diary --> settings["Settings, tags, backup"]

    result -.-> labs
    result -.-> doctors
    photo -.-> food
    facts -. "add to diary" .-> entry
    doctors -. "report" .-> export
```

Dotted arrows are shortcuts between the areas.

### Code layers

```mermaid
flowchart TB
    subgraph ui["User interface"]
        activities["Online screens<br/>CareActivity and its subclasses"]
        fragments["Diary screens<br/>feature/*"]
    end
    subgraph logic["Logic"]
        online["Cart, Orders, Stock, Schedule<br/>RiskInsights, FoodRecognizer"]
        session["Session, DbQuery<br/>account and Firestore access"]
        security["shared/security<br/>validation, links, diary access"]
        jobs["feature/export, feature/alarm<br/>export, backup, reminders"]
        bolus["feature/calculator<br/>bolus"]
    end
    subgraph data["Data"]
        repository["shared/data/repository"]
        dao["shared/data/database/dao<br/>ORMLite"]
        networking["shared/networking<br/>Open Food Facts"]
        db[("SQLite")]
        cloud[("Firestore")]
    end

    activities --> online --> session --> cloud
    activities --> security
    fragments --> security
    fragments --> bolus
    fragments --> jobs --> dao
    fragments --> repository --> dao --> db
    repository --> networking
    activities --> repository
```

| Folder | Content |
|--------|---------|
| [`app/src/main/java/com/faltenreich/diaguard`](app/src/main/java/com/faltenreich/diaguard) | Online screens, such as `HomeScreenActivity`, `StoreActivity` and `LabTestActivity`, and their helpers. `CareActivity` is the base of all of them and takes care of the account, system bars, messages and progress |
| [`…/feature`](app/src/main/java/com/faltenreich/diaguard/feature) | Diary features: dashboard, timeline, log, entry, food, statistics, export, alarm, preferences, calculator |
| [`…/shared`](app/src/main/java/com/faltenreich/diaguard/shared) | Database, files, networking, security checks and reusable views |
| [`app/src/main/assets`](app/src/main/assets) | Model and labels of the food recognition |
| [`pdfjet`](pdfjet) | Library that writes the PDF export |
| [`firebase`](firebase) | Firestore and Storage rules with their tests |
| [`server/food-scan`](server/food-scan) | Optional service that keeps the key of an online food recognition out of the app |
| [`ml`](ml) | Notebooks and data behind the risk model |

### How an entry is stored

Screens of the diary don't know each other. They are told about changes by events and reload what they show.

```mermaid
sequenceDiagram
    actor User
    participant Form as Entry form
    participant DB as SQLite
    participant Bus as Event bus
    participant Views as Diary screens
    participant Alarm as Android alarm

    User->>Form: Enter values and save
    Form->>Form: Check the range of every value
    Form->>DB: Save entry, measurements, food and tags
    Form->>Bus: Entry added or updated
    Bus->>Views: Reload
    opt Reminder
        Form->>Alarm: Set the time
        Alarm-->>User: Notification, also after a restart
    end
    opt Entry deleted
        Views->>DB: Delete
        Views-->>User: Offer to undo
    end
```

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
        string serverId "barcode, if it is a product"
        float carbohydrates
        float energy "and seven more nutrients"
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
    root --> medicines["MEDICINES/{name}<br/>price, stock, expiry date"]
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

Red: only the owner can read and write. Green: read-only for everyone who is logged in, except for the stock of a medicine, which changes together with an order.

### How an order is checked

An order and the stock change together in one transaction, so two people can't buy the same last package. The price always comes from the catalogue, first in the app and then again on the server.

```mermaid
sequenceDiagram
    actor User
    participant App
    participant Rules as Firestore rules
    participant DB as Firestore

    User->>App: Place order
    App->>App: Check address, time and payment method
    App->>DB: Start a transaction, read all medicines
    DB-->>App: Current price and stock
    alt Not enough left or price changed
        App-->>User: Show what has changed
    else Unchanged
        App->>Rules: Save order, reduce stock, empty cart
        Rules->>Rules: Compare owner, prices, quantities and stock
        alt Everything matches
            Rules->>DB: Save all changes at once
            App-->>User: Order placed
        else Manipulated
            Rules-->>App: Permission denied
            App-->>User: Order failed, nothing has changed
        end
    end
```

### How food gets into the diary

```mermaid
flowchart TD
    start(["Food"]) --> how{"How?"}
    how -- photo --> recognize["Neural network on the phone<br/>suggests names"]
    recognize --> confirm["You choose or enter the name"]
    how -- barcode --> code{"Number of<br/>a product?"}
    code -- no --> text["Show text, open links<br/>only after a warning"]
    code -- yes --> saved{"Already<br/>saved?"}
    saved -- yes --> facts
    saved -- no --> lookup["Open Food Facts"]
    lookup -- found --> facts["Nutrition facts<br/>for your portion"]
    lookup -- unknown --> own["Enter the values<br/>from the package"]
    how -- name --> search
    confirm --> search["Search on the phone<br/>and in Open Food Facts"]
    search --> facts
    own --> facts
    facts --> meal["Meal in a new entry<br/>with calculated carbohydrates"]
```

### From a change to a release

```mermaid
flowchart LR
    push["Push to release"] --> unit["Unit tests and build"]
    push --> security["Tests of the Firestore rules<br/>and the food scan service"]
    push --> device["Device tests<br/>on Android 7 and 14"]
    unit --> sign["Sign the store build<br/>with the release key"]
    security --> sign
    device --> sign
    sign --> release["GitHub release<br/>with the APK"]
```

### Technology

| Purpose | Used |
|---------|------|
| Language and tools | Java 11, Android Gradle Plugin 8.6, Gradle 8.14, SDK 34 |
| Design | Material Components, light and dark |
| Account and online data | Firebase Authentication, Cloud Firestore |
| Diary storage | SQLite with ORMLite |
| Network | OkHttp, Retrofit, Volley |
| Food recognition | LiteRT (TensorFlow Lite) with the model `food_V1` by Google |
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
| File storage | [Storage rules](firebase/storage.rules) only let signed-in accounts read the images of the catalogue. Nobody can upload, change or list files |
| Prices and stock | Compared with the catalogue by the rules, not only by the app |
| Passwords | At least 8 characters with a letter and a digit. Firebase enforces the length and the digit too, also for clients other than the app |
| Firebase project | The database is protected against deletion. Sign-in links only lead to the Firebase domains of the project |
| API keys | The key of the online food recognition is stored on the server and is never part of the app |
| Food scan service | Verifies the signature and claims of the login token, limits requests, accepts only small JPEG images |
| Diary | Bound to one account. Not part of Android backups or device transfers |
| Logout | Removes everything that was loaded for the account |
| Input | Checked for format, length and range. Values are passed to database queries as parameters |
| Links and images from the internet | Only opened if they use HTTPS. Links in scanned codes are shown before they are opened |
| Exports | Only the export folder can be shared. Spreadsheet formulas in CSV files are escaped |
| Network | HTTPS only. Release builds trust only the certificates of the system. For Android 7.0, the public root of Let's Encrypt is added, which newer versions include |
| Release build | Shrunk and obfuscated. Debug output is removed, and a modified or re-signed app closes itself |
| Dependencies | Checked by Dependabot. The Gradle download is verified by checksum |

### Where your data goes

| Data | Receiver |
|------|----------|
| Diary entries, tags, exports and backups | Stay on your phone unless you share them |
| Photo of a dish | Stays on your phone. Only if your build uses the food scan service, it is sent to it and to Foodvisor |
| Name, email address, doctors, cart, orders, appointments | Firebase, in your account |
| The eight values of the risk check | Risk model on Render, without name or account |
| Barcodes and search terms for food | Open Food Facts, without name or account |

Please report security problems privately to the [owner of the repository](https://github.com/Shib-Sankar-Das) and not in a public issue.

---

## Download

Get the latest signed APK from the [Releases](https://github.com/Shib-Sankar-Das/GlucoGuide/releases) page. It runs on Android 7.0 (API 24) or newer. Android may ask you to allow your browser or file manager to install apps.

> Since version 3.15.0, GlucoGuide is signed with a new key. If version 3.13.0 is installed, uninstall it first. This deletes the diary of the app on that phone. Orders, appointments and doctors are stored in your account and are kept.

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
# Optional: address of your food scan service. Without it, photos are analysed on the phone.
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
| `./gradlew testStoreDebugUnitTest` | Bolus, reference ranges, dates, prices, stock, food recognition, answers of Open Food Facts, backup format, validation, links |
| `./gradlew connectedBetaDebugAndroidTest` | The diary on a device or emulator, including backup and restore |
| `cd firebase/tests && npm ci && npm test` | Firestore and Storage rules. Needs the Firebase CLI and Java: version 15 of the CLI runs with Java 21, version 16 and newer need Java 25 |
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

### Firebase

The rules only protect a project after they have been deployed. Do this before you publish the app. [`.firebaserc`](.firebaserc) selects the GlucoGuide project; add `--project <your-project>` for another one.

```bash
firebase login
firebase deploy --only firestore:rules,storage
```

Versions before 3.15.0 don't change the stock, so they can't place orders anymore once these rules are active.

The GlucoGuide project also uses these settings, which are recommended for your own project too:

| Setting | Where |
|---------|-------|
| Delete protection of the database | `firebase firestore:databases:update "(default)" --delete-protection ENABLED` |
| Password policy: at least 8 characters with a number, enforced | Firebase console: Authentication, Settings, Password policy |
| Email enumeration protection | Firebase console: Authentication, Settings, User actions |
| No `localhost` among the authorized domains | Firebase console: Authentication, Settings, Authorized domains |
| SHA-1 and SHA-256 fingerprints of the signing certificate, for Google Sign-In | Firebase console: Project settings, your Android app. Then replace `app/google-services.json` with the updated file |

Labs and medicines are maintained in the Firebase console. The structure is shown in [`firebase/tests/seed.js`](firebase/tests/seed.js). Set `delivered` of an order to `true` there once it has arrived.

### Food scan service (optional)

The app recognizes dishes without this service. It can be used to send photos to Foodvisor instead.

```bash
cd server/food-scan
npx wrangler secret put FOODVISOR_API_KEY
npx wrangler deploy
```

Enter the address of the deployed service as `FOOD_SCAN_URL` in `local.properties`. If you use your own Firebase project, change `FIREBASE_PROJECT_ID` in `wrangler.toml`.

---

## Publish a release

1. Increase `versionCode` and `versionName` in [`app/build.gradle`](app/build.gradle), and describe the news in `changelog.xml` of every language. The diary shows them once after an update.
2. Create `keystore.properties`, which is ignored by Git:

   ```properties
   storeFile=glucoguide-release.jks
   storePassword=your_store_password
   keyAlias=your_key_alias
   keyPassword=your_key_password
   ```
3. Build with `./gradlew assembleStoreRelease`. The APK is in `app/build/outputs/apk/store/release/`.
4. Install it over the previous version and check the login, the diary and the pharmacy.

Always use the same keystore. Android rejects updates with a different signature, and `SecurityGuard` closes the app if the certificate doesn't match. If you publish through Google Play App Signing, enter the certificate of Google Play in [`SecurityGuard.java`](app/src/main/java/com/faltenreich/diaguard/shared/security/SecurityGuard.java).

---

## Known limitations

- The risk model was trained with data from women of 21 years and older of the Pima people in the USA. It can be wrong for everybody else, and it doesn't explain its result.
- The food recognition is often wrong. In our test with five photos, it recognized samosas, tacos and a hamburger, but not a pizza and muffins. That is why you always confirm the name. It can't tell how much is on the plate.
- The values in Open Food Facts are entered by volunteers. Compare them with the package. The service is sometimes overloaded, then only saved food is found.
- The insulin calculator doesn't know how much insulin is still active from an earlier dose.
- Payments aren't processed, and orders aren't sent to a pharmacy.
- The diary isn't synchronized between phones. Use the backup to move it.

---

## Credits and license

GlucoGuide is based on the open source diabetes diary [Diaguard](https://github.com/Faltenreich/Diaguard) by Philipp Fahlteich.

It uses Firebase, [Open Food Facts](https://world.openfoodfacts.org) (Open Database License), the news feed of Health Shots and the model [`food_V1`](https://www.kaggle.com/models/google/aiy/tfLite/vision-classifier-food-v1) by Google (Apache License 2.0). The icons are [Material Symbols](https://fonts.google.com/icons) by Google (Apache License 2.0). In the screenshots, the photo of the hamburger is by the National Cancer Institute (public domain), and the product photo is from Open Food Facts (CC BY-SA 3.0).

The reference ranges of the risk check follow the World Health Organization (glucose, body mass index), the European Society of Hypertension (blood pressure) and the American Diabetes Association (low blood sugar).

Licensed under the [GNU General Public License v3.0](LICENSE.txt). Please read the [Code of Conduct](CODE_OF_CONDUCT.md) before you contribute.
