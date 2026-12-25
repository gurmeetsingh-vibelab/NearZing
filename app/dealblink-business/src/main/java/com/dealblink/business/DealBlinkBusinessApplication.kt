package com.dealblink.business

import android.app.Application
import com.google.firebase.appcheck.FirebaseAppCheck
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class DealBlinkBusinessApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        AppCheckProviderInstaller.install(FirebaseAppCheck.getInstance())
    }
}
