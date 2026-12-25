# 🔥 Firebase Setup Guide for DealBlink Project

This guide will walk you through setting up Firebase for both DealBlink apps.

## 📋 Prerequisites

- Google account
- Android Studio
- Firebase CLI (optional, for deploying rules)

## 🚀 Step-by-Step Setup

### 1. Create Firebase Project

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Click **"Create a project"**
3. Enter project name: `dealblink-project` (or your preferred name)
4. Enable Google Analytics (recommended)
5. Choose or create a Google Analytics account
6. Click **"Create project"**

### 2. Add Android Apps to Firebase Project

#### Add Business App (DealBlink Pro Manager)

1. In Firebase Console, click **"Add app"** → **Android**
2. Enter package name: `com.dealblink.business`
3. Enter app nickname: `DealBlink Pro Manager`
4. Enter SHA-1 fingerprint (optional for now):
   ```bash
   # Get SHA-1 fingerprint
   keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
   ```
5. Click **"Register app"**
6. Download the `google-services.json` file
7. Place it in: `app/dealblink-business/google-services.json`

#### Add Customer App (DealBlink)

1. In Firebase Console, click **"Add app"** → **Android**
2. Enter package name: `com.dealblink.customer`
3. Enter app nickname: `DealBlink Customer`
4. Enter SHA-1 fingerprint (same as above)
5. Click **"Register app"**
6. Download the `google-services.json` file
7. Place it in: `app/dealblink-customer/google-services.json`

### 3. Enable Firebase Services

#### Authentication Setup

1. In Firebase Console, go to **Authentication** → **Sign-in method**
2. Enable **Email/Password** authentication
3. Optionally enable other providers (Google, Facebook, etc.)

#### Firestore Database Setup

1. Go to **Firestore Database**
2. Click **"Create database"**
3. Choose **"Start in test mode"** (for development)
4. Select a location (choose closest to your users)
5. Click **"Done"**

#### Storage Setup

1. Go to **Storage**
2. Click **"Get started"**
3. Choose **"Start in test mode"** (for development)
4. Select same location as Firestore
5. Click **"Done"**

### 4. Deploy Firestore Security Rules

1. Install Firebase CLI:
   ```bash
   npm install -g firebase-tools
   ```

2. Login to Firebase:
   ```bash
   firebase login
   ```

3. Initialize Firebase in your project:
   ```bash
   firebase init firestore
   ```

4. Deploy the security rules:
   ```bash
   firebase deploy --only firestore:rules
   ```

### 5. Configure Firebase Indexes

For better query performance, create these indexes in Firestore:

1. Go to **Firestore Database** → **Indexes**
2. Click **"Create Index"**
3. Add these composite indexes:

#### For Shops Collection:
- Collection: `shops`
- Fields: `category` (Ascending), `isActive` (Ascending)

#### For Products Collection:
- Collection: `products`
- Fields: `shopId` (Ascending), `isAvailable` (Ascending)

#### For Offers Collection:
- Collection: `offers`
- Fields: `shopId` (Ascending), `isActive` (Ascending)

#### For Events Collection:
- Collection: `events`
- Fields: `shopId` (Ascending), `isActive` (Ascending)

#### For Bookmarks Collection:
- Collection: `bookmarks`
- Fields: `customerId` (Ascending), `bookmarkType` (Ascending)

### 6. Test Firebase Connection

1. Build and run both apps
2. Try creating accounts in both apps
3. Check Firebase Console → Authentication to see registered users
4. Check Firestore Database to see created documents

## 🔧 Configuration Files

### Project Structure After Setup:
```
DealBlink Project/
├── app/
│   ├── dealblink-business/
│   │   └── google-services.json    # Business app config
│   └── dealblink-customer/
│       └── google-services.json    # Customer app config
├── firestore.rules                 # Security rules
└── firebase.json                   # Firebase CLI config (auto-generated)
```

### Important Notes:

1. **Same Firebase Project**: Both apps use the same Firebase project but different app registrations
2. **Shared Data**: Both apps can access the same Firestore collections
3. **Security Rules**: Control access based on user type (business vs customer)
4. **Package Names**: Must match exactly in Firebase Console and Android manifests

## 🚨 Common Issues & Solutions

### Issue: "google-services.json not found"
**Solution**: Make sure the file is in the correct location:
- Business app: `app/dealblink-business/google-services.json`
- Customer app: `app/dealblink-customer/google-services.json`

### Issue: "FirebaseApp not initialized"
**Solution**: Ensure you have the Google Services plugin in your build.gradle files

### Issue: "Permission denied" in Firestore
**Solution**: Check your Firestore security rules and ensure they're deployed

### Issue: "Authentication failed"
**Solution**: Verify that Email/Password authentication is enabled in Firebase Console

## 📱 Testing the Setup

1. **Business App Test**:
   - Register a business account
   - Create a shop profile
   - Add products and offers

2. **Customer App Test**:
   - Register a customer account
   - Browse shops and products
   - Bookmark items

3. **Cross-App Test**:
   - Data created in business app should appear in customer app
   - Users should be properly isolated by type

## 🔐 Security Best Practices

1. **Never commit real google-services.json files** to public repositories
2. **Use different Firebase projects** for development and production
3. **Regularly review Firestore security rules**
4. **Enable App Check** for production apps
5. **Monitor Firebase usage** and set up billing alerts

## 📞 Support

If you encounter issues:
1. Check Firebase Console for error logs
2. Verify package names match exactly
3. Ensure all services are enabled
4. Check network connectivity
5. Review Firebase documentation

---

**Next Steps**: After completing this setup, you can start developing and testing your DealBlink apps!
