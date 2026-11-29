package com.sebafoundation.blood

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun LoginScreen(onBack: () -> Unit, onDone: () -> Unit, onForgot: () -> Unit, onRegister: () -> Unit) {
    val scope = rememberCoroutineScope()
    var id by remember { mutableStateOf("") }; var pw by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    Screen("লগইন", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("মেম্বার / ডোনার / অ্যাডমিন লগইন")
            Field("মোবাইল নম্বর অথবা ইমেইল", id, { id = it })
            Field("পাসওয়ার্ড", pw, { pw = it }, password = true)
            err?.let { Text(it, color = Red) }
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true; err = null
                scope.launch {
                    try {
                        val r = Api.post("login", JSONObject().put("identifier", id.trim()).put("password", pw).put("device_name", Build.MODEL ?: "Android"))
                        val u = r.getJSONObject("user")
                        Session.save(r.getString("access_token"), "member", u.str("role"), u.str("name"), u.str("admin_level"))
                        onDone()
                    } catch (e: Exception) { err = e.message }
                    busy = false
                }
            }) { Text("লগইন") }
            TextButton(onClick = onForgot) { Text("পাসওয়ার্ড ভুলে গেছেন?") }
            OutlinedButton(onClick = onRegister, modifier = Modifier.fillMaxWidth()) { Text("নতুন ডোনার নিবন্ধন") }
        }
    }
}

@Composable
fun ApplicantLoginScreen(onBack: () -> Unit, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var phone by remember { mutableStateOf("") }; var pin by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    Screen("আবেদনকারী লগইন", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("রক্তের আবেদনের সময় দেওয়া ফোন নম্বর ও PIN দিন। আবেদন অনুমোদিত হলে ডোনারের তালিকা ও ফোন নম্বর দেখতে পারবেন।")
            Field("ফোন নম্বর", phone, { phone = it }, KeyboardOptions(keyboardType = KeyboardType.Phone))
            Field("PIN (৪–৬ সংখ্যা)", pin, { pin = it }, KeyboardOptions(keyboardType = KeyboardType.NumberPassword), password = true)
            err?.let { Text(it, color = Red) }
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true; err = null
                scope.launch {
                    try {
                        val r = Api.post("applicant_login", JSONObject().put("phone", phone.trim()).put("pin", pin).put("device_name", Build.MODEL ?: "Android"))
                        Session.save(r.getString("access_token"), "applicant", "", "আবেদনকারী")
                        onDone()
                    } catch (e: Exception) { err = e.message }
                    busy = false
                }
            }) { Text("লগইন") }
        }
    }
}
