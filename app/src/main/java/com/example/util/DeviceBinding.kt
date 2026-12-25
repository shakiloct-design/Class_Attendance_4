package com.example.util

import android.content.Context
import android.provider.Settings
import com.example.BuildConfig
import java.security.MessageDigest

/**
 * Offline, per-device activation check.
 *
 * DEVICE_BINDING_HASH is deliberately supplied at build time, never stored in
 * source control. It is the SHA-256 activation code displayed by an initial,
 * unactivated APK installed on the intended phone.
 */
object DeviceBinding {
    fun activationCode(context: Context): String {
        val androidId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ).orEmpty()
        return sha256("${context.packageName}:$androidId")
    }

    fun isThisDeviceActivated(context: Context): Boolean {
        val expected = BuildConfig.DEVICE_BINDING_HASH
    .lowercase()
    .filter { it in '0'..'9' || it in 'a'..'f' }
        return expected.isNotEmpty() && MessageDigest.isEqual(
            expected.encodeToByteArray(),
            activationCode(context).encodeToByteArray()
        )
    }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.encodeToByteArray())
        .joinToString("") { "%02x".format(it) }
}
