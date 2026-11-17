package com.example.armariovirtual

import android.app.Application
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.initialize

/** Inicializa o Firebase (e o App Check) uma única vez, antes de qualquer tela. */
class ArmarioApp : Application() {

    override fun onCreate() {
        super.onCreate()

        Firebase.initialize(context = this)

        Firebase.appCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )
    }
}
