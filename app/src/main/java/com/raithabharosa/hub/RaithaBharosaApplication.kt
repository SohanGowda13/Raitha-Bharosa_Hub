package com.raithabharosa.hub

import android.app.Application
import com.google.firebase.FirebaseApp
import com.raithabharosa.hub.data.AppContainer

class RaithaBharosaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { FirebaseApp.initializeApp(this) }
    }

    val container: AppContainer by lazy { AppContainer(this) }
}
