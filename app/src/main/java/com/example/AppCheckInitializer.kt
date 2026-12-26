package com.example

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

const val MSG_FIREBASE_NOT_CONFIGURED =
    "Chưa cấu hình Firebase AI Logic — vui lòng thêm app/google-services.json (applicationId: com.aistudio.anchormath.vsatkx) và khởi động lại ứng dụng."

object AppCheckInitState {
    @Volatile
    var isFirebaseReady: Boolean = false
        internal set

    @Volatile
    var isAppCheckInstalled: Boolean = false
        internal set

    @Volatile
    var debugTokenProvidedViaIntent: Boolean = false
        internal set

    @Volatile
    var lastErrorMessage: String? = null
        internal set
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val app: FirebaseApp? = if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        } else {
            FirebaseApp.getInstance()
        }

        if (app == null) {
            AppCheckInitState.isFirebaseReady = false
            AppCheckInitState.isAppCheckInstalled = false
            AppCheckInitState.lastErrorMessage = MSG_FIREBASE_NOT_CONFIGURED
            Log.e(
                TAG,
                "FirebaseApp.initializeApp(context) returned null. " +
                    "Likely missing or invalid app/google-services.json for applicationId=${context.packageName}."
            )
            return
        }

        AppCheckInitState.isFirebaseReady = true
        AppCheckInitState.lastErrorMessage = null

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = app.persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() ensures the secret is written before DebugAppCheckProviderFactory reads it.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                AppCheckInitState.debugTokenProvidedViaIntent = true
                Log.d(TAG, "App Check debug secret configured from launch Intent.")
            } else {
                AppCheckInitState.debugTokenProvidedViaIntent = false
                Log.w(
                    TAG,
                    "No $DEBUG_TOKEN_EXTRA Intent extra found. On a physical device debug build, " +
                        "check Logcat for 'DebugAppCheckProvider' to register the generated debug token if App Check returns HTTP 403."
                )
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            AppCheckInitState.isAppCheckInstalled = true
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    AppCheckInitState.isAppCheckInstalled = true
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    AppCheckInitState.lastErrorMessage =
                        "Thiếu giá trị recaptcha_site_key cho bản release — App Check không thể xác thực."
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                AppCheckInitState.lastErrorMessage =
                    "Không tìm thấy resource string recaptcha_site_key cho bản release."
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: IllegalStateException) {
        AppCheckInitState.isFirebaseReady = false
        AppCheckInitState.isAppCheckInstalled = false
        AppCheckInitState.lastErrorMessage = "$MSG_FIREBASE_NOT_CONFIGURED (${e.message ?: "IllegalStateException"})"
        Log.e(TAG, "FirebaseApp is not initialized. Verify app/google-services.json and package_name.", e)
    } catch (e: Exception) {
        AppCheckInitState.isAppCheckInstalled = false
        AppCheckInitState.lastErrorMessage =
            "Không thể khởi tạo Firebase App Check: ${e.localizedMessage ?: e.javaClass.simpleName}"
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
