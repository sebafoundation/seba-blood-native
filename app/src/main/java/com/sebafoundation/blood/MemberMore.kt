package com.sebafoundation.blood

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

@Composable
fun OpenRequestsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(Unit) { Api.get("donor_open_requests", auth = true) }
    var confirm by remember { mutableStateOf<Int?>(null) }
    Screen("খোলা রক্তের আবেদন", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FxView(fx, reload) { r ->
                if (!r.optBoolean("verified")) Text("আপনার প্রোফাইল এখনো যাচাই হয়নি; যাচাইয়ের আগে দায়িত্ব গ্রহণ নাও করা যেতে পারে।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val rows = r.optJSONArray("data").objs()
                if (rows.isEmpty()) Text("আপনার রক্তের গ্রুপের কোনো খোলা আবেদন এখন নেই।", color = MaterialTheme.colorScheme.onSurfaceVariant)
                rows.forEach { q ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                BloodBadge(q.str("blood_group"))
                                Column(Modifier.weight(1f)) {
                                    Text(q.str("patient_name"), fontWeight = FontWeight.Bold)
                                    Text("${q.str("hospital")} • ${q.str("upazila")}, ${q.str("district")}", fontSize = 13.sp)
                                    Text("প্রয়োজন: ${q.str("needed_date")} • বাকি ${bnum(q.str("remaining_units"))} ব্যাগ", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { dial(ctx, q.str("contact_phone")) }) { Text("কল") }
                                Button(onClick = { confirm = q.optInt("id") }) { Text("দায়িত্ব নিন") }
                            }
                        }
                    }
                }
            }
        }
    }
    confirm?.let { id ->
        ConfirmDialog("দায়িত্ব গ্রহণ", "এই আবেদনে রক্ত দেওয়ার দায়িত্ব নেবেন? আবেদনকারীকে জানানো হবে।", {
            scope.runAction(ctx, "donor_accept_request", JSONObject().put("request_id", id)) { reload() }
        }, { confirm = null })
    }
}

@Composable
fun DonationReportScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(Unit) { Api.get("donor_report_status", auth = true).getJSONObject("data") }

    // ফিক্স: খোলা আবেদনের তালিকা সরাসরি লিস্ট হিসেবে লোড করা হচ্ছে (আগে Fx অবজেক্টের উপর .map চালানো হচ্ছিল)
    var openReqs by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    LaunchedEffect(Unit) {
        try {
            openReqs = withContext(Dispatchers.IO) {
                Api.get("donor_open_requests", auth = true).optJSONArray("data").objs()
            }
        } catch (e: Exception) {
            openReqs = emptyList()
        }
    }

    var date by remember { mutableStateOf("") }; var units by remember { mutableStateOf("1") }; var chosen by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    Screen("রক্তদানের রিপোর্ট জমা", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FxView(fx, reload) { s ->
                val st = s.optJSONObject("stats")
                if (st != null) Text("মোট রিপোর্ট ${bnum(st.str("total_reports"))} • অনুমোদিত ব্যাগ ${bnum(st.str("approved_units"))}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (s.str("eligible_from").isNotEmpty()) Text("পরবর্তী রক্তদানের যোগ্যতা: ${s.str("eligible_from")} থেকে", fontSize = 13.sp)
                when {
                    !s.optBoolean("verified") -> Text("শুধু যাচাইকৃত ডোনার রক্তদানের রিপোর্ট জমা দিতে পারবেন।", color = Red)
                    s.optBoolean("has_pending") -> Text("আপনার একটি রিপোর্ট এখনো অ্যাডমিন যাচাই করেননি। সেটি অনুমোদিত বা বাতিল হওয়ার পর নতুন রিপোর্ট দিতে পারবেন।", color = Red)
                    else -> {
                        DateField("রক্তদানের তারিখ", date, false) { date = it }
                        Field("কত ব্যাগ (১–১০)", units, { units = it.filter(Char::isDigit) }, KeyboardOptions(keyboardType = KeyboardType.Number))
                        val opts = openReqs.map { "#${it.optInt("id")} ${it.str("patient_name")} • ${it.str("hospital")}" }
                        Dropdown("কোন আবেদনের জন্য (ঐচ্ছিক)", chosen, opts, "কোনো আবেদন নয়") { chosen = it }
                        err?.let { Text(it, color = Red) }
                        Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                            busy = true; err = null
                            scope.launch {
                                try {
                                    val rid = if (chosen.isEmpty()) 0 else chosen.removePrefix("#").takeWhile { it.isDigit() }.toIntOrNull() ?: 0
                                    toast(ctx, Api.post("donor_report_submit", JSONObject().put("donation_date", date).put("units", units).put("request_id", rid), true).optString("message"))
                                    onBack()
                                } catch (e: Exception) { err = e.message }
                                busy = false
                            }
                        }) { Text("রিপোর্ট জমা দিন") }
                    }
                }
            }
        }
    }
}

