# KRISHAK SATHI — Android App & Production Weather Reader

**Tagline:** *Growing Together, Digitally.*

KRISHAK SATHI is a native Kotlin + Jetpack Compose agricultural companion app for Indian farmers supporting **English**, **Bengali (বাংলা)**, and **Hindi (हिन्दी)** with a **Royal Emerald Green** Material 3 UI, offline-first **Room** storage, **Firebase Auth & Firestore** (`ai-studio-android-krishaks-f9a2a619-ec4e-4def-80a4-85ff2b225a77`), and an upgraded **MET Norway Locationforecast 2.0** Weather Reader.

> Preserves all existing modules: Marketplace, Nursery & Seeds, AI Crop Doctor, Agri Medicines, Farm Machinery, My Farm & Tea Garden Diary, Agri Experts, Community Forum, Government Schemes, and Agriculture Events & Photo Gallery.

---

## 1. Weather Reader Architecture (MET Norway Locationforecast 2.0)

### Provider & Attribution
- **Primary India Weather Provider:** MET Norway Locationforecast 2.0 (`https://api.met.no/weatherapi/locationforecast/2.0/compact?lat={lat}&lon={lon}`) via configurable `WEATHER_PROXY_URL` in `.env` / Secrets.
- **Required Attribution:** Displays clickable `"Weather forecast by MET Norway (CC BY 4.0)"` linking to `https://www.met.no/` and the license `https://creativecommons.org/licenses/by/4.0/`.
- **Separate Official IMD Link:** Dedicated portal button (`https://mausam.imd.gov.in/`) and separate official alerts card. Model forecasts from MET Norway are explicitly badged **`Model forecast`** and are never mislabeled as official IMD warnings.
- **Single Module Integration:** The Home screen Daily Companion card (`home_weather_banner`) and the full `WeatherScreen` share the same `WeatherRepository` and Room cache, refreshing on resume so saved location changes sync immediately.

### Polite API Usage, Caching & Reliability
- **Identifying User-Agent:** Sent from `BuildConfig.WEATHER_USER_AGENT` (`WEATHER_USER_AGENT` in `.env` / AI Studio Secrets).
- **Coordinate Precision & Validation:**
  - Non-finite (`NaN`, `Infinity`) and out-of-range (`lat ∉ [-90, 90]`, `lon ∉ [-180, 180]`) coordinates are rejected before hitting the network.
  - Coordinates are truncated/formatted to **<= 4 decimal places** (`WeatherCoordinateValidator`).
  - Device GPS coordinates are rounded to **2 decimal places** by default before caching or querying.
- **Single-Record Room Cache (`AppDatabase` v19 + `MIGRATION_18_19`):** Keyed uniquely per `(provider, coordinateKey)` with `expiresAtMillis`, `lastModifiedHeader`, `etagHeader`, and `retryAfterUntilMillis`.
- **Conditional HTTP & Throttling:**
  - Enforces upstream `Expires` headers AND a **3-hour minimum refresh interval** for India coordinates (`6..38°N`, `68..98°E`).
  - Sends `If-Modified-Since` and `If-None-Match` (`ETag`) when revalidating expired cache and updates cache timestamps in place on **`HTTP 304 Not Modified`**.
  - **In-flight request coalescing** (`Mutex` + `Deferred`) prevents duplicate parallel network requests for the same coordinate key.
  - Honors **`HTTP 429` / `503` `Retry-After`** cooldown windows with zero retry storms.
- **Offline & Elapsed-Period Handling:**
  - Elapsed forecast periods (`periodEndMillis <= nowMillis`) are stripped both on live parse and when decoding cached responses hours later.
  - Missing upstream fields stay `null` and display **"Unavailable"** (localized across EN/BN/HI)—never fabricated as `0` or `0%`.
  - Shows previously cached forecasts with clear staleness labels offline, or a Retryable Unavailable state when cold offline.

