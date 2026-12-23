# KrishiNest AI Android APK — Enhancement Plan & Implementation Matrix

This document tracks the full enhancement specification across **Sections 1–12** (`P0` Release Blockers through `P3` Roadmap & UX Polish) and maps every implemented module directly to its source file in [`KrishiNest-Ai_Apk/`](./).

---

## Section 1 — P0: Release Blockers

| ID | Item | Status | Implemented Files |
| :--- | :--- | :--- | :--- |
| **1.1** | Cloud HTTPS deployment container & blueprint | **Ready to Deploy** | [`backend-server/Dockerfile`](./backend-server/Dockerfile), [`backend-server/render.yaml`](./backend-server/render.yaml), `-PapiBaseUrl=https://...` in [`app/build.gradle.kts`](./app/build.gradle.kts) |
| **1.2** | Lock down networking in release builds (`HTTPS`-only, no custom URL UI, `cleartextTrafficPermitted="false"`) | **Implemented** | [`app/src/main/res/xml/network_security_config.xml`](./app/src/main/res/xml/network_security_config.xml), [`app/src/debug/res/xml/network_security_config.xml`](./app/src/debug/res/xml/network_security_config.xml), [`BackendConfig.kt`](./app/src/main/java/com/krishinest_ai/backend/BackendConfig.kt), [`NurseryProfileScreen.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/profile/NurseryProfileScreen.kt) |
| **1.3** | Unified backend contract (`/marketplace/plant-requests`, `/notifications/devices` 32-hex device ID test) | **Implemented** | [`backend-server/api/v1/router.py`](./backend-server/api/v1/router.py), [`EnhancementFeaturesTest.kt`](./app/src/test/java/com/krishinest_ai/EnhancementFeaturesTest.kt) |
| **1.4** | Firebase Cloud Messaging (`firebase-messaging`), 4 Notification Channels, `POST/DELETE /notifications/devices`, `POST_NOTIFICATIONS`, tap deep links | **Implemented** | [`KrishiNestMessagingService.kt`](./app/src/main/java/com/krishinest_ai/notifications/KrishiNestMessagingService.kt), [`NotificationChannels.kt`](./app/src/main/java/com/krishinest_ai/notifications/NotificationChannels.kt), [`DeepLinkRouter.kt`](./app/src/main/java/com/krishinest_ai/notifications/DeepLinkRouter.kt), [`SessionViewModel.kt`](./app/src/main/java/com/krishinest_ai/ui/session/SessionViewModel.kt) |
| **1.5** | Secrets & repo hygiene (`.env`, `google-services.json`, `*.jks`, `*.keystore`, `keystore.properties`, `local.properties`) | **Implemented** | [`.gitignore`](./.gitignore) |
| **1.6** | Store readiness (R8/ProGuard rules, optional `keystore.properties` release signing, adaptive + monochrome icon, permission rationales, `.aab` CI) | **Implemented** | [`app/proguard-rules.pro`](./app/proguard-rules.pro), [`app/build.gradle.kts`](./app/build.gradle.kts), [`AccountPrivacyAndDeleteSheet.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/tools/AccountPrivacyAndDeleteSheet.kt), [`ic_launcher.xml`](./app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml) |
| **1.7** | Map & Photon provider terms (full attribution, `User-Agent`, 7-day disk tile cache) | **Implemented** | [`NurseryMapDigitalTwin.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryMapDigitalTwin.kt), [`NurseryBackendService.kt`](./app/src/main/java/com/krishinest_ai/backend/NurseryBackendService.kt) |

---

## Section 2 — P0/P1: Complete 5-Tab Farmer App

| ID | Item | Status | Implemented Files |
| :--- | :--- | :--- | :--- |
| **2.1** | Farmer Home (Open-Meteo weather, active crops, open orders, wishlist KPI, Scan QR, Plant Scan, Schemes, Confetti RAG chat) | **Implemented** | [`FarmerShell.kt`](./app/src/main/java/com/krishinest_ai/ui/farmer/FarmerShell.kt), [`FarmerHomeAndMarket.kt`](./app/src/main/java/com/krishinest_ai/ui/farmer/FarmerHomeAndMarket.kt) |
| **2.2** | Market (Verified & Delivery filters, Price/Stock/Rating sort, Wishlist alerts, Nursery Directory, Public Nursery storefront + WhatsApp share) | **Implemented** | [`FarmerHomeAndMarket.kt`](./app/src/main/java/com/krishinest_ai/ui/farmer/FarmerHomeAndMarket.kt) |
| **2.3** | Requests & Payments (6-step timeline, `FLAG_SECURE` Demo Payment Gateway with `UPI MPIN` / `Net Banking` / `Card`, switch to Pay at Nursery, Receipt & Invoice PDFs, Reviews, Photo Chat, Custom Pre-Requests) | **Implemented** | [`FarmerRequestsAndLands.kt`](./app/src/main/java/com/krishinest_ai/ui/farmer/FarmerRequestsAndLands.kt), [`FarmerBackendService.kt`](./app/src/main/java/com/krishinest_ai/backend/FarmerBackendService.kt) |
| **2.4** | My Lands (Live GPS boundary walk + manual satellite corners, geodesic area, water source, soil notes, Plots, Crops, Survival Timeline, Crop CSV Import) | **Implemented** | [`FarmerRequestsAndLands.kt`](./app/src/main/java/com/krishinest_ai/ui/farmer/FarmerRequestsAndLands.kt) |
| **2.5–2.6** | Farmer Tools & Profile (Passport Verify Trust Sheet, Plant Scan, Schemes, 5-language switcher, App Lock, Change Email/Password, Data Export & Account Deletion) | **Implemented** | [`FarmerProfileTab.kt`](./app/src/main/java/com/krishinest_ai/ui/farmer/FarmerProfileTab.kt) |

---

## Sections 3 & 4 — P1: Web Parity & Engineering Foundation

- **Account Settings (`3.1`):** In-app `/auth/change-email` & `/auth/change-password` in [`NurseryProfileScreen.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/profile/NurseryProfileScreen.kt) & [`FarmerProfileTab.kt`](./app/src/main/java/com/krishinest_ai/ui/farmer/FarmerProfileTab.kt).
- **Languages (`3.2`):** English, Telugu, Hindi, Tamil (`values-ta`), and Kannada (`values-kn`) synced with `PATCH /users/me`.
- **OkHttp Single-Flight Refresh & Pagination Headers (`3.3`, `3.9`, `4.2`, `4.8`):** [`BackendHttpClient.kt`](./app/src/main/java/com/krishinest_ai/backend/BackendHttpClient.kt) uses OkHttp `4.12.0`, single-flight `Mutex` `401` refresh + retry, `X-Request-ID`, `Idempotency-Key`, `X-Next-Cursor`/`X-Has-More`, `403` role auto-resync, and `429` rate-limit handling.
- **SQLite Local Single Source of Truth & 10-Type Offline Queue + 409 Conflict UI (`3.4`, `4.1`):** [`KrishiNestSqliteDb.kt`](./app/src/main/java/com/krishinest_ai/data/local/KrishiNestSqliteDb.kt), [`NurseryCacheStore.kt`](./app/src/main/java/com/krishinest_ai/data/NurseryCacheStore.kt), [`ConflictResolutionDialog.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/ConflictResolutionDialog.kt).
- **Seed Catalog, Grading & 100-Row CSV (`3.5`):** [`SeedCatalogAndCsvSheet.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/tools/SeedCatalogAndCsvSheet.kt).
- **Seasonal Demand Forecast (`3.7`) & 7 UTF-8 BOM CSVs + ZIP Bundle (`3.8`) & 1600px JPEG Compression (`3.10`):** [`NurseryExtraTools.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryExtraTools.kt), [`NurseryShell.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryShell.kt).
- **Modular Tool Split (`4.4`), Unit Tests (`4.6`) & GitHub Actions CI (`4.7`):** [`ui/nursery/tools/`](./app/src/main/java/com/krishinest_ai/ui/nursery/tools), [`NurseryDomainLogicTest.kt`](./app/src/test/java/com/krishinest_ai/NurseryDomainLogicTest.kt), [`EnhancementFeaturesTest.kt`](./app/src/test/java/com/krishinest_ai/EnhancementFeaturesTest.kt), [`.github/workflows/android-ci.yml`](./.github/workflows/android-ci.yml).

