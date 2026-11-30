package com.sebafoundation.blood

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONObject

private val TEXT_LABELS = linkedMapOf(
    "site_name" to "প্রতিষ্ঠানের নাম", "site_title" to "সাইটের টাইটেল", "site_description" to "মেটা বিবরণ", "site_keywords" to "কিওয়ার্ড", "website_url" to "ওয়েবসাইট URL",
    "hero_badge" to "হিরো ব্যাজ", "hero_title" to "হিরো শিরোনাম", "site_intro" to "পরিচিতি", "founded_year" to "প্রতিষ্ঠার বছর", "footer_note" to "ফুটার নোট",
    "about_us" to "আমাদের সম্পর্কে", "mission" to "মিশন", "vision" to "ভিশন",
    "site_phone" to "ফোন", "site_email" to "ইমেইল", "site_address" to "ঠিকানা", "whatsapp_number" to "WhatsApp নম্বর", "whatsapp_message" to "WhatsApp বার্তা",
    "facebook_url" to "Facebook লিংক", "youtube_url" to "YouTube লিংক", "instagram_url" to "Instagram লিংক",
    "bkash_number" to "bKash নম্বর", "nagad_number" to "Nagad নম্বর", "bank_details" to "ব্যাংক তথ্য", "maintenance_message" to "মেইনটেন্যান্স বার্তা"
)
private val TOGGLE_LABELS = linkedMapOf(
    "maintenance_mode" to "মেইনটেন্যান্স মোড (সাইট বন্ধ)", "show_stats" to "পরিসংখ্যান দেখান", "show_requests" to "রক্তের আবেদন দেখান", "show_campaigns" to "ক্যাম্পেইন দেখান",
    "show_gallery" to "গ্যালারি দেখান", "show_how" to "কীভাবে কাজ করে দেখান", "show_faq" to "FAQ দেখান", "show_donation" to "অনুদান দেখান", "show_volunteer" to "ভলান্টিয়ার দেখান"
)
private val LONG_KEYS = setOf("site_description", "site_intro", "footer_note", "about_us", "mission", "vision", "bank_details", "maintenance_message", "whatsapp_message", "site_keywords", "site_address")

@Composable
fun AdminSettingsScreen(onBack: () -> Unit) {
    val (fx, reload) = rememberFetch(Unit) { Api.get("admin_settings_get", auth = true).getJSONObject("data") }
    FxView(fx, reload) { d -> SettingsForm(d, onBack) }
}

@Composable
private fun SettingsForm(d: JSONObject, onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val text = remember { mutableStateMapOf<String, String>().apply { TEXT_LABELS.keys.forEach { put(it, d.getJSONObject("text").str(it)) } } }
    val tog = remember { mutableStateMapOf<String, Boolean>().apply { TOGGLE_LABELS.keys.forEach { put(it, d.getJSONObject("toggles").optInt(it) == 1) } } }
    var logo by remember { mutableStateOf<String?>(null) }; var fav by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    Screen("ওয়েবসাইট সেটিংস", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TEXT_LABELS.forEach { (k, label) -> Field(label, text[k] ?: "", { text[k] = it }, singleLine = k !in LONG_KEYS) }
            SectionTitle("সেকশন চালু/বন্ধ")
            TOGGLE_LABELS.forEach { (k, label) -> Row(verticalAlignment = Alignment.CenterVertically) { Text(label, Modifier.weight(1f)); Switch(tog[k] == true, { tog[k] = it }) } }
            SectionTitle("লোগো ও ফেভিকন")
            PhotoPicker("লোগো বদলান (ঐচ্ছিক)") { logo = it }
            PhotoPicker("ফেভিকন বদলান (PNG, ঐচ্ছিক)") { fav = it }
            err?.let { Text(it, color = Red) }
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true; err = null
                scope.launch {
                    try {
                        val t = JSONObject(); text.forEach { (k, v) -> t.put(k, v) }
                        val g = JSONObject(); tog.forEach { (k, v) -> g.put(k, if (v) 1 else 0) }
                        val b = JSONObject().put("text", t).put("toggles", g)
                        logo?.let { b.put("site_logo", it) }; fav?.let { b.put("site_favicon", it) }
                        toast(ctx, Api.post("admin_settings_save", b, true).optString("message")); onBack()
                    } catch (e: Exception) { err = e.message }
                    busy = false
                }
            }) { Text("সংরক্ষণ করুন") }
        }
    }
}

