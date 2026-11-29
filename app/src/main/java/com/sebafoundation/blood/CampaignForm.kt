package com.sebafoundation.blood

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONObject

private val STATUS_LABELS = listOf("খসড়া" to "draft", "প্রকাশিত" to "published", "সম্পন্ন" to "completed")
private fun toLocal(v: String) = v.replace(' ', 'T').take(16)

@Composable
fun AdminCampaignFormScreen(id: Int, onBack: () -> Unit) {
    if (id == 0) { CampaignForm(0, JSONObject(), onBack); return }
    val (fx, reload) = rememberFetch(id) { Api.get("admin_campaign_details", mapOf("id" to id.toString()), true).getJSONObject("data").getJSONObject("campaign") }
    FxView(fx, reload) { c -> CampaignForm(id, c, onBack) }
}

@Composable
private fun CampaignForm(id: Int, c: JSONObject, onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(c.str("title")) }; var category by remember { mutableStateOf(c.str("category")) }
    var desc by remember { mutableStateOf(c.str("description")) }; var loc by remember { mutableStateOf(c.str("location")) }
    var eventDate by remember { mutableStateOf(toLocal(c.str("event_date"))) }
    var regStart by remember { mutableStateOf(toLocal(c.str("registration_start"))) }; var regEnd by remember { mutableStateOf(toLocal(c.str("registration_end"))) }
    var status by remember { mutableStateOf(c.str("status").ifEmpty { "draft" }) }
    var featured by remember { mutableStateOf(c.flag("featured")) }; var regOpen by remember { mutableStateOf(c.flag("registration_open")) }
    var capacity by remember { mutableStateOf(c.str("capacity")) }; var cName by remember { mutableStateOf(c.str("contact_name")) }
    var cPhone by remember { mutableStateOf(c.str("contact_phone")) }; var cEmail by remember { mutableStateOf(c.str("contact_email")) }
    var image by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    Screen(if (id == 0) "নতুন ক্যাম্পেইন" else "ক্যাম্পেইন সম্পাদনা", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("ক্যাম্পেইনের নাম", title, { title = it })
            Field("ক্যাটাগরি (ঐচ্ছিক)", category, { category = it })
            Field("বিবরণ", desc, { desc = it }, singleLine = false)
            Field("স্থান", loc, { loc = it })
            DateField("ক্যাম্পেইনের তারিখ ও সময়", eventDate, true) { eventDate = it }
            if (eventDate.isNotEmpty()) TextButton(onClick = { eventDate = "" }) { Text("তারিখ মুছুন") }
            DateField("রেজিস্ট্রেশন শুরু", regStart, true) { regStart = it }
            if (regStart.isNotEmpty()) TextButton(onClick = { regStart = "" }) { Text("শুরুর তারিখ মুছুন") }
            DateField("রেজিস্ট্রেশন শেষ", regEnd, true) { regEnd = it }
            if (regEnd.isNotEmpty()) TextButton(onClick = { regEnd = "" }) { Text("শেষের তারিখ মুছুন") }
            Dropdown("স্ট্যাটাস", STATUS_LABELS.firstOrNull { it.second == status }?.first ?: "", STATUS_LABELS.map { it.first }) { l -> status = STATUS_LABELS.first { it.first == l }.second }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("বিশেষ (Featured)", Modifier.weight(1f)); Switch(featured, { featured = it }) }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("রেজিস্ট্রেশন চালু", Modifier.weight(1f)); Switch(regOpen, { regOpen = it }) }
            Field("ধারণক্ষমতা (ঐচ্ছিক)", capacity, { capacity = it.filter(Char::isDigit) }, KeyboardOptions(keyboardType = KeyboardType.Number))
            Field("যোগাযোগকারীর নাম", cName, { cName = it })
            Field("যোগাযোগের ফোন", cPhone, { cPhone = it }, KeyboardOptions(keyboardType = KeyboardType.Phone))
            Field("যোগাযোগের ইমেইল (বাধ্যতামূলক)", cEmail, { cEmail = it }, KeyboardOptions(keyboardType = KeyboardType.Email))
            PhotoPicker(if (id == 0) "ছবি (ঐচ্ছিক)" else "ছবি বদলান (ঐচ্ছিক)") { image = it }
            err?.let { Text(it, color = Red) }
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true; err = null
                scope.launch {
                    try {
                        val body = JSONObject().put("title", title).put("category", category).put("description", desc).put("location", loc)
                            .put("event_date", eventDate).put("registration_start", regStart).put("registration_end", regEnd).put("status", status)
                            .put("featured", if (featured) 1 else 0).put("registration_open", if (regOpen) 1 else 0).put("capacity", capacity)
                            .put("contact_name", cName).put("contact_phone", cPhone).put("contact_email", cEmail.trim())
                        if (id > 0) body.put("id", id)
                        image?.let { body.put("image", it) }
                        toast(ctx, Api.post("admin_campaign_save", body, true).optString("message")); onBack()
                    } catch (e: Exception) { err = e.message }
                    busy = false
                }
            }) { Text(if (id == 0) "ক্যাম্পেইন যুক্ত করুন" else "পরিবর্তন সংরক্ষণ করুন") }
        }
    }
}
