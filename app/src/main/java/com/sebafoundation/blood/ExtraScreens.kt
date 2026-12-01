package com.sebafoundation.blood

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun BloodRequestScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var patient by remember { mutableStateOf("") }; var blood by remember { mutableStateOf("") }
    var units by remember { mutableStateOf("1") }; var hospital by remember { mutableStateOf("") }
    var div by remember { mutableStateOf("") }; var dist by remember { mutableStateOf("") }; var upa by remember { mutableStateOf("") }
    var needed by remember { mutableStateOf("") }; var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }; var pin by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }; var photo by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf<String?>(null) }
    Screen("রক্তের আবেদন", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("রোগীর নাম", patient, { patient = it })
            Dropdown("রক্তের গ্রুপ", blood, BLOOD_GROUPS) { blood = it }
            Field("কত ব্যাগ রক্ত (১–২০)", units, { units = it }, KeyboardOptions(keyboardType = KeyboardType.Number))
            Field("হাসপাতালের নাম", hospital, { hospital = it })
            LocationPicker(div, dist, upa, false) { d, di, u -> div = d; dist = di; upa = u }
            DateField("রক্ত প্রয়োজনের তারিখ ও সময়", needed, true) { needed = it }
            Field("যোগাযোগের ফোন", phone, { phone = it }, KeyboardOptions(keyboardType = KeyboardType.Phone))
            Field("ইমেইল (আপডেট পেতে)", email, { email = it }, KeyboardOptions(keyboardType = KeyboardType.Email))
            Field("নম্বর দেখার PIN (৪–৬ সংখ্যা)", pin, { pin = it }, KeyboardOptions(keyboardType = KeyboardType.NumberPassword), password = true)
            Text("এই PIN মনে রাখুন। অনুমোদনের পর ফোন নম্বর ও PIN দিয়ে 'আবেদনকারী লগইন' করে ডোনারের নম্বর দেখতে পারবেন।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Field("অতিরিক্ত তথ্য (ঐচ্ছিক)", details, { details = it }, singleLine = false)
            PhotoPicker("রোগীর ছবি (ঐচ্ছিক)") { photo = it }
            err?.let { Text(it, color = Red) }
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true; err = null
                scope.launch {
                    try {
                        val body = JSONObject().put("patient_name", patient).put("blood_group", blood).put("units", units.trim().toIntOrNull() ?: 0)
                            .put("hospital", hospital).put("division", div).put("district", dist).put("upazila", upa).put("needed_date", needed)
                            .put("contact_phone", phone).put("email", email.trim()).put("access_pin", pin).put("details", details)
                        photo?.let { body.put("patient_photo", it) }
                        done = Api.post("blood_request_submit", body).optString("message")
                    } catch (e: Exception) { err = e.message }
                    busy = false
                }
            }) { Text("আবেদন জমা দিন") }
        }
    }
    done?.let { AlertDialog(onDismissRequest = {}, title = { Text("আবেদন জমা হয়েছে") }, text = { Text(it) },
        confirmButton = { TextButton(onClick = onBack) { Text("ঠিক আছে") } }) }
}