@Composable
fun AdminSignatureScreen(onBack: () -> Unit) {
    val (fx, reload) = rememberFetch(Unit) { Api.get("admin_signature_get", auth = true).getJSONObject("data") }
    FxView(fx, reload) { d -> SignatureForm(d, onBack) }
}

@Composable
private fun SignatureForm(d: JSONObject, onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val ic = d.getJSONObject("id_card"); val ce = d.getJSONObject("certificate")
    var n1 by remember { mutableStateOf(ic.str("name")) }; var t1 by remember { mutableStateOf(ic.str("title")) }
    var n2 by remember { mutableStateOf(ce.str("name")) }; var t2 by remember { mutableStateOf(ce.str("title")) }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    Screen("ডিজিটাল স্বাক্ষর", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("আইডি কার্ড")
            Field("স্বাক্ষরকারীর নাম", n1, { n1 = it }); Field("পদবি", t1, { t1 = it })
            SectionTitle("সার্টিফিকেট")
            Field("স্বাক্ষরকারীর নাম", n2, { n2 = it }); Field("পদবি", t2, { t2 = it })
            err?.let { Text(it, color = Red) }
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true; err = null
                scope.launch {
                    try { toast(ctx, Api.post("admin_signature_save", JSONObject().put("id_card_name", n1).put("id_card_title", t1).put("certificate_name", n2).put("certificate_title", t2), true).optString("message")); onBack() }
                    catch (e: Exception) { err = e.message }
                    busy = false
                }
            }) { Text("সংরক্ষণ করুন") }
        }
    }
}

@Composable
fun AdminSmsTemplatesScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(Unit) { Api.get("admin_sms_templates", auth = true) }
    var edit by remember { mutableStateOf<JSONObject?>(null) }; var del by remember { mutableStateOf<Int?>(null) }
    Screen("SMS টেমপ্লেট", onBack, actions = { TextButton(onClick = { edit = JSONObject() }) { Text("+ নতুন", color = Color.White) } }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FxView(fx, reload) { r ->
                val rows = r.optJSONArray("data").objs()
                if (rows.isEmpty()) Text("কোনো টেমপ্লেট নেই", color = MaterialTheme.colorScheme.onSurfaceVariant)
                rows.forEach { t ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) { Text(t.str("template_name"), fontWeight = FontWeight.Bold); Text(t.str("template_key"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                Tag(if (t.flag("is_active")) "চালু" else "বন্ধ", statusColor(if (t.flag("is_active")) "approved" else "rejected"))
                            }
                            Text(t.str("message_text"), fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { scope.runAction(ctx, "admin_sms_template_save", JSONObject().put("action", "toggle").put("id", t.optInt("id"))) { reload() } }) { Text(if (t.flag("is_active")) "বন্ধ করুন" else "চালু করুন") }
                                OutlinedButton(onClick = { edit = t }) { Text("সম্পাদনা") }
                                TextButton(onClick = { del = t.optInt("id") }) { Text("মুছুন", color = Red) }
                            }
                        }
                    }
                }
                val ph = r.optJSONArray("placeholders")
                if (ph != null) Text("ব্যবহারযোগ্য প্লেসহোল্ডার: " + (0 until ph.length()).joinToString(" ") { ph.getString(it) }, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                edit?.let { e ->
                    val keys = r.optJSONArray("keys")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
                    var key by remember(e) { mutableStateOf(e.str("template_key")) }; var name by remember(e) { mutableStateOf(e.str("template_name")) }
                    var msg by remember(e) { mutableStateOf(e.str("message_text")) }; var act by remember(e) { mutableStateOf(if (e.has("is_active")) e.flag("is_active") else true) }
                    AlertDialog(onDismissRequest = { edit = null }, title = { Text(if (e.has("id")) "টেমপ্লেট সম্পাদনা" else "নতুন টেমপ্লেট") },
                        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Dropdown("Event Key", key, keys) { key = it }
                            Field("নাম", name, { name = it }); Field("বার্তা", msg, { msg = it }, singleLine = false)
                            Row(verticalAlignment = Alignment.CenterVertically) { Text("চালু", Modifier.weight(1f)); Switch(act, { act = it }) }
                        } },
                        confirmButton = { TextButton(onClick = {
                            val b = JSONObject().put("action", "save").put("template_key", key).put("template_name", name).put("message_text", msg).put("is_active", if (act) 1 else 0)
                            if (e.has("id")) b.put("id", e.optInt("id"))
                            scope.runAction(ctx, "admin_sms_template_save", b) { edit = null; reload() }
                        }) { Text("সংরক্ষণ") } },
                        dismissButton = { TextButton(onClick = { edit = null }) { Text("বাতিল") } })
                }
            }
        }
    }
    del?.let { id -> ConfirmDialog("টেমপ্লেট মুছবেন?", "এটি স্থায়ীভাবে মুছে যাবে।", { scope.runAction(ctx, "admin_sms_template_save", JSONObject().put("action", "delete").put("id", id)) { reload() } }, { del = null }) }
}

