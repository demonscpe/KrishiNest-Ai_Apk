# KrishiNest AI Android APK — Complete Project Documentation

**Project Title:** KrishiNest AI Android Application (`KrishiNest-Ai_Apk`) — *Native Kotlin & Jetpack Compose Mobile Client with Bundled FastAPI Backend*  
**Package / Application ID:** `com.krishinest.ai` (Kotlin source namespace `com.krishinest_ai`)  
**Document Scope:** Complete Mobile Architecture, Authentication & Session Lifecycle, Role-Based Navigation, Nursery Operations, Batches & Traceability, Marketplace & Orders, Digital Twin & 3D Explorer, AI RAG & Horticulture Tools, Supabase Storage, Offline Sync, Design System, and Build/Deployment Guide  
**Source of Truth:** Directly derived from [`KrishiNest-Ai_Apk/app/`](./app) and the bundled [`KrishiNest-Ai_Apk/backend-server/`](./backend-server) FastAPI runtime.

---

## Table of Contents

1. [Executive Summary](#1-executive-summary)
2. [Technology Stack & Gradle Configuration](#2-technology-stack--gradle-configuration)
3. [Project Directory & Module Map](#3-project-directory--module-map)
4. [Design Tokens, Typography & Dark Mode](#4-design-tokens-typography--dark-mode)
5. [Authentication, Onboarding & Session Flow](#5-authentication-onboarding--session-flow)
6. [Network Routing, Security & Backend Connectivity](#6-network-routing-security--backend-connectivity)
7. [Nursery Role Architecture & Navigation](#7-nursery-role-architecture--navigation)
8. [Nursery Home Dashboard & Notifications](#8-nursery-home-dashboard--notifications)
9. [Batches, Growing Spaces, Trays & CSV Workflows](#9-batches-growing-spaces-trays--csv-workflows)
10. [Market Hub, Orders, Plant Requests & QR Center](#10-market-hub-orders-plant-requests--qr-center)
11. [Nursery Tools Hub, Horticulture Soil Lab & Schemes](#11-nursery-tools-hub-horticulture-soil-lab--schemes)
12. [Digital Twin Satellite Map & 3D Space Explorer](#12-digital-twin-satellite-map--3d-space-explorer)
13. [RAG AI Assistant (Floating Chat & Action Mode)](#13-rag-ai-assistant-floating-chat--action-mode)
14. [Nursery Profile, Supabase Uploads & Verification](#14-nursery-profile-supabase-uploads--verification)
15. [Offline Caching & Optimistic Sync Queue](#15-offline-caching--optimistic-sync-queue)
16. [Setup, Running & Build Verification](#16-setup-running--build-verification)

---

## 1. Executive Summary

`KrishiNest-Ai_Apk` is the native Android companion app for **KrishiNest AI**, built with **Kotlin** and **Jetpack Compose (Material 3)**, paired with an isolated copy of the FastAPI server in [`backend-server/`](./backend-server) so APK development and backend experiments remain independent from the web repository.

### Key Architectural Principles
- **Zero Client Secrets:** Firebase Authentication issues short-lived ID tokens on the device (`com.google.firebase:firebase-auth`); all Firestore reads/writes, Supabase Storage signed sessions, OpenRouter LLM/vision/TTS calls, and Horticulture ML calculations execute through FastAPI (`backend-server/`), where `OPENROUTER_API_KEY`, Firebase Admin credentials, and Supabase service keys live inside `backend-server/.env`.
- **Resilient LAN / USB / Emulator Connectivity:** [`BackendConfig.kt`](./app/src/main/java/com/krishinest_ai/backend/BackendConfig.kt) automatically probes `10.0.2.2:8001` (Android Emulator), `127.0.0.1:8001` (`adb reverse`), the configured LAN IP (`API_BASE_URL_DEVICE` from [`android.env`](./android.env)), and user-editable custom server URLs saved in Profile settings.
- **Offline-First Caching & Sync:** [`NurseryCacheStore.kt`](./app/src/main/java/com/krishinest_ai/data/NurseryCacheStore.kt) persists dashboards, batches, spaces, orders, seeds, listings, and pending write mutations locally, automatically flushing queued space/batch edits when connectivity returns and surfacing server `409` optimistic concurrency conflicts.
- **Role-Based Access Control (RBAC):** Routes users automatically from `/auth/me` to `NurseryShell` (`nursery`), `FarmerHome` (`farmer`), or `UnsupportedRoleScreen` for non-mobile roles.

---

## 2. Technology Stack & Gradle Configuration

| Component | Configuration / Version ([`libs.versions.toml`](./gradle/libs.versions.toml), [`build.gradle.kts`](./app/build.gradle.kts)) |
| :--- | :--- |
| **Android Gradle Plugin (AGP)** | `9.5.3` (`gradle-9.6.0-bin.zip` in [`gradle-wrapper.properties`](./gradle/wrapper/gradle-wrapper.properties)) |
| **Kotlin & Compose Plugin** | Kotlin `2.4.10`, Jetpack Compose BOM `2026.02.01`, Material 3 |
| **SDK Targets** | `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`, Java `11` |
| **Firebase** | `com.google.gms.google-services` + Firebase BoM `35.3.0` (`firebase-auth`), configured via [`google-services.json`](./app/google-services.json) |
| **Navigation & Lifecycle** | `androidx.navigation:navigation-compose:2.8.3`, `androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1`, `androidx.activity:activity-compose:1.13.0` |
| **System Capabilities** | `androidx.core:core-splashscreen:1.0.1`, `androidx.biometric:biometric:1.1.0`, Android `PrintManager`, `FileProvider`, `TextToSpeech`, `MediaPlayer`, `RecognizerIntent` |
| **Bundled Backend (`backend-server/`)** | Python 3.12+ FastAPI modular monolith (`uvicorn app.main:app --host 0.0.0.0 --port 8001`) |
| **External Cloud APIs** | Open-Meteo (live farm/nursery weather), Photon Komoot (global place search), Esri `World_Imagery` + OSM slippy map tiles |

---

## 3. Project Directory & Module Map

```text
KrishiNest-Ai_Apk/
├── android.env                          # Emulator & LAN device API_BASE_URL settings
├── PROJECT_DOCUMENT.md                  # This Android project documentation
├── gradle/libs.versions.toml            # Version catalog
├── backend-server/                      # Isolated FastAPI + OpenRouter + Firebase + Supabase server
└── app/
    ├── google-services.json             # Firebase Android app config (com.krishinest.ai)
    ├── build.gradle.kts                 # BuildConfig fields & Compose/Firebase dependencies
    └── src/main/
        ├── AndroidManifest.xml          # MainActivity, FileProvider, networkSecurityConfig
        ├── res/
        │   ├── font/                    # Georama font family (Regular, Medium, SemiBold, Bold, ExtraBold)
        │   ├── drawable/                # App icon, splash SVG/vector, img_polyhouse_3d, brand assets
        │   └── values*/strings*.xml     # English, Telugu (te), Hindi (hi) localized strings
        └── java/com/krishinest_ai/
            ├── MainActivity.kt          # Splash API + NavHost + Theme/Locale wiring
            ├── backend/
            │   ├── BackendConfig.kt     # Emulator / LAN / Custom URL routing
            │   ├── BackendHttpClient.kt # HTTP/JSON/ByteArray client + FastAPI error envelope parser
            │   └── NurseryBackendService.kt # Complete Nursery, Market, Soil, Layout, RAG & Storage client
            ├── data/                    # Models, NetworkMonitor, SessionStore, FirebaseAuthClient, NurseryCacheStore, NurseryApi
            └── ui/
                ├── theme/               # Color.kt, Theme.kt, Type.kt (Georama)
                ├── components/          # BrandLogo, GrowLoader, Illustrations, Inputs
                ├── splash/              # Animated 1.5s emerald splash + token resolution
                ├── onboarding/          # First-launch 3-slide onboarding + EN/TE/HI picker
                ├── welcome/             # Welcome entry (Login / Create account)
                ├── auth/                # Login, RoleSelect, FarmerRegister, 3-step NurseryRegister
                ├── session/             # SessionViewModel, BiometricHelper, LocaleHelper
                ├── home/                # RoleHomeScreen (Farmer & Unsupported Role views)
                └── nursery/             # Full Nursery RBAC Experience
                    ├── NurseryShell.kt, NurseryBottomBar.kt, NurseryTabs.kt, NurseryViewModel.kt
                    ├── home/            # NurseryHomeScreen, NurseryHomeComponents, NurseryHomeInsights
                    ├── batches/         # Spaces, Batches, Trays, Space/Batch Editors, CSV Import, 3D Polyhouse
                    ├── market/          # Market Hub (Insights, Orders, Requests, Listings, Reviews)
                    ├── orders/          # OrdersMainScreen, OrderDetailAndChatScreen, PlantRequestDetailScreen
                    ├── qr/              # QrCenterScreen + PrintAndShareHelper (PDF labels & receipts)
                    ├── schemes/         # HorticultureSchemes + Eligibility & Application evaluator
                    ├── profile/         # NurseryProfileScreen, EditNurseryDetailsSheet, NurseryProfileModels
                    ├── NurseryManageTab.kt      # 6-group Nursery Tools hub
                    ├── NurseryMapDigitalTwin.kt # Slippy Satellite/Street map + Photon search + Twin + Space Cards + 3D
                    ├── NurserySoilTools.kt      # Soil/Media lab tests, AI Report scan, ICAR Crops, Tray Fertigation PDF
                    ├── NurseryExtraTools.kt     # Stock update, Plant scan, Demand forecast, Irrigation schedule, Manual orders, Reports CSV
                    ├── NurseryToolSheets.kt     # AssistantToolSheet (full tools), Passport/Prediction tools, Issues, Weather
                    ├── NurseryNotificationsSheet.kt # Alerts bell sheet (read/delete/clear-all)
                    └── RagAssistantChat.kt      # Confetti-halo floating icon FAB + clean RAG chat-only screen
```

---

## 4. Design Tokens, Typography & Dark Mode

All theme definitions reside in [`ui/theme/Color.kt`](./app/src/main/java/com/krishinest_ai/ui/theme/Color.kt), [`ui/theme/Type.kt`](./app/src/main/java/com/krishinest_ai/ui/theme/Type.kt), and [`ui/theme/Theme.kt`](./app/src/main/java/com/krishinest_ai/ui/theme/Theme.kt):

| Token | Light Mode Value | Dark Mode Value | Usage |
| :--- | :--- | :--- | :--- |
| **Primary Emerald** | `#0A5030` (`EmeraldPrimary`) | `#66D18F` (`DarkPrimary`) | Top bars, primary buttons, active states, splash gradient (`#0A5030` → `#063A22`) |
| **Accent / Mint** | `#4CAF50` / `#E8F5EE` | `#10482C` / `#CDEFD9` | Success ticks, verified badges, container fills |
| **Background / Surface** | `#FAFCF9` / `#FFFFFF` | `#0D1510` / `#141F19` | Canvas & rounded `16dp` cards |
| **Warning / Amber** | `#F2B84B` (`Sun`) | `#F2B84B` | Pending verification, 70–90% occupancy bars |
| **Error** | `#D32F2F` (`ErrorLight`) | `#EF5350` (`ErrorDark`) | Validation messages, >90% occupancy, Logout outline button |
| **Typography** | **Georama** (`Normal`, `Medium`, `SemiBold`, `Bold`, `ExtraBold`) applied globally across every `AppTypography` Material 3 scale slot | Same | All headings, cards, KPI numbers, badges, and buttons |
| **Theme Switcher** | Instant runtime Light/Dark toggle accessible in top-right / Settings | Same | Persisted in `SessionStore` |

---

## 5. Authentication, Onboarding & Session Flow

### 5.1 Screen Navigation Graph ([`MainActivity.kt`](./app/src/main/java/com/krishinest_ai/MainActivity.kt))

```text
Android 12 SplashScreen API → Compose SplashScreen (1.5s sprout animation + /auth/me check)
   ├─ First Launch (not seen onboarding) → OnboardingScreen (3 slides + EN/TE/HI picker) → WelcomeScreen
   ├─ No Valid Session                   → WelcomeScreen
   │                                          ├─ LoginScreen (POST /auth/login → GET /auth/me + Biometric option)
   │                                          └─ RoleSelectScreen (Farmer / Nursery Owner)
   │                                                ├─ FarmerRegisterScreen (1 step)
   │                                                └─ NurseryRegisterScreen (3 steps: Account → Business → Location)
   └─ Authenticated Session              → Role Route
                                              ├─ role == "nursery" → NurseryShell
                                              ├─ role == "farmer"  → FarmerHome
                                              └─ other role        → UnsupportedRoleScreen
```

### 5.2 Key Auth & Localization Features
- **Firebase Sign-In + FastAPI Verification:** [`FirebaseAuthClient.kt`](./app/src/main/java/com/krishinest_ai/data/FirebaseAuthClient.kt) handles email/password login, password reset (`sendPasswordReset`), token refresh, and account session persistence alongside FastAPI `/auth/me` profile & role validation.
- **Biometric App Lock:** [`BiometricHelper.kt`](./app/src/main/java/com/krishinest_ai/ui/session/BiometricHelper.kt) guards app re-entry when enabled in Settings.
- **Multilingual Support:** [`LocaleHelper.kt`](./app/src/main/java/com/krishinest_ai/ui/session/LocaleHelper.kt) applies **English (`en`)**, **Telugu (`te`)**, and **Hindi (`hi`)** resources cleanly while preserving `ActivityResultRegistryOwner` across configuration/locale switches.

---

## 6. Network Routing, Security & Backend Connectivity

- [`BackendHttpClient.kt`](./app/src/main/java/com/krishinest_ai/backend/BackendHttpClient.kt):
  - Automatically attaches `Authorization: Bearer <firebase_id_token>` headers.
  - Parses FastAPI's standardized `{ "error": { "code", "message", "details" } }` envelope as well as `detail` strings.
  - Tries candidate base URLs in order via [`BackendConfig.candidateBaseUrls()`](./app/src/main/java/com/krishinest_ai/backend/BackendConfig.kt) and caches the first responsive server endpoint.
  - Supports both JSON (`request`) and binary PDF/audio downloads (`requestBytes`) with configurable connect/read timeouts (`10s–45s` for AI & Supabase Storage calls).
- **Custom Server URL UI:** Nursery owners can enter any PC LAN IP (e.g., `http://192.168.1.10:8001`) directly in **Profile → Settings → Server connection** without rebuilding the APK.

---

## 7. Nursery Role Architecture & Navigation

The Nursery experience lives inside [`NurseryShell.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryShell.kt), controlled by [`NurseryViewModel.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryViewModel.kt) and a dark floating pill bottom navigation bar ([`NurseryBottomBar.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryBottomBar.kt)):

| Tab | Destination Enum | Core Responsibilities |
| :--- | :--- | :--- |
| **Home** | `NurseryTab.HOME` | Nursery header, verification banner, Open-Meteo weather strip, 2×2 KPIs, Quick Actions, Needs Attention, Today's Orders, Growing Spaces occupancy, Ready Soon, Unread messages, Schemes strip, plus bottom-right confetti RAG AI icon |
| **Batches** | `NurseryTab.BATCHES` | Segmented `Spaces | Batches` view, space/batch details & 5-step editors, CSV template/import, 24-per-page Tray grids & QR scanner, 3D interior explorer, Plant Passports, Growth predictions |
| **Market** | `NurseryTab.MARKET` | Red badge for new orders/requests; 5-segment hub (`Insights | Orders | Requests | Listings | Reviews`), order fulfilment timeline (`Requested → Delivered`), cash collected handover, chat, Receipt/Invoice PDFs, CSV export |
| **Nursery** | `NurseryTab.NURSERY` | Daily operational snapshot + 6 categorized tool groups (Inventory, Growing & Quality, Soil & Horticulture, Infrastructure & Digital Twin, AI & Insights, Operations) |
| **Profile** | `NurseryTab.PROFILE` | Profile card + camera upload, Verification documents (`Doc Name` + Supabase `Uploaded` toggle + PDF/image view), editable nursery details + satellite pin picker, photos, public QR share, app settings, and Logout |

---

## 8. Nursery Home Dashboard & Notifications

Implemented in [`ui/nursery/home/NurseryHomeScreen.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/home/NurseryHomeScreen.kt), [`NurseryHomeComponents.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/home/NurseryHomeComponents.kt), and [`NurseryNotificationsSheet.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryNotificationsSheet.kt):
- **Parallel Data Aggregation:** [`NurseryViewModel.refresh()`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryViewModel.kt) runs parallel `async` calls (`/users/me`, `/nursery/batches`, `/nursery/sheds`, `/nursery/seeds`, `/nursery/issues`, `/marketplace/orders`, `/marketplace/my-listings`, `/plant-requests`, `/notifications/alerts`, `/schemes/evaluate`, Open-Meteo), excludes `is_sample` records from all KPI totals, emits cached Room/SharedPrefs state first, and polls every 60s when foregrounded (paused in low-data mode).
- **Top Bar & Alerts Bell:** Displays nursery name, Verified tick, green/grey sync dot + queued offline edit counter, and Notification Bell with live unread count; tapping opens [`NurseryNotificationsSheet`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryNotificationsSheet.kt) with **Mark read**, **Mark all read**, **Delete**, and **Clear all**.
- **Action-First Sections:** Pull-to-refresh, verification banner if unapproved, live weather tip, tappable KPI grid (`Plants in stock`, `New orders`, `Active batches`, `Low stock seeds`), 5 quick actions (`+ Batch`, `+ Seed`, `Scan QR`, `AI Quality`, `Assistant`), Needs Attention links, Today's Orders (`Accept` / `Decline`), Growing Spaces bars, Batches Ready in 7 days, Horticulture Schemes card, and unread Messages.

---

## 9. Batches, Growing Spaces, Trays & CSV Workflows

Located in [`ui/nursery/batches/`](./app/src/main/java/com/krishinest_ai/ui/nursery/batches):
- **Main Screen ([`BatchesMainScreen.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/batches/BatchesMainScreen.kt)):** Segment switch (`Spaces | Batches`), multi-select bulk actions on Spaces, stage/sort filters on Batches (`All | Sown | Germination | Seedling | Ready | Closed`), and expandable FAB (`+ Batch`, `+ Space`, `Import CSV`).
- **Space Detail & Editor ([`SpaceDetailAndEditor.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/batches/SpaceDetailAndEditor.kt)):** Supports `Polyhouse | Shed | Shade net`, unique section bed chips (`Bed A`, `Bed B`), space photos, batch grouping by section, safe delete cascade guards, and offline queuing (`create_space` / `update_space`).
- **Batch Detail & 5-Card Editor ([`BatchDetailAndEditor.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/batches/BatchDetailAndEditor.kt)):**
  - Step-by-step stage tracker (`Sown → Germination → Seedling → Ready`), ready-date prediction (`GET /nursery/batches/{id}/prediction`), seed lot source + germination estimator, Plant Passport issue/rotate/revoke, AI quality check link, marketplace listing shortcut, and hash-chained history timeline.
  - Handles HTTP `409 Conflict` with `"Reload to continue"` and saves edits offline when disconnected.
- **Trays & QR ([`TraysAndQrScreens.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/batches/TraysAndQrScreens.kt)):** Paginated 24-trays-per-page grid, tray QR preview & sharing, and camera QR code scanning / manual code entry.
- **CSV Import ([`SeedlingCsvImport.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/batches/SeedlingCsvImport.kt)):** Download/share template CSV and parse/upload bulk seedling batches safely on background coroutines (`FileProvider`-safe).

---

## 10. Market Hub, Orders, Plant Requests & QR Center

Located in [`ui/nursery/market/`](./app/src/main/java/com/krishinest_ai/ui/nursery/market), [`ui/nursery/orders/`](./app/src/main/java/com/krishinest_ai/ui/nursery/orders), and [`ui/nursery/qr/`](./app/src/main/java/com/krishinest_ai/ui/nursery/qr):
- **Market Insights ([`MarketInsightsTab.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/market/MarketInsightsTab.kt)):** Revenue gradient hero card, Orders/Plants sold/Avg rating/Fulfilment KPIs, Orders trend chart, Crop revenue breakdown, Stock-vs-Demand warnings, Pending money (`Pay online` vs `Pay at nursery`), and actionable insights.
- **Orders (`OrdersMainScreen.kt` & `OrderDetailAndChatScreen.kt`):** Status filter chips (`Requested | Confirmed | Packed | Dispatched | Ready | Delivered | Cancelled/Rejected`), search by `KN-REQ-...`/farmer/crop, swipe or tap Accept/Decline (with mandatory reason), vertical fulfilment timeline, `"Cash collected & complete handover"` for COD/pay-at-nursery orders, farmer Call/WhatsApp/Chat, Receipt & Invoice PDF generation, and CSV export.
- **Plant Requests (`PlantRequestDetailScreen.kt`):** Accept/Reject pre-requests, `Confirmed → Growing → Ready → Delivered` progress tracker, linked batch shortcut, photo progress updates, and bidirectional farmer chat.
- **Listings & Reviews (`MarketListingsAndDetail.kt`, `MarketReviewsTab.kt`):** Live listing editor with price/min-plant validation, publish toggle, rating breakdown (5★–1★), and single-reply nursery responses.
- **QR Center (`QrCenterScreen.kt`, `PrintAndShareHelper.kt`):** 3-tab QR hub (`Nursery | Listings | Trays`) outputting Android `PrintManager` PDF sheets (`Small`, `Medium`, `A4`) and shareable QR images/links.

---

## 11. Nursery Tools Hub, Horticulture Soil Lab & Schemes

Implemented in [`NurseryManageTab.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryManageTab.kt), [`NurserySoilTools.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurserySoilTools.kt), [`NurseryExtraTools.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryExtraTools.kt), and [`ui/nursery/schemes/`](./app/src/main/java/com/krishinest_ai/ui/nursery/schemes):
- **Horticulture Soil & Media Hub ([`NurserySoilTools.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurserySoilTools.kt)):**
  - *Soil & Cocopeat Media Tests:* Log pH, EC (`dS/m`), N/P/K, organic carbon %, porosity % per growing space, or upload a lab report image for **OpenRouter Vision extraction** (`/agronomy/soil-tests/extract-report`).
  - *ICAR Crop Suitability:* Recommends suitable horticulture crops, rootstocks, and media adjustments based on recorded test results.
  - *Tray & Field Fertigation PDF:* Calculates per-cycle/per-batch WSF `19:19:19`, Calcium Nitrate, Potassium Nitrate `13:0:45`, Trichoderma Bio doses, target EC, and downloads official branded PDF schedules (`/agronomy/fertigation/pdf`).
- **Irrigation Schedule & Optimizer (`IrrigationPlannerSheet`):** Displays daily run-time clock pills (`computeScheduleTimes`), `L/cycle` & `L/day` outputs, 2D drip emitter pipe canvas, weather-aware 1-tap rule suggestions, and full drip line create/delete persisted via `/nursery/sheds/{id}/irrigation`.
- **Operations & Exports (`NurseryExtraTools.kt`):** Fast batch Stock Update, AI Plant Scan (photo diagnosis), Seasonal Demand Forecast, Manual Walk-in Orders (record & fulfill), Issues Log, Open-Meteo Weather forecast, Reports CSV exports, and Government Horticulture Schemes eligibility evaluator (`MIDH`, `NHB`, `PM-KUSUM`, etc.).

---

## 12. Digital Twin Satellite Map & 3D Space Explorer

Implemented in [`NurseryMapDigitalTwin.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryMapDigitalTwin.kt) and [`Polyhouse3DViewer.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/batches/Polyhouse3DViewer.kt):

### 12.1 Top Header & Tabs
- Emerald header displaying space count, placed structures count, `Unsaved` / `Saved` status, toggleable search bar, and pill switcher: **`Map & Twin | Space Cards | 3D & Inside`**.

### 12.2 Interactive Satellite / Street Slippy Map (`NurserySlippyMapCanvas`)
- **Zero-Key Web Mercator Tile Engine:** Renders Esri `World_Imagery` + `World_Boundaries_and_Places` reference overlays (`maxNativeZ = 18`) and OpenStreetMap (`maxNativeZ = 19`) across display zooms `z2`–`z20`, with automatic parent-tile cropping (`srcOffset`/`srcSize`) so zooming never shows blank/error frames.
- **Gestures:** `awaitEachGesture` with `rememberUpdatedState` supports 2-finger pinch-to-zoom anchored via `zoomAroundPoint`, smooth single-finger panning, and structure hit-testing without parent scroll conflicts.
- **Photon Place Search (`PhotonPlaceSearchBox`):** Queries `https://photon.komoot.io/api/?q=...&limit=8` to fly straight to any village, town, or landmark — shared cleanly between **Digital Twin** and **Profile → Edit nursery details (`PlaceSearchAndMapDialog`)**.
- **Layout Editing (`GET` / `PUT /nursery/layout`):** Draw plot boundary polygons with spherical shoelace area calculation ($\text{m}^2$ & acres), draw multi-corner growing space polygons (`Draw Space`), place facilities (`Water tank`, `Packing`, `Storage`, `Gate`, `Path`), adjust dimensions/angle, move structures, and save directly to Firestore.

### 12.3 Space Cards & 3D Interior (`PolyhouseInteractive3DCard`)
- **Space Cards Tab:** KPI summary strip (`Spaces`, `Active batches`, `Plants`), visual space cards (`img_polyhouse_3d` for polyhouses & custom `GreenhouseVectorSchematic` Canvas for sheds/shade-nets), `"On map"` badges, occupancy bars, and expandable **Section Beds** showing color-coded batch chips and **24-per-page Tray Grids**.
- **3D & Inside Tab:** Interactive isometric 3D polyhouse/greenhouse Canvas with 2-axis drag rotation/tilt, pinch-to-zoom, Door Open/Close animation, Translucent Cover toggle (`See inside` / `Show cover`), `3D Render` / `3D Model` switch, and clickable batch beds opening full batch & tray inspection.

---

## 13. RAG AI Assistant (Floating Chat & Action Mode)

Powered by [`Backend/app/modules/assistant/router.py`](../Backend/app/modules/assistant/router.py) & `knowledge_base.py` (BM25/IDF retrieval + live Firestore nursery document retrieval + OpenRouter LLM):

1. **Home Bottom-Right Floating RAG Chat (`RagAssistantChat.kt`):**
   - Rendered on `NurseryTab.HOME` as an icon-only circular emerald button surrounded by animated confetti/sparkle particles (`RagConfettiFloatingIconButton`).
   - Tapping opens **`RagChatOnlyScreenDialog`** — a clean, focused Q&A chat screen that answers strictly from your live nursery records + retrieved ICAR-IIHR / TNAU / NHB / FAO / DPPQS knowledge base chunks (`POST /nursery-assistant`), complete with conversation history and clickable source citations.
2. **Full Nursery Assistant Tool (`AssistantToolSheet` in [`NurseryToolSheets.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryToolSheets.kt)):**
   - Accessible from Quick Actions / Nursery Hub; adds **Language selector** (`EN`, `తెలుగు`, `हिन्दी`, `தமிழ்`, `ಕನ್ನಡ`), **Voice input** (`RecognizerIntent`), **Spoken replies** (`POST /nursery-assistant/speech` MP3 + Android `TextToSpeech` fallback), and **`Manage Records` mode** (`POST /nursery-assistant/prepare-action`) executing confirmed mutations (`create_space`, `update_space`, `create_batch`, `update_batch`, `create_seed_lot`, `update_seed_lot`, `save_listing`, `set_listing_visibility`, `create_order`, `create_issue`).

---

## 14. Nursery Profile, Supabase Uploads & Verification

Implemented in [`NurseryProfileScreen.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/profile/NurseryProfileScreen.kt) and [`EditNurseryDetailsSheet.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/profile/EditNurseryDetailsSheet.kt):
- **3-Step Supabase Upload (`NurseryBackendService.uploadFileDetailed`):**
  1. Reads chosen document/photo URI bytes asynchronously on `Dispatchers.IO` (10 MB limit, normalized MIME types).
  2. Requests signed upload URL (`POST /files/upload-sessions`) -> executes fixed-length binary `PUT` directly to Supabase Storage (`agriculture-documents` / `nursery-images`) -> confirms metadata (`POST /files/upload-sessions/{id}/complete`) -> patches `PATCH /users/me`.
- **Verification Card (`VerificationStatusCard`):**
  - Supports **Document Name presets & custom input** (`Nursery Registration`, `Horticulture License`, `GST / Udyam`, `Land / Lease Proof`), live `"Uploading to Supabase…"` progress indicator, clickable **View** action via signed download URL (`GET /files/{id}/download-url`), and per-document **`Uploaded` Switch toggle** (toggling off detaches & deletes the file).
- **Edit Nursery Details + Map Pin:** Full-screen sectioned editor with `"Discard changes?"` guard and `"Search town or pin on Satellite map"` picker filling latitude/longitude and location fields.

---

## 15. Offline Caching & Optimistic Sync Queue

- [`NurseryCacheStore.kt`](./app/src/main/java/com/krishinest_ai/data/NurseryCacheStore.kt) caches fetched spaces, batches, seeds, orders, listings, plant requests, issues, alerts, and weather locally, updating `"Last synced X min ago"` when offline ([`NetworkMonitor.kt`](./app/src/main/java/com/krishinest_ai/data/NetworkMonitor.kt)).
- Pending space/batch creates and updates made while offline are stored as `QueuedMutation` records, shown via the top-bar sync badge (`queuedCount`), and automatically flushed by [`NurseryViewModel.flushOfflineQueue()`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryViewModel.kt) once connectivity is restored, alerting the user on `409` revision conflicts.

---

## 16. Setup, Running & Build Verification

### 16.1 Configure Server & Environment
1. Configure backend secrets in [`KrishiNest-Ai_Apk/backend-server/.env`](./backend-server/.env) (Firebase credentials, `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `OPENROUTER_API_KEY`).
2. Configure Android endpoints in [`KrishiNest-Ai_Apk/android.env`](./android.env):
   ```properties
   API_BASE_URL=http://10.0.2.2:8001
   API_BASE_URL_DEVICE=http://<YOUR_PC_LAN_IP>:8001
   FIREBASE_PROJECT_ID=krishinest-ai
   ```
3. Ensure [`app/google-services.json`](./app/google-services.json) matches package `com.krishinest.ai`.

### 16.2 Start the Bundled Backend
From `KrishiNest-Ai_Apk/backend-server`:
```powershell
python -m uvicorn app.main:app --host 0.0.0.0 --port 8001
```
*(Use `python -m uvicorn` on Windows hosts where direct `.exe` script execution is restricted by Device Guard policies.)*

### 16.3 Compile & Build APK
From `KrishiNest-Ai_Apk` (PowerShell):
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:compileDebugKotlin --console=plain
.\gradlew.bat :app:assembleDebug --console=plain
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`.
