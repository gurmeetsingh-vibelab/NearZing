# NearZing — Hyperlocal Deals & Partner Suite

**NearZing** (*"Live local deals, just around the corner"*) is a two-sided Android application suite (Jetpack Compose + Material 3 + Firebase) connecting nearby local shops, malls, restaurants, and service providers with walk-in shoppers discovering real-time offers, flash sales, and discounted in-store events.

## Applications

1. **NearZing** (`:app:dealblink-customer` — Customer Discovery App):
   - Guest-friendly hyperlocal discovery with GPS (Approximate or Precise) and manual browsing area picker
   - Live **Flash Sales** with real-time ticking countdowns, proximity-aware Explore Deals feed, category/radius/sort filters, and interactive Map with shop preview cards
   - Cached instant search across shops, deals, products, and events with recent searches
   - Rich Shop Detail view with 7-day weekly hours, open/closed status, swipeable image galleries, Call/WhatsApp/Directions/Share intents, and Saved Shops & Saved Deals tabs
   - Play Store-compliant Profile with System/Light/Dark appearance, Edit Profile, legal/support links, and re-authenticated in-app account deletion

2. **NearZing Partner** (`:app:dealblink-business` — Business Partner App):
   - Merchant onboarding & shop profile management with interactive Map GPS pin picker, structured address sync, per-day Material 3 time pickers, cropped logo & banner uploads with progress, and quick Temporarily Closed toggle
   - Dashboard with verification status banner, live KPIs (active offers, flash sales, scheduled/paused/expired promotions, product catalog), and Quick Create shortcuts
   - Unified Promotions manager for **Offers**, **exact-time Flash Sales** (with duration presets), and **Discounted In-Store Events** (`SPECIAL_EVENT`), plus real-time Pause/Resume/Edit/Delete
   - Product catalog management with decimal pricing, MRP/discount validation, stock availability toggles, and direct "Promote Product" workflow
   - Play Store-compliant Partner Account settings with appearance controls, legal/support links, and re-authenticated account deletion

---

## Multi-Module Architecture

```text
NearZing/
├── app/
│   ├── dealblink-customer/   # NearZing customer discovery Android app
│   └── dealblink-business/   # NearZing Partner merchant Android app
├── shared/
│   ├── core/                 # Domain models, AppConfig, GeoUtils, CurrencyFormatter, Validators, Location/Geocoding/Places
│   ├── firebase/             # Hilt DI & Firestore/Auth/Storage repositories + offline cache settings
│   └── ui/                   # Unified NearZingTheme (Light/Dark), NearZingAsyncImage, high-contrast loaders, shimmer skeletons, badges, countdowns, dialogs
├── firestore.rules           # Production Firestore security rules
├── firestore.indexes.json    # Composite Firestore indexes
├── storage.rules             # Scoped Firebase Storage image rules
├── keystore.properties.example
└── PRODUCTION_LAUNCH.md      # Play Store launch, applicationId swap & API 36 checklist
```

### Technology Stack
- **Language & Build**: Kotlin `1.9.25`, Gradle `8.7`, AGP `8.6.1`, KSP `1.9.25-1.0.20`, JVM 17
- **UI**: Jetpack Compose (BOM `2025.01.00`), Material 3, Navigation Compose, Coil, Google Maps Compose
- **Architecture & DI**: MVVM + StateFlow + Repository Pattern + Dagger Hilt (`2.48`)
- **Backend**: Firebase BOM `33.5.1` (Auth, Firestore with 100 MB persistent local cache, Storage with client-side WebP optimization, Analytics, Crashlytics, App Check Play Integrity)
- **SDK Targets**: `minSdk 24`, `compileSdk 35`, `targetSdk 35` (see `PRODUCTION_LAUNCH.md` for Play Store 2026 `targetSdk 36` upgrade steps before submission)

---

## Local Setup

### 1. Prerequisites
- Android Studio Ladybug (2024.2+) or newer with JDK 17 / JBR 21
- Android SDK Platform 35 installed
- Firebase CLI (`npm install -g firebase-tools`) for deploying rules and indexes

### 2. Firebase & Google Maps Configuration
1. Place your Firebase Android configs in both app modules:
   - `app/dealblink-customer/google-services.json`
   - `app/dealblink-business/google-services.json`
2. Add your Android SDK path and Google Maps API key to gitignored `local.properties`:
   ```properties
   sdk.dir=C:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
   MAPS_API_KEY=your_restricted_google_maps_api_key
   ```
3. Deploy production Firestore rules, indexes, and Storage rules:
   ```bash
   firebase use <your-firebase-project-id>
   firebase deploy --only firestore:rules,firestore:indexes,storage
   ```

### 3. Build & Test Commands
Run unit tests across all 5 modules and assemble debug APKs:
```bash
./gradlew testDebugUnitTest assembleDebug
```

Build minified release App Bundles (requires `keystore.properties` copied from `keystore.properties.example`):
```bash
./gradlew :app:dealblink-customer:bundleRelease :app:dealblink-business:bundleRelease
```

---

## Production Launch & Play Store Checklist

See [`PRODUCTION_LAUNCH.md`](PRODUCTION_LAUNCH.md) for:
- The 2-step `applicationId` (`com.nearzing.customer` / `com.nearzing.business`) + `google-services.json` swap prior to Play Console upload
- Firebase rules, indexes, and App Check deployment
- Keystore signing, R8 shrinking, and Android 16 (API 36) Play Store 2026 upgrade steps
