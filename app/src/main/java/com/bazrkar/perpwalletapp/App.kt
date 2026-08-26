package com.bazrkar.perpwalletapp

import android.app.Application
import android.util.Log
import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.security.Security

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        installBC()
    }

    private fun installBC() {
        try {
            val name = BouncyCastleProvider.PROVIDER_NAME // "BC"
            val existing = Security.getProvider(name)
            when {
                existing == null -> Security.addProvider(BouncyCastleProvider())
                existing.javaClass != BouncyCastleProvider::class.java -> {
                    // فقط وقتی نوعش فرق داره جایگزین کن
                    Security.removeProvider(name)
                    Security.addProvider(BouncyCastleProvider())
                }
                else -> { /* OK */ }
            }
            Log.d("App", "BC provider: ${Security.getProvider(name)}")
        } catch (t: Throwable) {
            Log.e("App", "BC install failed", t)
            // نگذار اپ بترکه
        }
    }
}