@Composable
fun MyIdCardScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(Unit) { Api.get("donor_id_card", auth = true).getJSONObject("data") }
    Screen("ডিজিটাল আইডি কার্ড", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FxView(fx, reload) { d ->
                val state = d.str("state"); val card = d.optJSONObject("card")
                val canRequest = state in setOf("none", "rejected", "revoked", "needs_review")
                val label = mapOf("none" to "এখনো আবেদন করা হয়নি", "pending" to "অনুমোদনের অপেক্ষায়", "approved" to "অনুমোদিত", "rejected" to "প্রত্যাখ্যাত", "revoked" to "বাতিল", "needs_review" to "প্রোফাইল বদলেছে — আবার আবেদন করুন")[state] ?: state
                Tag(label, statusColor(if (state == "approved") "approved" else if (state in setOf("rejected", "revoked")) "rejected" else "pending"))
                if (d.str("review_note").isNotEmpty()) Text("অ্যাডমিনের নোট: ${d.str("review_note")}", fontSize = 13.sp)
                if (card != null) {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("সেবা ব্লাড ফাউন্ডেশন", fontWeight = FontWeight.Bold, color = Red)
                            Text("ডিজিটাল ডোনার আইডি", fontSize = 12.sp)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Avatar(mediaUrl(card.str("photo_path")), 72.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(card.str("name"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Text(card.str("phone"), fontSize = 13.sp)
                                    Text("${card.str("upazila")}, ${card.str("district")}", fontSize = 13.sp)
                                }
                                BloodBadge(card.str("blood_group"), 56.dp)
                            }
                            InfoRow("কার্ড নম্বর", card.str("card_number")); InfoRow("ডোনার কোড", card.str("donor_code"))
                            if (card.str("signature_name").isNotEmpty()) InfoRow("স্বাক্ষর", "${card.str("signature_name")}, ${card.str("signature_title")}")
                        }
                    }
                }
                if (canRequest) Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    scope.runAction(ctx, "donor_id_card_request", JSONObject()) { reload() }
                }) { Text(if (state == "none") "আইডি কার্ডের আবেদন করুন" else "আবার আবেদন করুন") }
            }
        }
    }
}

