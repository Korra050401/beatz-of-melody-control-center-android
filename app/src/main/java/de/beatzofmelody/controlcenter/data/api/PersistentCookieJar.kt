package de.beatzofmelody.controlcenter.data.api

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.security.KeyStore
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Speichert HTTP-Cookies (u. a. WWMR_ADMIN_SESSION und rotierende WWMR_REMEMBER_TOKEN)
 * lokal verschlüsselt über den Android Keystore (AES-256-GCM), damit „Angemeldet bleiben“
 * auch nach einem App-Neustart zuverlässig und geschützt funktioniert.
 */
class PersistentCookieJar(context: Context) : CookieJar {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val cache = ConcurrentHashMap<String, Cookie>()

    init {
        loadFromDisk()
    }

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val now = System.currentTimeMillis()
        var dirty = false
        for (cookie in cookies) {
            val key = cookieKey(cookie)
            if (cookie.expiresAt <= now) {
                if (cache.remove(key) != null) dirty = true
            } else {
                cache[key] = cookie
                dirty = true
            }
        }
        if (dirty) {
            persistToDisk()
        }
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val expiredKeys = mutableListOf<String>()
        val matching = mutableListOf<Cookie>()

        for ((key, cookie) in cache) {
            if (cookie.expiresAt <= now) {
                expiredKeys.add(key)
            } else if (cookie.matches(url)) {
                matching.add(cookie)
            }
        }
        if (expiredKeys.isNotEmpty()) {
            expiredKeys.forEach { cache.remove(it) }
            persistToDisk()
        }
        return matching
    }

    @Synchronized
    fun clearAll() {
        cache.clear()
        prefs.edit().remove(KEY_COOKIES).apply()
    }

    private fun cookieKey(cookie: Cookie): String =
        "${cookie.domain}|${cookie.path}|${cookie.name}"

    private fun loadFromDisk() {
        val encrypted = prefs.getString(KEY_COOKIES, null) ?: return
        try {
            val plaintext = decrypt(encrypted) ?: return
            val stored = json.decodeFromString<List<StoredCookie>>(plaintext)
            val now = System.currentTimeMillis()
            for (item in stored) {
                if (item.expiresAt <= now) continue
                val builder = Cookie.Builder()
                    .name(item.name)
                    .value(item.value)
                    .expiresAt(item.expiresAt)
                    .path(item.path)
                if (item.hostOnly) builder.hostOnlyDomain(item.domain) else builder.domain(item.domain)
                if (item.secure) builder.secure()
                if (item.httpOnly) builder.httpOnly()
                val cookie = builder.build()
                cache[cookieKey(cookie)] = cookie
            }
        } catch (_: Throwable) {
            prefs.edit().remove(KEY_COOKIES).apply()
        }
    }

    private fun persistToDisk() {
        val now = System.currentTimeMillis()
        val persistent = cache.values
            .filter { it.persistent && it.expiresAt > now }
            .map {
                StoredCookie(
                    name = it.name,
                    value = it.value,
                    expiresAt = it.expiresAt,
                    domain = it.domain,
                    path = it.path,
                    secure = it.secure,
                    httpOnly = it.httpOnly,
                    hostOnly = it.hostOnly
                )
            }
        if (persistent.isEmpty()) {
            prefs.edit().remove(KEY_COOKIES).apply()
            return
        }
        try {
            val encoded = json.encodeToString(persistent)
            val encrypted = encrypt(encoded)
            prefs.edit().putString(KEY_COOKIES, encrypted).apply()
        } catch (_: Throwable) {
            // Fallback: nicht unverschlüsselt ablegen
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String? {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        if (combined.size <= GCM_IV_LENGTH) return null
        val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
        val ciphertext = combined.copyOfRange(GCM_IV_LENGTH, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        val plain = cipher.doFinal(ciphertext)
        return String(plain, Charsets.UTF_8)
    }

    @Serializable
    private data class StoredCookie(
        val name: String,
        val value: String,
        val expiresAt: Long,
        val domain: String,
        val path: String,
        val secure: Boolean,
        val httpOnly: Boolean,
        val hostOnly: Boolean
    )

    companion object {
        private const val PREFS_NAME = "bom_cc_secure_cookies"
        private const val KEY_COOKIES = "encrypted_cookies_v1"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "bom_cc_cookie_aes256_gcm"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
    }
}
