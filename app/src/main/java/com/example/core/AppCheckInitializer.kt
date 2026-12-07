package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private val appCheckScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

fun configureAppCheck(context: Context, intent: Intent?) {
    val appCtx = context.applicationContext
    try {
        if (FirebaseApp.getApps(appCtx).isEmpty()) {
            FirebaseApp.initializeApp(appCtx)
        }
        val debugToken = if (BuildConfig.DEBUG) intent?.getStringExtra(DEBUG_TOKEN_EXTRA) else null
        appCheckScope.launch {
            try {
                if (BuildConfig.DEBUG) {
                    if (!debugToken.isNullOrEmpty()) {
                        val persistenceKey = FirebaseApp.getInstance().persistenceKey
                        val prefs = appCtx.getSharedPreferences(
                            "$DEBUG_STORE_PREFIX$persistenceKey",
                            Context.MODE_PRIVATE
                        )
                        prefs.edit()
                            .putString(DEBUG_SECRET_KEY, debugToken)
                            .apply()
                    }
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                } else {
                    val resId = appCtx.resources.getIdentifier(
                        RECAPTCHA_SITE_KEY_RES,
                        "string",
                        appCtx.packageName
                    )
                    if (resId != 0) {
                        val siteKey = appCtx.getString(resId)
                        if (siteKey.isNotBlank()) {
                            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                                RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to install App Check provider", e)
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