@Composable
fun RegisterScreen(onBack: () -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }; var phone by remember { mutableStateOf("") }; var email by remember { mutableStateOf("") }
    var blood by remember { mutableStateOf("") }; var div by remember { mutableStateOf("") }; var dist by remember { mutableStateOf("") }
    var upa by remember { mutableStateOf("") }; var addr by remember { mutableStateOf("") }; var last by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }; var pw2 by remember { mutableStateOf("") }; var avail by remember { mutableStateOf(true) }
    var photo by remember { mutableStateOf<String?>(null) }
    var code by remember { mutableStateOf("") }; var cooldown by remember { mutableIntStateOf(60) }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }; var info by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(step, cooldown) { if (step == 1 && cooldown > 0) { delay(1000); cooldown-- } }

    Screen("ডোনার নিবন্ধন", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (step == 0) {
                Field("পুরো নাম", name, { name = it })
                Field("মোবাইল নম্বর", phone, { phone = it }, KeyboardOptions(keyboardType = KeyboardType.Phone))
                Field("ইমেইল (কোড এখানে যাবে)", email, { email = it }, KeyboardOptions(keyboardType = KeyboardType.Email))
                Dropdown("রক্তের গ্রুপ", blood, BLOOD_GROUPS) { blood = it }
                LocationPicker(div, dist, upa, false) { d, di, u -> div = d; dist = di; upa = u }
                Field("বিস্তারিত ঠিকানা", addr, { addr = it }, singleLine = false)
                DateField("সর্বশেষ রক্তদানের তারিখ (ঐচ্ছিক)", last, false) { last = it }
                if (last.isNotEmpty()) TextButton(onClick = { last = "" }) { Text("তারিখ মুছুন") }
                Field("পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)", pw, { pw = it }, password = true)
                Field("পাসওয়ার্ড আবার দিন", pw2, { pw2 = it }, password = true)
                Row(verticalAlignment = Alignment.CenterVertically) { Text("রক্তদানে প্রস্তুত", Modifier.weight(1f)); Switch(avail, { avail = it }) }
                PhotoPicker("প্রোফাইল ছবি (ঐচ্ছিক)") { photo = it }
                err?.let { Text(it, color = Red) }
                Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                    busy = true; err = null
                    scope.launch {
                        try {
                            val body = JSONObject().put("name", name).put("phone", phone.trim()).put("email", email.trim()).put("blood_group", blood)
                                .put("division", div).put("district", dist).put("upazila", upa).put("detailed_address", addr).put("last_donation_date", last)
                                .put("password", pw).put("confirm_password", pw2).put("available", if (avail) 1 else 0)
                            photo?.let { body.put("photo", it) }
                            val r = Api.post("donor_register_start", body)
                            info = r.optString("message"); cooldown = 60; step = 1
                        } catch (e: Exception) { err = e.message }
                        busy = false
                    }
                }) { Text("কোড পাঠান") }
            } else {
                Text("ভেরিফিকেশন কোড", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                info?.let { Text(it, fontSize = 13.sp) }
                Field("৬ সংখ্যার কোড", code, { code = it.filter(Char::isDigit).take(6) }, KeyboardOptions(keyboardType = KeyboardType.Number))
                err?.let { Text(it, color = Red) }
                Button(enabled = !busy && code.length == 6, modifier = Modifier.fillMaxWidth(), onClick = {
                    busy = true; err = null
                    scope.launch {
                        try {
                            val r = Api.post("donor_register_verify", JSONObject().put("email", email.trim()).put("code", code).put("device_name", android.os.Build.MODEL ?: "Android"))
                            val u = r.getJSONObject("user")
                            Session.save(r.getString("access_token"), "member", u.str("role"), u.str("name"))
                            toast(ctx, r.optString("message")); onDone()
                        } catch (e: Exception) { err = e.message }
                        busy = false
                    }
                }) { Text("যাচাই করে নিবন্ধন সম্পন্ন করুন") }
                OutlinedButton(enabled = !busy && cooldown == 0, modifier = Modifier.fillMaxWidth(), onClick = {
                    scope.launch {
                        try { val r = Api.post("donor_register_resend", JSONObject().put("email", email.trim())); info = r.optString("message"); cooldown = 60; err = null }
                        catch (e: Exception) { err = e.message }
                    }
                }) { Text(if (cooldown > 0) "নতুন কোড পাঠান ($cooldown সে.)" else "নতুন কোড পাঠান") }
                TextButton(onClick = { step = 0; err = null }) { Text("← তথ্য বদলান") }
            }
        }
    }
}

@Composable
fun ForgotPasswordScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }; var err by remember { mutableStateOf<String?>(null) }
    Screen("পাসওয়ার্ড ভুলে গেছেন", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("অ্যাকাউন্টের ইমেইল দিন। আমরা একটি রিসেট লিংক পাঠাব।")
            Field("ইমেইল", email, { email = it }, KeyboardOptions(keyboardType = KeyboardType.Email))
            err?.let { Text(it, color = Red) }
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true; err = null
                scope.launch {
                    try { msg = Api.post("password_forgot", JSONObject().put("email", email.trim())).optString("message") }
                    catch (e: Exception) { err = e.message }
                    busy = false
                }
            }) { Text("রিসেট লিংক পাঠান") }
            msg?.let {
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                    Text(it, fontSize = 14.sp)
                    Text("ইমেইলের লিংকটি ব্রাউজারে খুলবে। সেখানে নতুন পাসওয়ার্ড দিয়ে ফিরে এসে অ্যাপে লগইন করুন।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } }
            }
        }
    }
}

