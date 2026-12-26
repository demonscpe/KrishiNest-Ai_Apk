# Deploy KrishiNest AI Backend on Render (HTTPS)

This guide deploys [`backend-server/`](./) to **Render** so the Android APK works on mobile data even when your PC is switched off.

## Files Included
- [`../render.yaml`](../render.yaml) — 1-click Render Blueprint at the `KrishiNest-Ai_Apk` repo root (`rootDir: backend-server`, region `singapore`).
- [`./render.yaml`](./render.yaml) — same Blueprint if your Render service's Root Directory is set to `backend-server`.
- [`./Dockerfile`](./Dockerfile) — Python 3.12 container running `uvicorn app.main:app --host 0.0.0.0 --port ${PORT:-8080} --proxy-headers`.
- [`./.dockerignore`](./.dockerignore) — blocks `.env`, `firebase-sa.json`, and service-account JSONs from entering the image.
- [`./.env.render.example`](./.env.render.example) — exact copy-paste template matching `app/core/config.py`.

## Steps

1. **Push `KrishiNest-Ai_Apk` to GitHub**
   - Double-check `backend-server/.env`, `android.env`, `app/google-services.json`, and any `*.json` Firebase Admin keys are **not** committed (`.gitignore` excludes them).

2. **Create the Web Service on Render**
   - Go to Render Dashboard → **New → Blueprint** and select your `KrishiNest-Ai_Apk` repo (auto-detects `render.yaml`), **or** choose **New → Web Service** with:
     - **Root Directory:** `backend-server` (or `KrishiNest-Ai_Apk/backend-server` if deploying from the monorepo root)
     - **Runtime:** `Docker`
     - **Health Check Path:** `/health/live`




3. **Upload Firebase Admin Secret File**
   - Open your Render service → **Environment → Secret Files → Add Secret File**:
     - **Filename:** `firebase-sa.json` (mounted at `/etc/secrets/firebase-sa.json`)
     - **Contents:** paste the JSON from your Firebase service-account key file.

4. **Set Secret Environment Variables**
   - Copy values from [`./.env.render.example`](./.env.render.example) (or your local `.env`):
     - `FIREBASE_PROJECT_ID`
     - `FIREBASE_WEB_API_KEY`
     - `SUPABASE_URL`
     - `SUPABASE_SERVICE_ROLE_KEY`
     - `OPENROUTER_API_KEY`
     - `CORS_ORIGINS` (your web frontend HTTPS URL, if using web too)
   - `APP_ENV=production`, `ALLOW_PRODUCTION_WRITES=true`, `PAYMENT_MODE=demo`, `DEMO_PAYMENTS_ENABLED=true`, and `GOOGLE_APPLICATION_CREDENTIALS=/etc/secrets/firebase-sa.json` are already pre-filled by `render.yaml`.

5. **Verify Deployment**
   - Open `https://<your-service>.onrender.com/health/live` → `{"status":"alive"}`
   - Open `https://<your-service>.onrender.com/health/ready` → both `firebase` and `supabase_storage` should report `"configured"`.

6. **Connect the Android APK to Render**
   - **Debug testing (`KrishiNest-Ai_Apk/android.env`):**
     ```properties
     API_BASE_URL=https://<your-service>.onrender.com
     API_BASE_URL_DEVICE=https://<your-service>.onrender.com
     FIREBASE_PROJECT_ID=krishinest-ai
     ```
     *(You can also paste the HTTPS URL directly in the app under **Profile → Backend Server URL (Wi-Fi)** in debug builds.)*
   - **Release APK / Play Store `.aab`:**
     ```powershell
     $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
     .\gradlew.bat :app:bundleRelease -PapiBaseUrl="https://<your-service>.onrender.com" --console=plain
     ```

> **Note:** On Render's free tier, the service sleeps after ~15 minutes of inactivity and takes ~30–50 seconds to wake up on the first request.
