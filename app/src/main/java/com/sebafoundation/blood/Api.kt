package com.sebafoundation.blood

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** লগইন সেশন — টোকেন এনক্রিপ্টেড স্টোরেজে থাকে। */
object Session {
    private var prefs: SharedPreferences? = null
    var token by mutableStateOf<String?>(null); private set
    var kind by mutableStateOf(""); private set      // "member" | "applicant"
    var role by mutableStateOf(""); private set
    var name by mutableStateOf(""); private set
    var level by mutableStateOf(""); private set
    val isSuper get() = role == "super_admin" || level == "super_admin"
    val isAdmin get() = role == "admin" || role == "super_admin"

    fun init(ctx: Context) {
        prefs = try {
            val key = MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
            EncryptedSharedPreferences.create(ctx, "seba_secure", key,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
        } catch (e: Exception) { ctx.getSharedPreferences("seba_plain", Context.MODE_PRIVATE) }
        prefs?.let {
            token = it.getString("t", null); kind = it.getString("k", "") ?: ""
            role = it.getString("r", "") ?: ""; name = it.getString("n", "") ?: ""; level = it.getString("l", "") ?: ""
        }
    }
    fun save(t: String, k: String, r: String, n: String, l: String = "") {
        token = t; kind = k; role = r; name = n; level = l
        prefs?.edit()?.putString("t", t)?.putString("k", k)?.putString("r", r)?.putString("n", n)?.putString("l", l)?.apply()
    }
    fun clear() {
        token = null; kind = ""; role = ""; name = ""; level = ""
        prefs?.edit()?.clear()?.apply()
    }
}

object Api {
    const val BASE = "https://blood.sebafoundation.com"
    private const val ENDPOINT = "$BASE/api/v1/index.php"
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()

    class ApiException(val status: Int, message: String) : Exception(message)

    suspend fun get(action: String, params: Map<String, String> = emptyMap(), auth: Boolean = false) =
        call("GET", action, params, null, auth)

    suspend fun post(action: String, body: JSONObject = JSONObject(), auth: Boolean = false) =
        call("POST", action, emptyMap(), body, auth)


    /** Authenticated binary download for backup ZIP files. */
    suspend fun downloadBytes(action: String, params: Map<String, String> = emptyMap(), auth: Boolean = true): ByteArray =
        withContext(Dispatchers.IO) {
            val url = ENDPOINT.toHttpUrl().newBuilder().addQueryParameter("action", action)
            params.forEach { (k, v) -> url.addQueryParameter(k, v) }
            val rb = Request.Builder().url(url.build())
            if (auth) Session.token?.let { rb.header("Authorization", "Bearer $it") }
            try {
                client.newCall(rb.get().build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val message = resp.body?.string()?.let { runCatching { JSONObject(it).optString("message") }.getOrNull() }.orEmpty()
                        throw ApiException(resp.code, message.ifBlank { "ফাইল ডাউনলোড করা যায়নি।" })
                    }
                    resp.body?.bytes() ?: throw ApiException(resp.code, "ডাউনলোড ফাইল খালি।")
                }
            } catch (e: IOException) { throw ApiException(0, "ইন্টারনেট সংযোগ পাওয়া যায়নি।") }
        }

    private suspend fun call(method: String, action: String, params: Map<String, String>, body: JSONObject?, auth: Boolean): JSONObject =
        withContext(Dispatchers.IO) {
            val url = ENDPOINT.toHttpUrl().newBuilder().addQueryParameter("action", action)
            params.forEach { (k, v) -> url.addQueryParameter(k, v) }
            val rb = Request.Builder().url(url.build())
            if (auth) Session.token?.let { rb.header("Authorization", "Bearer $it") }
            if (method == "POST") rb.post((body ?: JSONObject()).toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            else rb.get()
            try {
                client.newCall(rb.build()).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    val json = try { JSONObject(text) } catch (e: Exception) {
                        throw ApiException(resp.code, "সার্ভার থেকে সঠিক উত্তর পাওয়া যায়নি।")
                    }
                    if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                        if (resp.code == 401 && auth) Session.clear()
                        throw ApiException(resp.code, json.optString("message", "কিছু একটা সমস্যা হয়েছে।"))
                    }
                    json
                }
            } catch (e: IOException) {
                throw ApiException(0, "ইন্টারনেট সংযোগ পাওয়া যায়নি।")
            }
        }

    suspend fun logout() {
        try { post(if (Session.kind == "applicant") "applicant_logout" else "logout", auth = true) } catch (_: Exception) {}
        Session.clear()
    }
}
