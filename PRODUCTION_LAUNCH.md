# NearZing — Production Launch & Play Store Readiness Checklist

This repository builds the **NearZing** two-sided hyperlocal discovery & merchant publishing suite backed by Firebase:

- `:app:dealblink-customer` — **NearZing** (Hyperlocal discovery app for nearby shoppers)
- `:app:dealblink-business` — **NearZing Partner** (Publishing app for local shops, malls, stores, and services)
- `:shared:core` — Domain models, `AppConfig`, `GeoUtils`, `CurrencyFormatter`, `Shop`/`Offer`/`Product` validators & helpers, location/geocoding/places services
- `:shared:firebase` — Auth, Shop, Offer, Product, Bookmark, Address, Event, and optimized WebP Image repositories
- `:shared:ui` — Unified `NearZingTheme` (`AppRole.CUSTOMER` / `AppRole.BUSINESS`), `NearZingAsyncImage`, high-contrast loading indicators, shimmer skeletons, live flash-sale countdown badges, status pills, empty/error/dialog components

---

## 1. Finalizing Play Store `applicationId` & Firebase Config (2-Step Pre-Upload Swap)

All user-facing brand names (`NearZing` / `NearZing Partner`), legal URLs (`https://nearzing.in/privacy`, `https://nearzing.in/terms`, `https://nearzing.in/delete-account`), and support email (`support@nearzing.in`) are already configured via `shared/core/src/main/java/com/dealblink/shared/core/config/AppConfig.kt` and both `strings.xml` files. Internal Kotlin packages (`com.dealblink.*`) do not need to change.

Currently `applicationId` stays synced with the existing Firebase project (`com.dealblink.customer` / `com.dealblink.business`) so local & CI builds work out of the box. **Before your first Play Console upload**, complete this 2-step swap:

1. **Update `applicationId` in both app modules**:
   - `app/dealblink-customer/build.gradle`: change `applicationId` to `"com.nearzing.customer"`
   - `app/dealblink-business/build.gradle`: change `applicationId` to `"com.nearzing.business"`
2. **Register new Android apps in Firebase Console & swap `google-services.json`**:
   - In Firebase Console, register `com.nearzing.customer` (NearZing) and `com.nearzing.business` (NearZing Partner) with your release SHA-1/SHA-256 fingerprints.
   - Replace `app/dealblink-customer/google-services.json` and `app/dealblink-business/google-services.json` with the newly downloaded files.
   - In Google Cloud Console, restrict your production Google Maps / Places API keys to `com.nearzing.customer` and `com.nearzing.business` + release SHA-1 fingerprints.
   - Replace `mipmap-*` launcher icons in both app modules with final NearZing artwork.

---

## 2. Canonical Product & Promotion Model

- `offers` is the canonical promotion collection supporting standard offers, bulk sales, clearance, seasonal sales, product deals, restaurant specials, **exact-time Flash Sales** (`FLASH_SALE`), and **discounted In-Store Events** (`SPECIAL_EVENT` with optional `discountPercentage` / `discountAmount`).
- Legacy `events` remains read-only in the customer discovery experience during migration. Migrate any useful legacy `events` documents into `offers` with `offerType = SPECIAL_EVENT` before removing legacy listeners in a future release.
- Product reviews/ratings remain disabled at launch (`FeatureConfig.IS_PRODUCT_RATING_ENABLED = false`) to match `firestore.rules` (admin-only writes on `ratings`).

---

## 3. Required Firebase Deployment

Confirm the target Firebase project first, then deploy updated security rules and composite indexes:

```bash
firebase use <production-project-id>
firebase deploy --only firestore:rules,firestore:indexes,storage
```

Key production rules & operational checks:
- **Shop Verification**: New shops are created with `verificationStatus = PENDING` and hidden from public customer queries until reviewed and promoted to `VERIFIED` via Admin SDK or Firebase Console. Never allow client writes to `verificationStatus`.
- **Composite Indexes**: Wait for all indexes in `firestore.indexes.json` (including `shops`, `products(category, available)`, `offers(active, endDate)`, `offers(shopId, active, endDate)`, `offers(offerType, active, endDate)`, `events(shopId, active)`, `bookmarks`, `addresses(userId, isDefault)`) to reach `Enabled` status before rollout.
- **Storage**: All uploads write WebP assets under `/users/{userId}/...` (< 2 MB, JPEG/PNG/WebP only; transparent WebP preserved for shop logos).
- **App Check**: Register release SHA-256 certificates with Play Integrity and enforce App Check on Firestore and Storage only after verifying internal test builds. Keep `firebase-appcheck-debug` limited to `debugImplementation`.

---

## 4. Google Maps & API Key Security

- Both apps read `MAPS_API_KEY` from gitignored `local.properties` or the `MAPS_API_KEY` environment variable.
- Rotate any key that previously appeared in git history before production launch.
- In Google Cloud Console, create separate dev and production keys restricted by exact Android package name + SHA-1 fingerprint, limited strictly to **Maps SDK for Android** and **Places API**.

