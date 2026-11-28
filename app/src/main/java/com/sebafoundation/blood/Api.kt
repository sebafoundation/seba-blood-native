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
    val isAdmin get() = role == "admin" || role == "super_admin"

    fun init(ctx: Context) {
        prefs = try {
            val key = MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
            EncryptedSharedPreferences.create(
                ctx,
                "seba_secure",
                key,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            ctx.getSharedPreferences("seba_plain", Context.MODE_PRIVATE)
        }
        prefs?.let {
            token = it.getString("t", null)
            kind = it.getString("k", "") ?: ""
            role = it.getString("r", "") ?: ""
            name = it.getString("n", "") ?: ""
        }
    }

    fun save(t: String, k: String, r: String, n: String) {
        token = t
        kind = k
        role = r
        name = n
        prefs?.edit()?.putString("t", t)?.putString("k", k)?.putString("r", r)?.putString("n", n)?.apply()
    }

    fun clear() {
        token = null
        kind = ""
        role = ""
        name = ""
        prefs?.edit()?.clear()?.apply()
    }
}

object Api {
    const val BASE = "https://blood.sebafoundation.com"
    private const val ENDPOINT = "$BASE/api/v1/index.php"
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    class ApiException(val status: Int, message: String) : Exception(message)

    suspend fun get(
        action: String,
        params: Map<String, String> = emptyMap(),
        auth: Boolean = false
    ) = call("GET", action, params, null, auth)

    suspend fun post(
        action: String,
        body: JSONObject = JSONObject(),
        auth: Boolean = false
    ) = call("POST", action, emptyMap(), body, auth)

    private fun diagnosticPreview(raw: String): String {
        if (raw.isBlank()) return "খালি Response Body"

        // এক লাইনে সীমিত রাখি এবং সম্ভাব্য credential field আড়াল করি।
        val compact = raw.removePrefix("\uFEFF").replace(Regex("\\s+"), " ").trim()
        val redacted = compact.replace(
            Regex("(?i)(access_token|refresh_token|authorization|password|token)\\s*[=:]\\s*[\\\"']?[^\\s,\\\"'<>}]+"),
            "\$1=[গোপন করা হয়েছে]"
        )
        return redacted.take(220)
    }

    private suspend fun call(
        method: String,
        action: String,
        params: Map<String, String>,
        body: JSONObject?,
        auth: Boolean
    ): JSONObject = withContext(Dispatchers.IO) {
        val urlBuilder = ENDPOINT.toHttpUrl().newBuilder()
            .addQueryParameter("action", action)
        params.forEach { (key, value) -> urlBuilder.addQueryParameter(key, value) }

        val requestBuilder = Request.Builder()
            .url(urlBuilder.build())
            .header("Accept", "application/json")

        if (auth) {
            Session.token?.let { requestBuilder.header("Authorization", "Bearer $it") }
        }

        if (method == "POST") {
            requestBuilder.post(
                (body ?: JSONObject()).toString()
                    .toRequestBody("application/json; charset=utf-8".toMediaType())
            )
        } else {
            requestBuilder.get()
        }

        try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val responseText = raw.removePrefix("\uFEFF").trim()

                val json = try {
                    JSONObject(responseText)
                } catch (_: Exception) {
                    val contentType = response.header("Content-Type") ?: "অজানা"
                    val preview = diagnosticPreview(responseText)
                    throw ApiException(
                        response.code,
                        "সার্ভারের উত্তর JSON নয়। HTTP ${response.code} | " +
                            "Content-Type: $contentType | Response: $preview"
                    )
                }

                if (!response.isSuccessful || !json.optBoolean("ok", false)) {
                    if (response.code == 401 && auth) Session.clear()
                    val serverMessage = json.optString("message", "কিছু একটা সমস্যা হয়েছে।")
                    throw ApiException(response.code, serverMessage)
                }

                json
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            throw ApiException(0, "ইন্টারনেট সংযোগে সমস্যা হয়েছে: ${e.message ?: "সংযোগ পাওয়া যায়নি"}")
        } catch (e: Exception) {
            throw ApiException(-1, "অ্যাপের API প্রক্রিয়ায় সমস্যা: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    suspend fun logout() {
        try {
            post(if (Session.kind == "applicant") "applicant_logout" else "logout", auth = true)
        } catch (_: Exception) {
            // নেটওয়ার্ক ব্যর্থ হলেও স্থানীয় সেশন মুছে ফেলি।
        }
        Session.clear()
    }
}