@Composable
fun AdminSmsDashboardScreen(onBack: () -> Unit) {
    var status by rememberSaveable { mutableStateOf("") }; var search by rememberSaveable { mutableStateOf("") }; var applied by rememberSaveable { mutableStateOf("") }
    val (fx, reload) = rememberFetch(status + "|" + applied) {
        Api.get("admin_sms_dashboard", buildMap { if (status.isNotEmpty()) put("status", status); if (applied.isNotEmpty()) put("search", applied) }, true)
    }
    Screen("SMS ড্যাশবোর্ড", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("" to "সব", "sent" to "পাঠানো", "failed" to "ব্যর্থ", "blocked" to "ব্লকড", "expired" to "মেয়াদোত্তীর্ণ").forEach { (v, l) -> FilterChip(selected = status == v, onClick = { status = v }, label = { Text(l) }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(search, { search = it }, label = { Text("নম্বর / বার্তা খুঁজুন") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = { applied = search.trim() }) { Text("খুঁজুন") }
            }
            FxView(fx, reload) { r ->
                val s = r.optJSONObject("stats")
                if (s != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard("মোট", bnum(s.str("total")), Modifier.weight(1f)); StatCard("পাঠানো", bnum(s.str("sent")), Modifier.weight(1f)); StatCard("ব্যর্থ", bnum(s.str("failed")), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard("ব্লকড", bnum(s.str("blocked")), Modifier.weight(1f)); StatCard("মেয়াদোত্তীর্ণ", bnum(s.str("expired")), Modifier.weight(1f)); StatCard("খরচ (৳)", bnum(s.str("cost")), Modifier.weight(1f))
                    }
                }
                SectionTitle("ক্যাটাগরি অনুযায়ী")
                HBarList(r.optJSONArray("categories").objs().map { it.str("category") to it.optInt("total") })
                SectionTitle("সর্বশেষ লগ (${bnum(r.optInt("total_filtered"))} টির মধ্যে ১০০)")
                r.optJSONArray("data").objs().forEach { l ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            Row { Text("${l.str("recipient")} • ${l.str("category")}", Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Bold); Tag(l.str("status"), statusColor(if (l.str("status") == "sent") "approved" else "rejected")) }
                            Text(l.str("message_preview"), fontSize = 12.sp)
                            Text(l.str("created_at") + if (l.str("failure_reason").isNotEmpty()) " • ${l.str("failure_reason")}" else "", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