---

## 5. Signing, R8 Shrinking & Release Bundles

1. Copy `keystore.properties.example` to gitignored `keystore.properties`, generate a dedicated upload keystore, and replace all placeholder values:
   ```properties
   storeFile=release/nearzing-upload.jks
   storePassword=<strong-password>
   keyAlias=nearzing-upload
   keyPassword=<strong-password>
   ```
   Back up the keystore and credentials in a secure password manager, and enroll both apps in **Play App Signing**.
2. Build signed release App Bundles:
   ```bash
   ./gradlew clean :app:dealblink-customer:bundleRelease :app:dealblink-business:bundleRelease
   ```
3. R8 code shrinking (`minifyEnabled true`), resource shrinking (`shrinkResources true`), and shared consumer rules (`shared/{core,firebase,ui}/consumer-rules.pro`) are enabled. Increment `versionCode` for every Play Console upload.

---

## 6. Play Store 2026 Compliance Checklist

### Android 16 (API 36) Target SDK Upgrade (Required for Play Store 2026 Uploads)
Google Play requires **targetSdk 36 (Android 16)** for new apps and updates submitted on or after **August 31, 2026**. The current stable build uses `compileSdk 35` / `targetSdk 35` on Gradle 8.7 / AGP 8.6.1. Before uploading to Play Console:
1. Upgrade Gradle wrapper (`gradle/wrapper/gradle-wrapper.properties`) to **Gradle 8.11.1+**.
2. Upgrade Android Gradle Plugin (`build.gradle`) from `8.6.1` to **AGP 8.9.1+** (and align Kotlin/KSP/Compose Compiler versions if needed).
3. Bump `compileSdk 36` across all 5 modules and `targetSdk 36` in `:app:dealblink-customer` and `:app:dealblink-business`.
4. Verify edge-to-edge layout and predictive back navigation on an Android 16 (API 36) emulator/device, then rebuild `bundleRelease`.

### Policy & Play Console Account Tasks
- **Public Legal Pages**: Host live HTTPS pages at `https://nearzing.in/privacy`, `https://nearzing.in/terms`, and `https://nearzing.in/delete-account` (matching `AppConfig.kt`), and enter them in both Play Console listings.
- **In-App Account Deletion**: Verified in both apps via `AuthRepository.reauthenticateAndDeleteAccount(password)` (re-authenticates before batched Firestore/Storage cleanup and Auth deletion so stale sessions never leave orphaned data).
- **Data Safety Form**: Declare email/name/phone (account management), approximate/precise foreground location (nearby shop discovery), uploaded business photos (merchant app), and Firebase Crashlytics/Analytics diagnostics.
- **Location Permission Rationale**: Both apps request foreground location only (supporting both Approximate `ACCESS_COARSE_LOCATION` and Precise `ACCESS_FINE_LOCATION`) with an in-app rationale and manual area picker fallback.
- **Store Listing Assets**: Complete Content Rating, Target Audience, Ads declaration (no ads), App Access instructions (provide a demo merchant account for Google Play reviewers), icons, feature graphics, and 6-slide screenshots for **NearZing** and **NearZing Partner**.

---

## 7. Pre-Launch QA Matrix

Test both minified release bundles in **both Light and Dark themes** on API 24, API 29, API 35/36, and at least one physical device:

- [ ] Loading spinners (`AppLoadingIndicator`, button spinners, pull-to-refresh) and shimmers are crisp and clearly visible in both Light and Dark themes.
- [ ] All form inputs, badges, chips, buttons, and cards have clear borders/contrast and zero awkward 2-line text wrapping.
- [ ] Guest can browse verified shops, flash sales, offers, products, search, and map without signing in, and can set a browsing area manually.
- [ ] Denying or granting Approximate-only location permission works cleanly without crashes.
- [ ] Customer search filters shops, deals, products, and events smoothly with no redundant network calls per keystroke.
- [ ] Saved Shops & Saved Deals tabs work with bookmark toggles, undo snackbar, and sign-in gating for guests.
- [ ] Directions, Call, WhatsApp, and Share intents handle missing apps/empty numbers safely.
- [ ] Merchant can register, pin GPS location with structured address sync, edit shop details, upload cropped logo/banner, and toggle `temporarilyClosed`.
- [ ] Merchant can create/edit/pause/resume/delete standard offers, exact-time Flash Sales (with countdowns), discounted In-Store Events, and decimal-priced products.
- [ ] Owner cannot edit another owner's shop, product, or promotion; `PENDING`/`REJECTED`/`SUSPENDED` shops never appear in customer discovery.
- [ ] In-app Account Deletion requires password re-authentication, cleans up bookmarks/addresses, deactivates owned shops/content, and returns cleanly to the start screen.
- [ ] Firebase budget alerts, Crashlytics alerts, and Firestore quota alerts are configured before rollout.