@Composable
fun DonationScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(Unit) { Api.get("donation_info").getJSONObject("data") }
    var name by remember { mutableStateOf("") }; var phone by remember { mutableStateOf("") }; var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("") }; var tx by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }; var done by remember { mutableStateOf<String?>(null) }
    Screen("অনুদান দিন", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FxView(fx, reload) { info ->
                mediaUrl(info.str("qr_path"))?.let {
                    Text("এই QR কোড স্ক্যান করে পেমেন্ট করুন, তারপর নিচের ফর্মে Transaction ID জমা দিন।", fontSize = 13.sp)
                    AsyncImage(it, null, Modifier.fillMaxWidth().height(260.dp), contentScale = ContentScale.Fit)
                }
                val methods = info.optJSONArray("methods")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
                Field("আপনার নাম", name, { name = it })
                Field("মোবাইল নম্বর", phone, { phone = it }, KeyboardOptions(keyboardType = KeyboardType.Phone))
                Field("পরিমাণ (৳)", amount, { amount = it }, KeyboardOptions(keyboardType = KeyboardType.Decimal))
                Dropdown("পেমেন্ট মাধ্যম", method, methods) { method = it }
                Field("Transaction ID", tx, { tx = it })
                err?.let { Text(it, color = Red) }
                Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                    busy = true; err = null
                    scope.launch {
                        try {
                            done = Api.post("donation_submit", JSONObject().put("donor_name", name).put("donor_phone", phone).put("amount", amount.trim())
                                .put("payment_method", method).put("transaction_id", tx)).optString("message")
                        } catch (e: Exception) { err = e.message }
                        busy = false
                    }
                }) { Text("তথ্য জমা দিন") }
            }
        }
    }
    done?.let { AlertDialog(onDismissRequest = {}, title = { Text("ধন্যবাদ") }, text = { Text(it) },
        confirmButton = { TextButton(onClick = onBack) { Text("ঠিক আছে") } }) }
}

@Composable
fun AssignDonorDialog(requestId: Int, onClose: () -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(requestId) { Api.get("admin_donor_candidates", mapOf("request_id" to requestId.toString()), true) }
    AlertDialog(
        onDismissRequest = onClose, title = { Text("উপযুক্ত ডোনার") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FxView(fx, reload) { r ->
                    val list = r.optJSONArray("data").objs()
                    if (list.isEmpty()) Text(r.str("note").ifEmpty { "এই মুহূর্তে মিলছে এমন কোনো ডোনার নেই (গ্রুপ, জেলা, উপজেলা, প্রস্তুত ও ৯১ দিনের নিয়ম অনুযায়ী)।" })
                    list.forEach { d ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(d.str("name"), fontWeight = FontWeight.Bold)
                                Text("${d.str("phone")} • ${d.str("last_donation_date").ifEmpty { "আগে রক্ত দেননি" }}", fontSize = 12.sp)
                            }
                            Button(onClick = {
                                scope.runAction(ctx, "admin_assign_donor", JSONObject().put("request_id", requestId).put("donor_id", d.optInt("donor_id"))) { onDone(); onClose() }
                            }) { Text("Assign") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("বন্ধ") } }
    )
}


@Composable
fun ResetPasswordScreen(token: String, onBack: () -> Unit, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf<String?>(null) }

    Screen("নতুন পাসওয়ার্ড সেট করুন", onBack) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("ইমেইলের নিরাপদ রিসেট লিংক থেকে পাওয়া Token ব্যবহার করে নতুন পাসওয়ার্ড সেট করুন। লিংকটি একবারই ব্যবহার করা যাবে এবং ৩০ মিনিট পর মেয়াদ শেষ হবে।")
            Field("নতুন পাসওয়ার্ড (কমপক্ষে ৮ অক্ষর)", password, { password = it }, password = true)
            Field("নতুন পাসওয়ার্ড আবার লিখুন", confirm, { confirm = it }, password = true)
            error?.let { Text(it, color = Red) }
            success?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            Button(
                enabled = !busy && success == null && token.matches(Regex("[a-fA-F0-9]{64}")) && password.length >= 8 && confirm.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            val result = Api.post(
                                "password_reset_complete",
                                JSONObject()
                                    .put("token", token.lowercase())
                                    .put("password", password)
                                    .put("password_confirm", confirm)
                            )
                            success = result.optString("message", "পাসওয়ার্ড পরিবর্তন সম্পন্ন হয়েছে।")
                        } catch (e: Exception) {
                            error = e.message ?: "পাসওয়ার্ড পরিবর্তন করা যায়নি।"
                        }
                        busy = false
                    }
                }
            ) { Text(if (busy) "পরিবর্তন হচ্ছে…" else "পাসওয়ার্ড পরিবর্তন করুন") }
            if (success != null) {
                Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("লগইন করুন") }
            }
        }
    }
}
