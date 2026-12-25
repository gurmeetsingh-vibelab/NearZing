package com.dealblink.customer

import android.app.Application
import com.google.firebase.appcheck.FirebaseAppCheck
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class DealBlinkCustomerApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        AppCheckProviderInstaller.install(FirebaseAppCheck.getInstance())
    }
}
