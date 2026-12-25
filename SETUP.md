# 📘 SETUP.md  
### DealBlink – Development Environment Setup (Windows)

This document explains how to set up a **Windows 10/11 system** for DealBlink (Customer App) and DealBlink Business Partner (Business App).  
⚠️ Use the **exact versions** listed below → mixing versions often causes Gradle / Kotlin / Compose issues.

**Important**: These versions are tested for compatibility. Kotlin 1.9.25 is required for Compose Compiler 1.5.15.

---

## 🔧 1. System Requirements
- **OS:** Windows 10 (64-bit) or Windows 11  
- **RAM:** 8 GB minimum (16 GB recommended)  
- **Disk Space:** 10 GB free for SDKs/builds  
- **Internet:** Required for Firebase & Maps API  

---

## 📦 2. Required Software Versions
| Component                  | Version        |
|----------------------------|----------------|
| **Android Studio**         | Ladybug (2025.1.1 Stable) |
| **Gradle Wrapper**         | 8.7            |
| **Android Gradle Plugin**  | 8.5.2          |
| **Kotlin**                 | 1.9.25         |
| **JDK**                    | 17             |
| **Jetpack Compose Compiler** | 1.5.15        |
| **Jetpack Compose BOM**    | 2025.01.00     |
| **Firebase BOM**           | 33.5.1         |
| **Min SDK**                | 24             |
| **Target/Compile SDK**     | 34             |

---

## 📥 3. Installation Steps (Windows)