### India Coverage, IST & Field-Work 24h Outlook
- **All 28 States & 8 Union Territories:** Manual city/district/PIN catalog starts with **Siliguri & North Bengal** and covers all Indian states and UTs. No location is fabricated when GPS permission is denied.
- **IST Timezone (`Asia/Kolkata`):** Converts UTC timestamps into IST dates and times (including UTC -> IST midnight rollover) and converts wind speeds from `m/s` to `km/h` (`m/s × 3.6`).
- **Period Fidelity:** Displays actual period lengths (`next 1h`, `next 6h`, `next 12h`) and prevents overlapping interval double-counting in daily and 24-hour precipitation totals.
- **Next-24h Field-Work View:** Shows rain + wind outlook periods over the next 24h with honest missing-data/staleness warnings and **disables field-work indicators** when data is stale (`STALE_CACHE`), incomplete (`MISSING_DATA`), or coarser than 6 hours (`TOO_COARSE`). Does not make universal "safe to spray" guarantees or output pesticide application instructions.

---

## 2. Environment Variables & Secrets

Do **not** commit real secrets or `local.properties`. Configure keys via the **AI Studio Secrets panel** (or local `.env` ignored by Git):

| Key | Purpose | Default / Example |
|---|---|---|
| `WEATHER_USER_AGENT` | Required identifying `User-Agent` for MET Norway requests | `KrishakSathi/1.0 (https://krishaksathi.app; sarkarsuman94473@gmail.com)` |
| `WEATHER_PROXY_URL` | Upstream weather base URL (direct MET Norway or your proxy `/api/weather`) | `https://api.met.no/` |
| `IMD_API_PROXY_URL` | Optional authorized IMD warning proxy endpoint | *(empty unless authorized)* |
| `IMD_API_KEY` | Optional authorized IMD API key (handled via proxy/Secrets) | *(empty unless authorized)* |

See `/.env.example` for the complete list of supported keys.

---

## 3. Firebase Firestore Setup & Security Rules

- **Named Firestore Database:** `ai-studio-android-krishaks-f9a2a619-ec4e-4def-80a4-85ff2b225a77`
- **Authentication:** Google Sign-In via Jetpack `CredentialManager` only (`signInAnonymously()` is disabled and prohibited).
- **Weather Reader Collections & Zero-Trust Rules (`/firestore.rules` & `/firebase-blueprint.json`):**
  - `users/{userId}/savedLocations/{locationId}`: Owner/Admin read & write, validated lat/lon bounds, immutable `createdAt`.
  - `users/{userId}/weatherHistory/{recordId}`: Owner create/read/delete, immutable (`update: if false`).
  - `weatherAlerts/{alertId}`: Signed-in read only; Admin-only create/update/delete (`WATCH | YELLOW | ORANGE | RED`).
  - `weather_cache/{cacheKey}`: Signed-in read only; Admin/server-only write for shared proxy cache.

---

## 4. Build & Verification Commands

### Build & Local Unit / Robolectric Tests (JVM)
```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest --tests "com.example.LocalizationCoverageTest" --tests "com.example.WeatherRadarAndForecastTest" --tests "com.example.WeatherReaderProductionTest"
```

### Firestore Security Rules Tests (Node + Firebase Emulator on port `8085`)
```bash
firebase emulators:start --only firestore --project krishak-sathi-forum-test
# In another shell:
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

---

## 5. Cost, Quotas & Attribution Compliance Note

- **MET Norway Locationforecast 2.0 (`CC BY 4.0`):** Free public weather data without an API key, strictly subject to [MET Norway Terms of Service](https://api.met.no/doc/TermsOfService): unique identifying `User-Agent`, `<= 4` decimal coordinate rounding, `If-Modified-Since` caching, and mandatory visible attribution.
- **Firebase & Optional Hosting:** Firestore reads/writes and optional proxy/Cloud Run hosting follow Firebase Spark (free quota) or Blaze (pay-as-you-go) limits.
- **IMD & Gemini AI:** Official IMD feeds require agency authorization/IP whitelisting; Gemini AI calls use your configured Firebase AI Logic / API billing quota.

---

## 6. GitHub Collaboration Workflow

1. Create a feature branch (e.g. `git checkout -b feat/weather-metno-production`) from `main`.
2. Ensure `.env`, `local.properties`, and keystore binaries are not staged (`git status`).
3. Run the Gradle test suite and `node --test firestore.test.js` before opening a Pull Request.
4. Keep `metadata.json`, `strings.xml`, and `firebase-blueprint.json` synchronized with any schema or app metadata updates.
