package com.example.util

import android.content.Context
import com.example.BuildConfig
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Offline, per-installation activation check.
 *
 * DEVICE_BINDING_HASH is deliberately supplied at build time, never stored in
 * source control. It is the activation code displayed by an initial,
 * unactivated APK installed on the intended phone. The code is stored locally
 * so it survives signed updates; a copied APK on another phone has a different code.
 */
object DeviceBinding {
    private const val PREFERENCES_NAME = "device_binding"
    private const val INSTALLATION_CODE_KEY = "installation_code"

    fun activationCode(context: Context): String {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        preferences.getString(INSTALLATION_CODE_KEY, null)?.let { return it }

        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val generatedCode = bytes.joinToString("") { "%02x".format(it) }
        // Commit before rendering the code, so a relaunch returns the same value.
        preferences.edit().putString(INSTALLATION_CODE_KEY, generatedCode).commit()
        return generatedCode
    }

    fun isThisDeviceActivated(context: Context): Boolean {
        // Google Lens and chat apps may insert spaces or line breaks in a long
        // activation code. Keep only hexadecimal characters before comparing.
        val expected = BuildConfig.DEVICE_BINDING_HASH
            .lowercase()
            .filter { it in '0'..'9' || it in 'a'..'f' }
        return expected.isNotEmpty() && MessageDigest.isEqual(
            expected.encodeToByteArray(),
            activationCode(context).encodeToByteArray()
        )
    }
}