### Step 1: Install Android Studio
- Download [Android Studio Ladybug](https://developer.android.com/studio).  
- During setup → install **Android SDK 34** and **Android SDK Platform Tools**.  
- Verify in Studio: `Help → About` → should show **2025.1.1**.  

---

### Step 2: Install JDK 17
- Download **Temurin JDK 17 (x64 MSI)** from [Adoptium](https://adoptium.net/temurin/releases/).  
- Install to `C:\Program Files\Eclipse Adoptium\jdk-17`.  
- Set **JAVA_HOME**:  
  1. Open `Edit System Environment Variables`.  
  2. Add `JAVA_HOME = C:\Program Files\Eclipse Adoptium\jdk-17`.  
  3. Add `%JAVA_HOME%\bin` to `Path`.  
- Verify in PowerShell:  
  ```powershell
  java -version
  ```
  Should show `openjdk version "17.x.x"`

---

### Step 3: Configure Android Studio
1. **Open Android Studio** → `File → Settings` (or `Ctrl+Alt+S`)
2. **Set JDK Path**:  
   - `Build, Execution, Deployment → Build Tools → Gradle`  
   - Set `Gradle JDK` to `17`
3. **Update SDK Tools**:  
   - `Tools → SDK Manager → SDK Tools`  
   - Install: `Android SDK Build-Tools 34.0.0`, `Android Emulator`, `Android SDK Platform-Tools`

---

### Step 4: Clone & Setup Project
```powershell
# Clone repository
git clone <your-repo-url>
cd "DealBlink Project 2"

# Update Gradle Wrapper to version 8.7
gradle wrapper --gradle-version 8.7
```

---

### Step 5: Update Project Configuration
Update these files with the exact versions:

#### `build.gradle` (root level):
```gradle
plugins {
    id 'com.android.application' version '8.5.2' apply false
    id 'com.android.library' version '8.5.2' apply false
    id 'org.jetbrains.kotlin.android' version '1.9.25' apply false
    id 'com.google.devtools.ksp' version '1.9.25-1.0.20' apply false
    id 'com.google.gms.google-services' version '4.4.0' apply false
    id 'com.google.firebase.crashlytics' version '2.9.9' apply false
    id 'com.google.dagger.hilt.android' version '2.48' apply false
}
```

#### `gradle/wrapper/gradle-wrapper.properties`:
```properties
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-8.7-bin.zip
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
```

#### Update Compose BOM in all `build.gradle` files:
```gradle
implementation 'androidx.compose:compose-bom:2025.01.00'
```

#### Update Compose Compiler version:
```gradle
composeOptions {
    kotlinCompilerExtensionVersion '1.5.15'
}
```

#### Update Firebase BOM:
```gradle
implementation 'com.google.firebase:firebase-bom:33.5.1'
```

---

### Step 6: Firebase Setup
1. **Install Firebase CLI** (optional):
   ```powershell
   npm install -g firebase-tools
   ```

2. **Configure Firebase** (see `FIREBASE_SETUP.md` for detailed steps):
   - Create Firebase project
   - Download `google-services.json` for both apps
   - Place files in:
     - `app/dealblink-customer/google-services.json`
     - `app/dealblink-business/google-services.json`

---

### Step 7: Build & Test
```powershell
# Clean and build project
./gradlew clean
./gradlew build

# Run customer app
./gradlew :app:dealblink-customer:installDebug

# Run business app  
./gradlew :app:dealblink-business:installDebug
```

---

## 🔧 4. IDE Configuration

### Android Studio Settings:
- **Code Style**: `File → Settings → Editor → Code Style → Kotlin` → Set scheme to "Project"
- **Auto Import**: `Editor → General → Auto Import` → Enable "Add unambiguous imports on the fly"
- **Build Tools**: `Build, Execution, Deployment → Build Tools → Gradle` → Use Gradle from wrapper

### Recommended Plugins:
- Kotlin
- Android Material Design Icon Generator
- JSON to Kotlin Class
- GitToolBox

---

## 🚨 5. Common Issues & Solutions

### Issue: "Gradle sync failed"
**Solutions:**
- Check JDK version: `java -version` should show 17
- Clear Gradle cache: `./gradlew clean`
- Delete `.gradle` folder in user directory
- Restart Android Studio

### Issue: "Kotlin version mismatch"
**Solution:** Ensure all Kotlin versions are `1.9.24` across all `build.gradle` files

### Issue: "Compose compiler version mismatch"
**Solution:** Update `kotlinCompilerExtensionVersion` to `1.5.15` in all modules

### Issue: "Firebase not initialized"
**Solution:** 
- Verify `google-services.json` files are in correct locations
- Check Firebase project configuration
- Ensure Google Services plugin is applied

### Issue: "Build fails with memory errors"
**Solution:** Increase heap size in `gradle.properties`:
```properties
org.gradle.jvmargs=-Xmx4096m -Dfile.encoding=UTF-8
```

---

## 📱 6. Project Structure
```
DealBlink Project 2/
├── app/
│   ├── dealblink-customer/     # Customer app
│   └── dealblink-business/     # Business app
├── shared/
│   ├── core/                   # Shared business logic
│   ├── firebase/              # Firebase services
│   └── ui/                    # Shared UI components
├── build.gradle               # Root build configuration
├── settings.gradle            # Project settings
└── gradle.properties          # Gradle properties
```

---

## ✅ 7. Verification Checklist

Before starting development, verify:

- [ ] Android Studio 2025.1.1 installed
- [ ] JDK 17 configured and set as JAVA_HOME
- [ ] Gradle 8.7 wrapper updated
- [ ] Android SDK 34 installed
- [ ] Firebase project created and configured
- [ ] Both `google-services.json` files in place
- [ ] Project builds successfully (`./gradlew build`)
- [ ] Both apps install and run on device/emulator

---

## 🚀 8. Next Steps

1. **Review Firebase Setup**: See `FIREBASE_SETUP.md` for detailed Firebase configuration
2. **Set up Git**: Configure your Git credentials and create initial commit
3. **Configure Emulator**: Set up Android Virtual Device (AVD) for testing
4. **Start Development**: Begin with the shared modules, then move to app-specific features

---

## 📞 9. Support & Resources

- **Android Studio**: [Official Documentation](https://developer.android.com/studio)
- **Jetpack Compose**: [Compose Documentation](https://developer.android.com/jetpack/compose)
- **Firebase**: [Firebase Documentation](https://firebase.google.com/docs)
- **Kotlin**: [Kotlin Documentation](https://kotlinlang.org/docs/)

---

**⚠️ Important**: Always use the exact versions specified in this document. Mixing versions can cause build failures and compatibility issues.

**Next**: Proceed to `FIREBASE_SETUP.md` for Firebase configuration details.
