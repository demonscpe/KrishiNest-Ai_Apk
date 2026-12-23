# KrishiNest AI Android APK — Complete Project Documentation

**Project Title:** KrishiNest AI Android Application (`KrishiNest-Ai_Apk`) — *Native Kotlin & Jetpack Compose Mobile Client with Bundled FastAPI Backend*  
**Package / Application ID:** `com.krishinest.ai` (Kotlin source namespace `com.krishinest_ai`)  
**Current Version:** `v1.1.0` (`versionCode = 2`)  
**Document Scope:** Complete Mobile Architecture, Authentication & Keystore Security, OkHttp Single-Flight Networking, Role-Based Nursery & Farmer Apps, Indexed SQLite Persistence & `409` Conflict Resolution, FCM Push Notifications & Deep Links, Launcher Shortcuts & Home Widget, Batches & QR Traceability, Marketplace & Multi-Mode Payments, Digital Twin Map & 3D Space Explorer, RAG AI & On-Device Field Intelligence, Supabase Storage, Testing, CI/CD, and Production Go-Live Guide  
**Source of Truth:** Directly derived from [`KrishiNest-Ai_Apk/app/`](./app), [`KrishiNest-Ai_Apk/backend-server/`](./backend-server), [`.github/workflows/android-ci.yml`](./.github/workflows/android-ci.yml), and [`ENHANCEMENT_PLAN.md`](./ENHANCEMENT_PLAN.md).

---

## Table of Contents