@Composable
fun MyCertificatesScreen(onBack: () -> Unit) {
    val (fx, reload) = rememberFetch(Unit) { Api.get("donor_certificates", auth = true) }
    Screen("আমার সার্টিফিকেট", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FxView(fx, reload) { r ->
                val rows = r.optJSONArray("data").objs()
                if (rows.isEmpty()) Text("এখনো কোনো সার্টিফিকেট ইস্যু হয়নি। রক্তদানের রিপোর্ট অনুমোদিত হলে অ্যাডমিন সার্টিফিকেট দেবেন।", color = MaterialTheme.colorScheme.onSurfaceVariant)
                rows.forEach { c ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(r.str("organization"), Modifier.weight(1f), fontWeight = FontWeight.Bold, color = Red)
                                Tag(if (c.str("status") == "active") "সক্রিয়" else "বাতিল", statusColor(if (c.str("status") == "active") "approved" else "rejected"))
                            }
                            Text("রক্তদান সম্মাননা সার্টিফিকেট", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(c.str("name"), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            if (c.str("honor_message").isNotEmpty()) Text(c.str("honor_message"), fontSize = 14.sp)
                            InfoRow("রক্তের গ্রুপ", c.str("blood_group")); InfoRow("রক্তদানের তারিখ", c.str("donation_date")); InfoRow("ব্যাগ", bnum(c.str("units")))
                            InfoRow("সর্বমোট রক্তদান", "${bnum(c.str("total_donations"))} বার / ${bnum(c.str("total_units"))} ব্যাগ")
                            InfoRow("সার্টিফিকেট নং", c.str("certificate_no")); InfoRow("যাচাই কোড", c.str("verification_code")); InfoRow("প্রদানের তারিখ", c.str("display_issue_date"))
                            InfoRow("স্বাক্ষর", "${c.str("signatory_name")}, ${c.str("signatory_title")}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MyGalleryScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(Unit) { Api.get("gallery_my", auth = true) }
    var caption by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var delId by remember { mutableStateOf<Int?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                val b64 = withContext(Dispatchers.IO) { encodeImage(ctx, uri) }
                if (b64 == null) toast(ctx, "ছবি পড়া যায়নি।")
                else { toast(ctx, Api.post("gallery_upload", JSONObject().put("photo", b64).put("caption", caption), true).optString("message")); caption = ""; reload() }
            } catch (e: Exception) { toast(ctx, e.message ?: "আপলোড ব্যর্থ") }
            busy = false
        }
    }
    Screen("আমার গ্যালারি ছবি", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("ছবির বিবরণ (ঐচ্ছিক)", caption, { caption = it })
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = { picker.launch("image/*") }) { Text(if (busy) "আপলোড হচ্ছে…" else "ছবি বেছে আপলোড করুন") }
            Text("অ্যাডমিন অনুমোদন করলে ছবি গ্যালারিতে দেখা যাবে (একসাথে সর্বোচ্চ ৫টি অপেক্ষমাণ, মোট ৪০টি)।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FxView(fx, reload) { r ->
                r.optJSONArray("data").objs().forEach { g ->
                    Card(Modifier.fillMaxWidth()) {
                        Column {
                            mediaUrl(g.str("image_path"))?.let { AsyncImage(it, null, Modifier.fillMaxWidth().heightIn(max = 260.dp), contentScale = ContentScale.Crop) }
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f)) { Text(g.str("caption")); if (g.str("admin_note").isNotEmpty()) Text("নোট: ${g.str("admin_note")}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                Tag(bn(g.str("status")), statusColor(g.str("status")))
                                TextButton(onClick = { delId = g.optInt("id") }) { Text("মুছুন", color = Red) }
                            }
                        }
                    }
                }
            }
        }
    }
    delId?.let { id -> ConfirmDialog("ছবি মুছবেন?", "ছবিটি স্থায়ীভাবে মুছে যাবে।", { scope.runAction(ctx, "gallery_delete", JSONObject().put("photo_id", id)) { reload() } }, { delId = null }) }
}

@Composable
fun PasswordChangeScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var cur by remember { mutableStateOf("") }; var n1 by remember { mutableStateOf("") }; var n2 by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    Screen("পাসওয়ার্ড পরিবর্তন", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (Session.isAdmin) "অ্যাডমিন পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে।" else "নতুন পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Field("বর্তমান পাসওয়ার্ড", cur, { cur = it }, password = true)
            Field("নতুন পাসওয়ার্ড", n1, { n1 = it }, password = true)
            Field("নতুন পাসওয়ার্ড আবার", n2, { n2 = it }, password = true)
            err?.let { Text(it, color = Red) }
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true; err = null
                scope.launch {
                    try { toast(ctx, Api.post("password_change", JSONObject().put("current_password", cur).put("new_password", n1).put("confirm_password", n2), true).optString("message")); onBack() }
                    catch (e: Exception) { err = e.message }
                    busy = false
                }
            }) { Text("পাসওয়ার্ড বদলান") }
        }
    }
}