---

## Sections 5, 6, 7, 8 & 10 — P2 Product, Intelligence, Security, Backend & UX

- **App Links, Launcher Shortcuts & Home Widget (`5.1`, `5.2`):** [`AndroidManifest.xml`](./app/src/main/AndroidManifest.xml), [`res/xml/shortcuts.xml`](./app/src/main/res/xml/shortcuts.xml), [`KrishiNestWidgetProvider.kt`](./app/src/main/java/com/krishinest_ai/widget/KrishiNestWidgetProvider.kt).
- **WhatsApp-First Sharing (`5.3`):** [`WhatsAppShareHelper.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/tools/WhatsAppShareHelper.kt).
- **Daily Checklist, Spray/Fertigation Log, Per-Batch Cost/Profit & Photo Journal (`5.4`–`5.7`):** [`DailyChecklistAndLogsSheet.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/tools/DailyChecklistAndLogsSheet.kt).
- **Adaptive Tablet/Foldable NavigationRail (`5.9`) & Low-RAM 3D Guard (`10.4`):** [`NurseryShell.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/NurseryShell.kt), [`FarmerShell.kt`](./app/src/main/java/com/krishinest_ai/ui/farmer/FarmerShell.kt), [`Polyhouse3DViewer.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/batches/Polyhouse3DViewer.kt).
- **On-Device Offline Leaf Stress Triage, Offline Soil OCR Pre-filler, Tray Counter & Human-Approved Multi-Step Planner (`6.1`–`6.3`, `6.5`, `6.7`):** [`SmartFieldIntelligenceSheet.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/tools/SmartFieldIntelligenceSheet.kt).
- **Keystore AES-GCM Token Storage, Certificate Pinning, Biometric Step-Up, `FLAG_SECURE`, Root Warning & Account Deletion (`7.1`–`7.8`):** [`SessionStore.kt`](./app/src/main/java/com/krishinest_ai/data/SessionStore.kt), [`DeviceSecurityGuard.kt`](./app/src/main/java/com/krishinest_ai/security/DeviceSecurityGuard.kt), [`AccountPrivacyAndDeleteSheet.kt`](./app/src/main/java/com/krishinest_ai/ui/nursery/tools/AccountPrivacyAndDeleteSheet.kt).
- **Backend App Enhancements (`8.1`, `8.2`, `8.4`, `8.5`, `8.10`):** `GET /api/v1/app/version`, `?updated_since=` delta sync, `POST /api/v1/nursery/batches/bulk-stock`, `GET /api/v1/users/me/export`, and `DELETE /api/v1/users/me` in [`backend-server/`](./backend-server).