1. [Executive Summary](#1-executive-summary)
2. [Implementation Maturity Matrix](#2-implementation-maturity-matrix)
3. [Technology Stack & Gradle Configuration](#3-technology-stack--gradle-configuration)
4. [Project Directory & Module Map](#4-project-directory--module-map)
5. [Design Tokens, Typography, Adaptive Layout & Dark Mode](#5-design-tokens-typography-adaptive-layout--dark-mode)
6. [Authentication, Onboarding, Localization & Account Lifecycle](#6-authentication-onboarding-localization--account-lifecycle)
7. [Network Routing, OkHttp Single-Flight Refresh & Device Security](#7-network-routing-okhttp-single-flight-refresh--device-security)
8. [Nursery Role Architecture & 5-Tab Experience](#8-nursery-role-architecture--5-tab-experience)
9. [Nursery Home Dashboard & Alerts Bell](#9-nursery-home-dashboard--alerts-bell)
10. [Batches, Growing Spaces, Trays & CSV Workflows](#10-batches-growing-spaces-trays--csv-workflows)
11. [Market Hub, Orders, Plant Requests & QR Center](#11-market-hub-orders-plant-requests--qr-center)
12. [Nursery Tools Hub, Horticulture Soil Lab, Modular P2 Workbook & On-Device AI](#12-nursery-tools-hub-horticulture-soil-lab-modular-p2-workbook--on-device-ai)
13. [Digital Twin Satellite Map & 3D Space Explorer](#13-digital-twin-satellite-map--3d-space-explorer)
14. [RAG AI Assistant (Confetti Floating Chat & Action Mode)](#14-rag-ai-assistant-confetti-floating-chat--action-mode)
15. [Nursery Profile, Supabase Uploads, Verification & WhatsApp Sharing](#15-nursery-profile-supabase-uploads-verification--whatsapp-sharing)
16. [Farmer Role Architecture & Complete 5-Tab Experience](#16-farmer-role-architecture--complete-5-tab-experience)
17. [FCM Push Notifications, App Links, Launcher Shortcuts & Home Widget](#17-fcm-push-notifications-app-links-launcher-shortcuts--home-widget)
18. [Indexed SQLite Database, 10-Type Offline Queue & 409 Conflict Resolution](#18-indexed-sqlite-database-10-type-offline-queue--409-conflict-resolution)
19. [Bundled FastAPI Backend (`backend-server/`) & Mobile REST Reference](#19-bundled-fastapi-backend-backend-server--mobile-rest-reference)
20. [Quality Assurance, Automated Unit/Contract Tests & GitHub Actions CI](#20-quality-assurance-automated-unitcontract-tests--github-actions-ci)
21. [Setup, Local Development, Release Signing & Cloud Deployment](#21-setup-local-development-release-signing--cloud-deployment)
22. [External Production Go-Live Checklist](#22-external-production-go-live-checklist)

---

## 1. Executive Summary

`KrishiNest-Ai_Apk` is the production-structured native Android application for **KrishiNest AI**, built with **Kotlin 2.4** and **Jetpack Compose (Material 3)**, paired with an isolated FastAPI modular monolith in [`backend-server/`](./backend-server). It delivers end-to-end mobile workflows for **both** primary agricultural personas:

- **Nursery Owners (`NurseryShell`)**: Manage growing spaces (polyhouses, sheds, shade-nets), seed inventory (with ICAR catalog, grading & 100-row CSV import), seedling batches & 24-per-page tray QR sheets, soil/media lab tests & fertigation PDFs, drip irrigation schedules, 2D satellite digital twins & interactive 3D interiors, marketplace listings & insights, incoming farmer orders & custom crop pre-requests, daily checklists, spray/fertigation logs, per-batch cost/profit margins, dated photo journals, on-device leaf stress & OCR triage, and UTF-8 BOM CSV / branded PDF exports.
- **Farmers (`FarmerShell`)**: Browse verified nurseries & seedling listings (with category, verified, delivery, and price/stock/rating filters), place orders via a `FLAG_SECURE`-protected Demo Payment Gateway (`UPI MPIN`, `Net Banking`, `Card`) or `Pay at Nursery`, track 6-step order fulfilment, download Receipt & Invoice PDFs, chat with photo attachments, submit custom plant pre-requests & restock wishlist alerts, map farm boundaries via **live GPS walking** or satellite corner taps, manage plots/crops & survival timelines (plus Crop CSV import), and verify SHA-256 plant passports.

### Core Architectural Pillars
1. **Zero Client Secrets & Keystore Encryption:** Firebase Authentication (`firebase-auth`) issues short-lived ID tokens on device, stored at rest using hardware-backed **Android Keystore AES-256-GCM** ([`SessionStore.kt`](./app/src/main/java/com/krishinest_ai/data/SessionStore.kt)) and automatically wiped on logout or UID switch. All LLM/vision/TTS (`OPENROUTER_API_KEY`), Firestore Admin, and Supabase Storage service keys stay strictly inside `backend-server/.env`.
2. **Release-Hardened OkHttp Networking:** [`BackendHttpClient.kt`](./app/src/main/java/com/krishinest_ai/backend/BackendHttpClient.kt) runs on **OkHttp 4.12.0** with connection pooling, single-flight `Mutex` `401` token refresh + retry, `X-Request-ID` & `Idempotency-Key` headers, optional SHA-256 `CertificatePinner`, `403` role auto-resync, and `429` cooldown messaging. Release builds strictly enforce `HTTPS` (`cleartextTrafficPermitted="false"`), while debug builds allow local emulator (`10.0.2.2:8001`), USB `adb reverse` (`127.0.0.1:8001`), and LAN Wi-Fi overrides.
3. **SQLite Offline-First Engine:** [`KrishiNestSqliteDb.kt`](./app/src/main/java/com/krishinest_ai/data/local/KrishiNestSqliteDb.kt) backs [`NurseryCacheStore.kt`](./app/src/main/java/com/krishinest_ai/data/NurseryCacheStore.kt) with **14 indexed SQLite tables**, queuing 10 offline mutation types and presenting an interactive [`ConflictResolutionDialog.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/ConflictResolutionDialog.kt) (`Keep Mine` vs. `Use Server`) when optimistic concurrency (`409`) conflicts arise.
4. **Native Android Engagement & Adaptive UI:** Integrates **Firebase Cloud Messaging** (`firebase-messaging`), 4 Android 8+ notification channels, **Android App Links** (`/nurseries/{id}`, `/passport/{token}`, `/verify`), **Launcher App Shortcuts**, a **Home-Screen AppWidget**, one-tap **WhatsApp sharing**, 5 UI languages (`en`, `te`, `hi`, `ta`, `kn`), and adaptive **`NavigationRail`** layouts on tablets and foldables (`>= 600dp`).

---

## 2. Implementation Maturity Matrix

| Subsystem | Status | Primary Source Modules |
| :--- | :--- | :--- |
| **Splash, Onboarding, Auth, Biometrics & 5-Locale i18n (`en/te/hi/ta/kn`)** | **Complete** | `MainActivity.kt`, `ui/splash/`, `ui/onboarding/`, `ui/auth/`, `ui/session/`, `res/values*/` |
| **Release Network Lockdown, R8 ProGuard, Keystore Signing & `FLAG_SECURE`** | **Complete** | `BackendConfig.kt`, `BackendHttpClient.kt`, `DeviceSecurityGuard.kt`, `proguard-rules.pro`, `res/xml/network_security_config.xml` |
| **Nursery 5-Tab App (`Home | Batches | Market | Nursery | Profile`)** | **Complete** | `ui/nursery/NurseryShell.kt`, `NurseryViewModel.kt`, `home/`, `batches/`, `market/`, `orders/`, `qr/`, `profile/` |
| **Farmer 5-Tab App (`Home | Market | Requests | Lands | Profile`)** | **Complete** | `ui/farmer/FarmerShell.kt`, `FarmerViewModel.kt`, `FarmerHomeAndMarket.kt`, `FarmerRequestsAndLands.kt`, `FarmerProfileTab.kt`, `FarmerBackendService.kt` |
| **Indexed SQLite DB (14 Tables), 10-Type Offline Queue & `409` Conflict UI** | **Complete** | `data/local/KrishiNestSqliteDb.kt`, `data/NurseryCacheStore.kt`, `ui/nursery/ConflictResolutionDialog.kt` |
| **FCM Push Notifications, App Links, Launcher Shortcuts & Home Widget** | **Complete** | `notifications/KrishiNestMessagingService.kt`, `NotificationChannels.kt`, `DeepLinkRouter.kt`, `widget/KrishiNestWidgetProvider.kt`, `res/xml/shortcuts.xml` |
| **Digital Twin Map (7-Day Disk Tile Cache) & Low-RAM-Guarded 3D Viewer** | **Complete** | `ui/nursery/NurseryMapDigitalTwin.kt`, `ui/nursery/batches/Polyhouse3DViewer.kt` |
| **Soil Lab, Fertigation PDF, Schemes, RAG Chat & Modular P2 Tools** | **Complete** | `NurserySoilTools.kt`, `RagAssistantChat.kt`, `NurseryToolSheets.kt`, `NurseryExtraTools.kt`, `ui/nursery/tools/*` |
| **Account Data JSON Export & Biometric-Guarded Account Deletion** | **Complete** | `ui/nursery/tools/AccountPrivacyAndDeleteSheet.kt`, `backend-server/app/modules/users/router.py` |
| **JVM Unit & Contract Tests (`11/11` Passing) + GitHub Actions CI + Docker** | **Complete** | `app/src/test/java/com/krishinest_ai/*`, `.github/workflows/android-ci.yml`, `backend-server/Dockerfile`, `backend-server/render.yaml` |

---

## 3. Technology Stack & Gradle Configuration

| Component | Configuration / Version ([`libs.versions.toml`](./gradle/libs.versions.toml), [`app/build.gradle.kts`](./app/build.gradle.kts)) |
| :--- | :--- |
| **Android Gradle Plugin (AGP)** | `9.5.3` (`gradle-9.6.0-bin.zip` in [`gradle-wrapper.properties`](./gradle/wrapper/gradle-wrapper.properties)) |
| **Kotlin & Compose** | Kotlin `2.4.10`, Jetpack Compose BOM `2026.02.01`, Material 3 (Adaptive `NavigationRail` + Pill Navbar) |
| **SDK & Versioning** | `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`, Java `11`, `versionCode = 2`, `versionName = "1.1.0"` |
| **Networking** | `com.squareup.okhttp3:okhttp:4.12.0` (connection pooling, single-flight `401` refresh, `CertificatePinner`) |
| **Firebase** | `com.google.gms.google-services` + Firebase BoM `35.3.0` (`firebase-auth`, `firebase-messaging`) |
| **Local Persistence** | Native Android `SQLiteOpenHelper` (`krishinest_local.db`, 14 indexed tables) + Keystore `AES/GCM/NoPadding` |
| **Navigation & Lifecycle** | `androidx.navigation:navigation-compose:2.8.3`, `androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1`, `androidx.activity:activity-compose:1.13.0` |
| **Device & OS APIs** | `androidx.core:core-splashscreen:1.0.1`, `androidx.biometric:biometric:1.1.0`, `AppWidgetProvider`, `LocationManager`, `PrintManager`, `FileProvider`, `TextToSpeech`, `MediaPlayer`, `RecognizerIntent` |
| **Bundled Backend (`backend-server/`)** | Python 3.12+ FastAPI modular monolith (`python -m uvicorn app.main:app --host 0.0.0.0 --port 8001`), containerized via [`Dockerfile`](./backend-server/Dockerfile) & [`render.yaml`](./backend-server/render.yaml) |
| **External Cloud APIs** | Open-Meteo (live farm/nursery weather), Photon Komoot (place geocoding), Esri `World_Imagery` + OpenStreetMap slippy tiles |

---

## 4. Project Directory & Module Map

```text
KrishiNest-Ai_Apk/
├── .github/workflows/android-ci.yml     # GitHub Actions CI (unit tests, lint, debug APK, release .aab)
├── .gitignore                           # Excludes .env, android.env, google-services.json, *.jks, keystore.properties
├── android.env                          # Local Emulator & LAN API_BASE_URL configuration (git-ignored)
├── ENHANCEMENT_PLAN.md                  # Section 1–12 enhancement traceability matrix
├── PROJECT_DOCUMENT.md                  # Complete Android project documentation (this file)
├── gradle/libs.versions.toml            # Gradle version catalog
├── backend-server/                      # Bundled FastAPI + OpenRouter + Firebase + Supabase server
│   ├── Dockerfile                       # Production container image (Cloud Run / Render / VPS)
│   ├── render.yaml                      # Render HTTPS deployment blueprint
│   ├── api/v1/router.py                 # Mounts all /api/v1 routers including /app/version
│   └── app/modules/                     # auth, users, nursery, farmer, marketplace, passports, assistant, agronomy, ml, enterprise, notifications
└── app/
    ├── build.gradle.kts                 # BuildConfig fields, optional keystore signing, R8/ProGuard, OkHttp & FCM deps
    ├── proguard-rules.pro               # R8 keep rules for DTOs, Firebase, OkHttp, Notifications & Widget
    ├── src/debug/
    │   ├── AndroidManifest.xml          # Debug cleartext allowance
    │   └── res/xml/network_security_config.xml # Debug-only cleartext HTTP allowance
    ├── src/test/java/com/krishinest_ai/
    │   ├── NurseryDomainLogicTest.kt    # JVM unit tests (CSV formula escape, irrigation times/volume, geodesic area)
    │   └── EnhancementFeaturesTest.kt   # JVM unit & contract tests (UTF-8 BOM, FCM 32-hex ID, batch economics, seed/crop CSVs, offline OCR, WhatsApp links)
    └── src/main/
        ├── AndroidManifest.xml          # Permissions, WhatsApp queries, App Links, Shortcuts, FCM Service, Widget, FileProvider
        ├── res/
        │   ├── font/                    # Georama font family (Regular, Medium, SemiBold, Bold, ExtraBold)
        │   ├── drawable/                # Adaptive + monochrome app icon, splash vector, img_polyhouse_3d, bg_widget_emerald
        │   ├── layout/widget_krishinest.xml # Home-screen AppWidget layout
        │   ├── values*/strings.xml      # Localized strings: English, Telugu (te), Hindi (hi), Tamil (ta), Kannada (kn)
        │   └── xml/                     # network_security_config (HTTPS-only), shortcuts, krishinest_widget_info, file_paths
        └── java/com/krishinest_ai/
            ├── MainActivity.kt          # Splash API, POST_NOTIFICATIONS prompt, onNewIntent deep links, NavHost
            ├── backend/
            │   ├── BackendConfig.kt     # Release HTTPS lockdown + debug Emulator/USB/LAN/Custom URL routing
            │   ├── BackendHttpClient.kt # OkHttp 4.12 client, single-flight 401 refresh, CertPinner, X-Request-ID, Idempotency-Key
            │   ├── NurseryBackendService.kt # Nursery, Market, Soil, Layout, RAG, Bulk Stock, App Version & Account Lifecycle client
            │   └── FarmerBackendService.kt  # Farmer Fields/Plots/Crops/Timeline, Demo Payments, Reviews, Wishlist & Passport Verify client
            ├── data/
            │   ├── local/KrishiNestSqliteDb.kt # 14-table indexed SQLite engine + reactive changeTick StateFlow
            │   └── Models.kt, NurseryModels.kt, SessionStore.kt, NurseryCacheStore.kt, FirebaseAuthClient.kt, KrishiNestApi.kt, NurseryApi.kt, NetworkMonitor.kt
            ├── notifications/
            │   ├── NotificationChannels.kt     # Orders, Messages, Stock alerts & Verification channels
            │   ├── KrishiNestMessagingService.kt # FirebaseMessagingService + device token sync
            │   └── DeepLinkRouter.kt           # App Links, FCM push taps & Launcher Shortcut StateFlow router
            ├── security/
            │   └── DeviceSecurityGuard.kt      # FLAG_SECURE SecureScreenEffect, token clipboard scrub, root signal check
            ├── widget/
            │   └── KrishiNestWidgetProvider.kt # Home-screen AppWidget updating orders, low stock & weather
            └── ui/
                ├── theme/               # Color.kt, Theme.kt, Type.kt (Georama)
                ├── components/          # BrandLogo, GrowLoader, Illustrations, Inputs, SkeletonLoader
                ├── splash/, onboarding/, welcome/, auth/, session/, home/
                ├── farmer/              # Complete 5-Tab Farmer Role Experience
                │   ├── FarmerShell.kt, FarmerBottomBar.kt, FarmerViewModel.kt
                │   ├── FarmerHomeAndMarket.kt    # Farmer Home + Market (Filters, Sort, Public Nursery Page, Wishlist)
                │   ├── FarmerRequestsAndLands.kt # FLAG_SECURE Multi-Mode Payments, Receipt/Invoice PDFs, Chat, GPS Boundary Walk, Crop CSV
                │   └── FarmerProfileTab.kt       # Farmer Profile, PassportTrustSheet, Settings, Privacy & Account Deletion
                └── nursery/             # Complete 5-Tab Nursery Role Experience
                    ├── NurseryShell.kt, NurseryBottomBar.kt, NurseryTabs.kt, NurseryViewModel.kt, ConflictResolutionDialog.kt
                    ├── home/, batches/, market/, orders/, qr/, schemes/, profile/
                    ├── NurseryManageTab.kt, NurseryMapDigitalTwin.kt, NurserySoilTools.kt
                    ├── NurseryExtraTools.kt, NurseryToolSheets.kt, NurseryNotificationsSheet.kt, RagAssistantChat.kt
                    └── tools/           # Modular Single-Responsibility P2 Feature Sheets
                        ├── WhatsAppShareHelper.kt
                        ├── DailyChecklistAndLogsSheet.kt
                        ├── SeedCatalogAndCsvSheet.kt
                        ├── SmartFieldIntelligenceSheet.kt
                        └── AccountPrivacyAndDeleteSheet.kt
```

---

## 5. Design Tokens, Typography, Adaptive Layout & Dark Mode

Defined in [`ui/theme/Color.kt`](./app/src/main/java/com/krishinest_ai/ui/theme/Color.kt), [`ui/theme/Type.kt`](./app/src/main/java/com/krishinest_ai/ui/theme/Type.kt), and [`ui/theme/Theme.kt`](./app/src/main/java/com/krishinest_ai/ui/theme/Theme.kt):

| Token | Light Mode Value | Dark Mode Value | Usage |
| :--- | :--- | :--- | :--- |
| **Primary Emerald** | `#0A5030` (`EmeraldPrimary`) | `#66D18F` (`DarkPrimary`) | Headers, primary CTAs, active chips, splash/widget gradient (`#0A5030` → `#063A22`) |
| **Accent / Mint** | `#4CAF50` / `#E8F5EE` | `#10482C` / `#CDEFD9` | Verified badges, positive deltas, container highlights |
| **Background / Surface** | `#FAFCF9` / `#FFFFFF` | `#0D1510` / `#141F19` | Screen canvas & `16dp` rounded cards |
| **Warning / Amber** | `#F2B84B` (`Sun`) | `#F2B84B` | Verification pending banners, 70–90% occupancy bars, climate guardrails |
| **Error** | `#D32F2F` (`ErrorLight`) | `#EF5350` (`ErrorDark`) | Validation errors, >90% occupancy, destructive account/logout actions |
| **Typography** | **Georama** (`Normal`, `Medium`, `SemiBold`, `Bold`, `ExtraBold`) | Same | Applied across every Material 3 `AppTypography` slot |
| **Adaptive Navigation** | Floating dark pill bottom bar (`< 600dp` phones) | Material 3 **`NavigationRail`** (`>= 600dp` tablets & foldables) | Active in both `NurseryShell` and `FarmerShell` |

---

## 6. Authentication, Onboarding, Localization & Account Lifecycle

### 6.1 Navigation Graph ([`MainActivity.kt`](./app/src/main/java/com/krishinest_ai/MainActivity.kt))

```text
Android 12 SplashScreen API → Compose SplashScreen (1.5s sprout animation + token/profile resolution)
   ├─ First Launch                   → OnboardingScreen (3 slides + 5-language picker) → WelcomeScreen
   ├─ No Active Session              → WelcomeScreen
   │                                      ├─ LoginScreen (Firebase Auth + /users/me + /auth/me + Biometric option)
   │                                      └─ RoleSelectScreen (Farmer | Nursery Owner)
   │                                            ├─ FarmerRegisterScreen (1 screen)
   │                                            └─ NurseryRegisterScreen (3-step wizard: Account → Business → Location)
   └─ Authenticated Session          → Role Destination
                                          ├─ role == "nursery" → NurseryShell (5 tabs)
                                          ├─ role == "farmer"  → FarmerShell  (5 tabs)
                                          └─ other web role    → UnsupportedRoleScreen
```

### 6.2 Localization, Biometrics & Account Management
- **5 UI Languages + Backend Sync:** Native string resources for **English (`en`)**, **Telugu (`te`)**, **Hindi (`hi`)**, **Tamil (`ta`)**, and **Kannada (`kn`)** ([`LocaleHelper.kt`](./app/src/main/java/com/krishinest_ai/ui/session/LocaleHelper.kt)). Changing language in [`SessionViewModel.setLanguage`](./app/src/main/java/com/krishinest_ai/ui/session/SessionViewModel.kt) persists locally and syncs `preferred_language` via `PATCH /api/v1/users/me`.
- **In-App Credential Updates:** Both Nursery and Farmer profiles provide in-app **Change Email** (`POST /api/v1/auth/change-email`) and **Change Password** (`POST /api/v1/auth/change-password`) dialogs with current-password re-authentication plus a Firebase reset-link option.
- **Biometric Lock & Step-Up (`BiometricHelper.kt`, `SecureScreenEffect`):** Optional app-entry lock (with `FLAG_SECURE` screen-capture protection while locked) plus biometric step-up verification before permanent account deletion.
- **Data Export & Account Deletion (`AccountPrivacyAndDeleteSheet.kt`):** Users can download their full JSON archive (`GET /api/v1/users/me/export`) or permanently delete their account (`DELETE /api/v1/users/me` after typing `DELETE` + biometric confirmation).

---

## 7. Network Routing, OkHttp Single-Flight Refresh & Device Security

- **OkHttp Client ([`BackendHttpClient.kt`](./app/src/main/java/com/krishinest_ai/backend/BackendHttpClient.kt)):**
  - Uses a shared `OkHttpClient` (`4.12.0`) connection pool (`6` idle connections, `5 min` keep-alive) with per-request connect/read timeouts.
  - **Single-Flight `401` Refresh:** When concurrent requests receive HTTP `401`, a `Mutex` refreshes the Firebase ID token **once** (`FirebaseAuthClient.getCurrentSession(forceRefresh = true)`) and retries each failed call once with the fresh token.
  - **Observability & Idempotency:** Attaches `X-Request-ID` to all calls and `Idempotency-Key` to mutating requests (`POST`, `PUT`, `PATCH`, `DELETE`), and captures pagination headers (`X-Next-Cursor`, `X-Has-More`) without logging tokens or PII.
  - **Role & Rate-Limit Resilience:** Triggers `SessionViewModel.refreshProfile()` on HTTP `403` role mismatches and maps HTTP `429` (`rate_limit_exceeded`) to a friendly cooldown message.
  - **Certificate Pinning:** Automatically activates OkHttp `CertificatePinner` (primary + backup SHA-256 pins) on release HTTPS hosts when `API_CERT_PIN_SHA256` is set in `android.env`.
- **Release vs. Debug Isolation ([`BackendConfig.kt`](./app/src/main/java/com/krishinest_ai/backend/BackendConfig.kt)):**
  - **Release:** [`main/res/xml/network_security_config.xml`](./app/src/main/res/xml/network_security_config.xml) enforces `cleartextTrafficPermitted="false"`, `setCustomUrl()` is a no-op, the Wi-Fi Server URL row is hidden from Profile, and `candidateBaseUrls()` accepts only `https://` `primaryBaseUrl`.
  - **Debug:** [`debug/res/xml/network_security_config.xml`](./app/src/debug/res/xml/network_security_config.xml) permits HTTP for `10.0.2.2:8001`, `127.0.0.1:8001`, LAN IP, and debug custom Wi-Fi URLs.
- **Screen & Device Hygiene ([`DeviceSecurityGuard.kt`](./app/src/main/java/com/krishinest_ai/security/DeviceSecurityGuard.kt)):** Applies `WindowManager.LayoutParams.FLAG_SECURE` on payment and lock screens, marks copied links as sensitive on Android 13+, scrubs JWT-shaped clipboard entries on logout, and shows a non-blocking warning banner if custom `test-keys` or `su` binaries are detected.

---

## 8. Nursery Role Architecture & 5-Tab Experience

Hosted in [`NurseryShell.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryShell.kt) and driven by [`NurseryViewModel.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryViewModel.kt):

| Tab | Enum | Core Capabilities |
| :--- | :--- | :--- |
| **Home** | `NurseryTab.HOME` | Header + Verified tick + sync/queue counter + Bell badge, verification banner, Open-Meteo weather strip, 2×2 tappable KPIs, Quick Actions, Needs Attention, Today's Orders (`Accept`/`Decline`), Growing Spaces bars, Ready Soon, Schemes card, Unread Messages, and bottom-right Confetti RAG AI button |
| **Batches** | `NurseryTab.BATCHES` | `Spaces | Batches` segments, Space/Batch details & 5-card editors, Seedling CSV template & import, 24-per-page Tray grids & QR scanner, low-RAM-guarded 3D space viewer, Plant Passports, AI quality & ready-date forecast |
| **Market** | `NurseryTab.MARKET` | Red unread badge; 5 segments (`Insights | Orders | Requests | Listings | Reviews`), 6-step order timeline, cash-collected handover, farmer Call/WhatsApp/Chat, Receipt & Invoice PDFs, listing editor, review replies |
| **Nursery** | `NurseryTab.NURSERY` | Operations snapshot + 6 categorized tool groups covering Inventory, Seed Catalog/CSV, Soil Lab, Fertigation PDF, On-Device Smart Field AI, Photo Journal, Digital Twin, Irrigation, Demand Forecast, Reports, Daily Checklist, Spray Log, Cost/Profit, Manual Orders, Issues, Weather & Schemes |
| **Profile** | `NurseryTab.PROFILE` | Profile card, Supabase verification document uploader (`1600px` JPEG compression + `Uploaded` toggle + signed viewer), editable nursery details + satellite pin picker, photos, 1-tap WhatsApp & QR share, 5-language/notification/low-data/biometric/credential settings, Privacy/Export/Delete Account, and Logout |

---

## 9. Nursery Home Dashboard & Alerts Bell

Implemented in [`NurseryHomeScreen.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/home/NurseryHomeScreen.kt), [`NurseryHomeComponents.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/home/NurseryHomeComponents.kt), and [`NurseryNotificationsSheet.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryNotificationsSheet.kt):
- **SQLite-First Instant Paint + Parallel Refresh:** Emits cached SQLite tables immediately on launch, flushes queued offline edits, runs parallel `async` fetches (`/users/me`, `/nursery/batches`, `/nursery/sheds`, `/nursery/seeds`, `/nursery/issues`, `/marketplace/orders`, `/marketplace/my-listings`, `/marketplace/plant-requests`, `/notifications/alerts`, `/schemes/evaluate`, Open-Meteo), excludes `is_sample` records from KPIs, refreshes the Home-screen AppWidget, and polls every 60s while foregrounded (paused in Low-Data Mode).
- **Haptic Incoming Order Banner:** Triggers haptic feedback and an in-app top banner whenever new orders or plant requests arrive while the app is open.
- **Notifications Sheet:** Supports **Mark read**, **Mark all read**, **Delete**, and **Clear all** synchronized with `/api/v1/notifications/alerts`.

---

## 10. Batches, Growing Spaces, Trays & CSV Workflows

Located in [`ui/nursery/batches/`](./app/src/main/java/com/krishinest_ai/ui/nursery/batches):
- **Spaces & Batches Lists (`BatchesMainScreen.kt`):** Occupancy summary strip, color-coded capacity bars (`<70%` green, `70–90%` amber, `>90%` red), stage filter chips (`All | Sown | Germination | Seedling | Ready | Closed`), sort options, and expandable `+` FAB (`+ Batch`, `+ Space`, `Import CSV`).
- **Space & Batch Editors (`SpaceDetailAndEditor.kt`, `BatchDetailAndEditor.kt`):** Validates capacity, unique bed sections, seed lot germination estimates, tray × plants/tray totals, date ordering, and cascade-delete rules; queues mutations offline and surfaces `409` conflicts cleanly.
- **Trays, QR & CSV (`TraysAndQrScreens.kt`, `SeedlingCsvImport.kt`):** 24-trays-per-page grid, offline-readable tray QR sheets, camera QR scanner, and background-threaded Seedling CSV template download & bulk import.

---

## 11. Market Hub, Orders, Plant Requests & QR Center

Located in [`ui/nursery/market/`](./app/src/main/java/com/krishinest_ai/ui/nursery/market), [`ui/nursery/orders/`](./app/src/main/java/com/krishinest_ai/ui/nursery/orders), and [`ui/nursery/qr/`](./app/src/main/java/com/krishinest_ai/ui/nursery/qr):
- **Market Insights (`MarketInsightsTab.kt`):** Monthly revenue hero card, Orders / Plants sold / Avg rating / Fulfilment KPIs, 6-month trend bars, crop revenue mix, pending online vs. nursery-collection money, stock-vs-demand alerts, and smart listing tips.
- **Order & Request Fulfilment (`OrdersMainScreen.kt`, `OrderDetailAndChatScreen.kt`, `PlantRequestDetailScreen.kt`):** Full lifecycle transitions (`Requested → Confirmed → Packed → Dispatched → Ready → Delivered`), mandatory decline/cancel reasons, `"Cash collected"` switch for pay-at-nursery handovers, photo-enabled `ThreadChatScreen`, Receipt & Invoice PDFs, and Plant Request progress photo timelines.
- **QR Center (`QrCenterScreen.kt`, `PrintAndShareHelper.kt`):** 3-tab generator (`Nursery | Listings | Trays`) producing shareable QR cards and Android `PrintManager` PDF label sheets (`Small`, `Medium`, `A4`).

---

## 12. Nursery Tools Hub, Horticulture Soil Lab, Modular P2 Workbook & On-Device AI

- **Horticulture Soil & Fertigation Lab ([`NurserySoilTools.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurserySoilTools.kt)):** Record cocopeat/soil pH, EC (`dS/m`), NPK, organic carbon %, and porosity %; extract lab reports via OpenRouter Vision (`/agronomy/soil-tests/extract-report`); match ICAR crop suitability; and generate branded Tray & Field Fertigation PDFs (`/agronomy/fertigation/pdf`).
- **Seasonal Forecast, Irrigation & Safe Exports ([`NurseryExtraTools.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryExtraTools.kt)):**
  - `DemandForecastSheet` with **`All | Kharif | Rabi | Zaid`** season filters and sow-tray (`50/tray`) recommendations.
  - `IrrigationPlannerSheet` with daily clock-time pills (`computeScheduleTimes`), `L/cycle` & `L/day` drip volume (`computeWaterLitersPerCycle`), and weather-aware 1-tap suggestions.
  - `ReportsExportSheet` exporting **all 7 UTF-8 BOM CSVs** (`batches`, `spaces`, `seeds`, `orders`, `plant-requests`, `listings`, `issues`) plus a **Complete 7-CSV `.zip` Bundle**, protected by `NurseryBackendService.escapeCsvCell` (`=`, `+`, `-`, `@`, `\t`, `\r`, `\n`), alongside branded **`nursery-summary.pdf`** and **`carbon-estimate.pdf`** downloads.
- **Modular P2 Operational Sheets ([`ui/nursery/tools/`](./app/src/main/java/com/krishinest_ai/ui/nursery/tools)):**
  - [`DailyChecklistAndLogsSheet.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/tools/DailyChecklistAndLogsSheet.kt): 4-tab SQLite workbook — **Daily Checklist & Local Reminders**, **Spray & Fertigation Log**, **Per-Batch Cost & Profit Calculator** (`computeBatchEconomics`), and **Dated Batch Photo Journal** with side-by-side date comparison.
  - [`SeedCatalogAndCsvSheet.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/tools/SeedCatalogAndCsvSheet.kt): ICAR hybrid reference catalog, seed grading & inspection notes, and **100-row Seed CSV** template & parser (`parseSeedCsvRows`).
  - [`SmartFieldIntelligenceSheet.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/tools/SmartFieldIntelligenceSheet.kt): **On-device offline HSV leaf stress/chlorosis classifier** (`ondevice-hsv-v1.1`, `<80ms`, auto-fallback to Cloud Vision when confidence `< 75%`), **offline lab report OCR text pre-filler** (`parseSoilReportText`) with editable verification fields, **tray cell seedling counter**, climate/stock-out **Smart Guardrail Alerts**, and a **human-approved multi-step AI Operational Plan** checklist.

---

## 13. Digital Twin Satellite Map & 3D Space Explorer

Implemented in [`NurseryMapDigitalTwin.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryMapDigitalTwin.kt) and [`Polyhouse3DViewer.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/batches/Polyhouse3DViewer.kt):
- **Compliant Disk-Cached Slippy Map (`NurserySlippyMapCanvas`):** Renders Esri `World_Imagery` + reference labels and OpenStreetMap (`z2–z20` with parent-tile upscaling), backed by an in-memory `LruCache` **plus a 7-day persistent disk tile cache** (`cacheDir/map_tiles/`), `User-Agent: KrishiNestAI-Android/1.1`, Photon place search, spherical polygon area math (`computeBoundaryAreaSqMeters`), and full visible provider attribution (`Tiles © Esri · © OpenStreetMap contributors · Search © Photon`).
- **Low-RAM-Guarded 3D Interior (`PolyhouseInteractive3DCard`):** Detects device memory class via `ActivityManager` (`isLowRamDevice` or `<= 3.6 GB` RAM); low-RAM phones default to a fast 2D schematic with an explicit `"Load Interactive 3D Space View"` button, while higher-RAM devices render the full interactive isometric 3D polyhouse (2-axis rotation, zoom, animated door, translucent cover, clickable batch beds).

---

## 14. RAG AI Assistant (Confetti Floating Chat & Action Mode)

1. **Home Confetti RAG Button & Pure Chat ([`RagAssistantChat.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/RagAssistantChat.kt)):** Icon-only emerald button with animated confetti sparkles (`RagConfettiFloatingIconButton`) on **both** Nursery Home and Farmer Home; opens `RagChatOnlyScreenDialog` for focused Q&A grounded strictly in live account records + ICAR/TNAU/NHB/FAO knowledge base citations (`POST /api/v1/nursery-assistant`).
2. **Voice & Action Assistant ([`NurseryToolSheets.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryToolSheets.kt)):** Full tool sheet supporting 5 languages (`en`, `te`, `hi`, `ta`, `kn`), speech recognition, spoken MP3/TTS replies, and human-confirmed record mutations (`POST /api/v1/nursery-assistant/prepare-action`).

---

## 15. Nursery Profile, Supabase Uploads, Verification & WhatsApp Sharing

- **Compressed 3-Step Supabase Uploads (`NurseryShell.kt`, `NurseryProfileScreen.kt`):** Gallery photos and image verification documents are downscaled/compressed via `compressImageToMax1600Jpeg` (`max 1600px`, JPEG `88%`) on `Dispatchers.IO` before executing the 3-step signed Supabase upload (`/files/upload-sessions` -> `PUT` -> `/complete` -> `PATCH /users/me`).
- **Verification Card:** Presets + custom document naming, `"Uploading to Supabase…"` progress state, signed URL viewer (`GET /files/{id}/download-url`), and per-document `Uploaded` toggle.
- **WhatsApp-First Sharing ([`WhatsAppShareHelper.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/tools/WhatsAppShareHelper.kt)):** One-tap sharing of public nursery links, seedling listings, and verified plant passports directly to WhatsApp (`com.whatsapp` / `com.whatsapp.w4b`) with system chooser fallback.

---

## 16. Farmer Role Architecture & Complete 5-Tab Experience

Implemented in [`ui/farmer/`](./app/src/main/java/com/krishinest_ai/ui/farmer) and [`FarmerBackendService.kt`](./app/src/main/java/com/krishinest_ai/backend/FarmerBackendService.kt):

| Tab | File | Implemented Capabilities |
| :--- | :--- | :--- |
| **Home** | [`FarmerHomeAndMarket.kt`](./app/src/main/java/com/krishinest_ai/ui/farmer/FarmerHomeAndMarket.kt) | Field-localized Open-Meteo weather strip, 2×2 KPIs (`Mapped fields`, `Active crops`, `Open orders`, `Wishlist`), quick pills (`Scan QR`, `Plant Scan`, `Schemes`, `Assistant`), active orders preview, and bottom-right Confetti RAG AI button |
| **Market** | [`FarmerHomeAndMarket.kt`](./app/src/main/java/com/krishinest_ai/ui/farmer/FarmerHomeAndMarket.kt) | `Seedlings | Nurseries | Wishlist` tabs; search + `Verified`, `Delivery`, and `Best match / Price ↑ / Stock ↓ / Top rated` filters; seedling checkout; **Public Nursery Storefront** sheet with WhatsApp share & active listings; Custom Plant Pre-Requests; and crop restock Wishlist alerts (`/farmer/wishlist`) |
| **Requests** | [`FarmerRequestsAndLands.kt`](./app/src/main/java/com/krishinest_ai/ui/farmer/FarmerRequestsAndLands.kt) | `Orders | Requests` tabs; 6-step fulfilment timeline; **`FLAG_SECURE` Demo Payment Gateway** supporting **`UPI MPIN`**, **`Net Banking`**, and **`Card`** (`/payments/start` + `/authorize`); switch to Pay at Nursery; cancel with reason; **Receipt PDF & Invoice PDF** downloads; 1–5★ nursery reviews; and photo-enabled `ThreadChatScreen` |
| **Lands** | [`FarmerRequestsAndLands.kt`](./app/src/main/java/com/krishinest_ai/ui/farmer/FarmerRequestsAndLands.kt) | `Fields Map | Crops` tabs; **Live GPS Boundary Walk** (`LocationManager` corner capture + runtime permission) & manual satellite corner tapping with geodesic area ($\text{m}^2$ & acres), water source chips, and soil notes (`/farmer/fields`); Plot & Crop creation (`/farmer/plots`, `/farmer/crops`); **Farmer Crop CSV Template & Import** (`parseFarmerCropCsvRows`); and plant **Survival & Timeline** logging (`/farmer/crops/{id}/timeline`) |
| **Profile** | [`FarmerProfileTab.kt`](./app/src/main/java/com/krishinest_ai/ui/farmer/FarmerProfileTab.kt) | **`PassportTrustSheet`** (`GET /passports/{token}/verify` with SHA-256 chain & revocation badge + WhatsApp share), AI Plant Scan, Schemes evaluator, 5-language picker, dark mode, biometric App Lock, Change Email/Password, **Privacy / Data JSON Export / Delete Account**, and Logout |

---

## 17. FCM Push Notifications, App Links, Launcher Shortcuts & Home Widget

- **Push Service ([`KrishiNestMessagingService.kt`](./app/src/main/java/com/krishinest_ai/notifications/KrishiNestMessagingService.kt)):** Registers the device FCM token on sign-in and token rotation (`POST /api/v1/notifications/devices` using deterministic 32-char SHA-256 device IDs) and unregisters on sign-out (`DELETE /api/v1/notifications/devices/{device_id}`). Respects master and per-category (`Orders`, `Messages`, `Low stock`, `Alerts`) toggles in `SessionStore`.
- **Notification Channels ([`NotificationChannels.kt`](./app/src/main/java/com/krishinest_ai/notifications/NotificationChannels.kt)):** Creates `krishinest_orders`, `krishinest_messages`, `krishinest_stock_alerts`, and `krishinest_verification`.
- **Deep Links & App Links ([`DeepLinkRouter.kt`](./app/src/main/java/com/krishinest_ai/notifications/DeepLinkRouter.kt)):** Handles `https://krishinest.ai/nurseries/{id}`, `/passport/{token}`, `/verify`, and `krishinest://order/{id}`, `krishinest://request/{id}`, `krishinest://seeds`, routing both cold starts and `singleTop` `onNewIntent` wakes straight to the target Nursery or Farmer screen.
- **Launcher Shortcuts & Home Widget:** Long-press icon shortcuts ([`res/xml/shortcuts.xml`](./app/src/main/res/xml/shortcuts.xml): `Scan QR`, `+ Batch`, `Orders`) and [`KrishiNestWidgetProvider.kt`](./app/src/main/java/com/krishinest_ai/widget/KrishiNestWidgetProvider.kt) showing live order count, low-stock/wishlist count, and Open-Meteo weather tips on the Android home screen.

---

## 18. Indexed SQLite Database, 10-Type Offline Queue & 409 Conflict Resolution

- **Single Local Source of Truth ([`KrishiNestSqliteDb.kt`](./app/src/main/java/com/krishinest_ai/data/local/KrishiNestSqliteDb.kt)):** `krishinest_local.db` maintains **14 indexed tables**:
  1. Core cached domain entities: `batches`, `sheds`, `seeds`, `orders`, `listings`, `requests`, `issues`, `alerts`
  2. Offline sync engine: `queued_mutations`, `sync_meta`
  3. Local operational ledgers: `daily_checklists`, `spray_fertigation_logs`, `batch_cost_ledgers`, `batch_photo_journal`
- **10 Queued Offline Mutation Kinds:** `create_batch`, `update_batch`, `create_shed`, `update_shed`, `create_seed`, `update_seed`, `stock_update`, `create_issue`, `order_status`, and `qr_scan`. Automatically migrates any legacy `SharedPreferences` queue on first boot.
- **Interactive `409` Conflict Resolution ([`ConflictResolutionDialog.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/ConflictResolutionDialog.kt)):** When a queued edit hits an HTTP `409` revision conflict on sync, it transitions to `status = "conflict_409"` and prompts the owner to choose **`Keep Mine`** (aligns with latest server revision and re-applies local values) or **`Use Server`** (discards queued mutation and refreshes latest server state).

---

## 19. Bundled FastAPI Backend (`backend-server/`) & Mobile REST Reference

In addition to all core `/api/v1` modules (`auth`, `users`, `files`, `nursery`, `farmer`, `marketplace`, `passports`, `quality`, `plant-scan`, `assistant`, `notifications`, `agronomy`, `ml`, `enterprise`), `backend-server/` includes mobile-specific endpoints:

| Endpoint | Purpose |
| :--- | :--- |
| `GET /health/live` & `GET /health/ready` | Container health probes and Firebase/Supabase readiness check |
| `GET /api/v1/app/version` | Minimum supported version code, latest version, force-update flag, and feature kill-switches (`payments_enabled`, `polyhouse_3d_enabled`, `assistant_enabled`, `whatsapp_share_enabled`) |
| `GET /api/v1/nursery/{batches,sheds,seeds}?updated_since=<ISO>` | Delta sync filtering + cursor pagination (`X-Next-Cursor`, `X-Has-More`) |
| `POST /api/v1/nursery/batches/bulk-stock` | Atomic multi-batch plant count adjustment in a single request |
| `POST` / `DELETE /api/v1/notifications/devices/{device_id}` | Register and prune Android FCM push tokens |
| `GET /api/v1/users/me/export` | Full user profile & subcollection JSON data archive export |
| `DELETE /api/v1/users/me` | Permanent account deletion, active listing unpublish, push device wipe, and Firebase Auth removal |

---

## 20. Quality Assurance, Automated Unit/Contract Tests & GitHub Actions CI

- **JVM Unit & Contract Tests (`11 / 11` passing):**
  - [`NurseryDomainLogicTest.kt`](./app/src/test/java/com/krishinest_ai/NurseryDomainLogicTest.kt) (`4` tests): Formula-injection CSV escaping (`=`, `+`, `-`, `@`, `\t`, `\r`), multi-cycle irrigation clock formatting & midnight-overflow guard, drip water volume (`L/cycle`), and spherical field boundary area ($\text{m}^2$).
  - [`EnhancementFeaturesTest.kt`](./app/src/test/java/com/krishinest_ai/EnhancementFeaturesTest.kt) (`7` tests): UTF-8 BOM (`0xEF 0xBB 0xBF`) & `\n` formula escaping, FastAPI 32-hex SHA-256 FCM `device_id` contract, per-batch cost/price/profit margin math, 100-row Seed CSV parser & row-limit enforcement, Farmer Crop CSV parser, offline soil lab report regex extractor, and WhatsApp share URL builders.
- **Continuous Integration ([`.github/workflows/android-ci.yml`](./.github/workflows/android-ci.yml)):** Runs `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:assembleDebug` on every push/PR, and builds the Play Store App Bundle (`:app:bundleRelease`) on version tags/releases.

---

## 21. Setup, Local Development, Release Signing & Cloud Deployment

### 21.1 Local Development Setup
1. Configure server credentials in `KrishiNest-Ai_Apk/backend-server/.env` (Firebase Admin credentials, `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `OPENROUTER_API_KEY`).
2. Configure local Android endpoints in `KrishiNest-Ai_Apk/android.env` (git-ignored):
   ```properties
   API_BASE_URL=http://10.0.2.2:8001
   API_BASE_URL_DEVICE=http://<YOUR_PC_LAN_IP>:8001
   FIREBASE_PROJECT_ID=krishinest-ai
   ```
3. Place your Firebase Android config at `KrishiNest-Ai_Apk/app/google-services.json` (`com.krishinest.ai`, git-ignored).
4. Start the bundled FastAPI server from `KrishiNest-Ai_Apk/backend-server`:
   ```powershell
   python -m uvicorn app.main:app --host 0.0.0.0 --port 8001
   ```

### 21.2 Run Tests & Build Debug APK
From `KrishiNest-Ai_Apk` (PowerShell):
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest --console=plain
.\gradlew.bat :app:assembleDebug --console=plain
```
Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

### 21.3 Signed Release App Bundle (`.aab`) & Cloud Backend Deployment
1. **Deploy FastAPI over HTTPS:** Deploy [`backend-server/Dockerfile`](./backend-server/Dockerfile) to Google Cloud Run, Render ([`render.yaml`](./backend-server/render.yaml)), or a reverse-proxied VPS (e.g., `https://api.krishinest.ai`).
2. **Configure Release Signing (`keystore.properties`, git-ignored):**
   ```properties
   storeFile=release-upload-key.jks
   storePassword=<YOUR_STORE_PASSWORD>
   keyAlias=krishinest-upload
   keyPassword=<YOUR_KEY_PASSWORD>
   ```
3. **Build Signed `.aab` Pointed at Production HTTPS:**
   ```powershell
   .\gradlew.bat :app:bundleRelease -PapiBaseUrl="https://api.krishinest.ai" --console=plain
   ```
   Release bundle output: `app/build/outputs/bundle/release/app-release.aab`.

---

## 22. External Production Go-Live Checklist

All mobile and backend code items are implemented; complete these external environment steps when publishing to Google Play:

- [ ] **Deploy Production HTTPS API:** Host `backend-server/` (or unified `Backend/`) behind an HTTPS domain so phones work on mobile data with the development PC turned off.
- [ ] **Host `/.well-known/assetlinks.json`:** Publish your Play App Signing SHA-256 fingerprint on `https://krishinest.ai/.well-known/assetlinks.json` so Android App Links (`autoVerify="true"`) verify automatically on install.
- [ ] **Upload Keystore & Play Console Forms:** Generate your upload `.jks`, build `app-release.aab` with `-PapiBaseUrl="https://..."`, attach your public Privacy Policy URL, and submit the Play Data Safety declaration matching `AccountPrivacyAndDeleteSheet`.
- [ ] **Map Tile Volume Check:** If daily active map users grow beyond public OSM / Photon fair-use limits, point map tiles and place search to a keyed provider (MapTiler / self-hosted Photon).
