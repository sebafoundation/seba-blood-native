package com.sebafoundation.blood

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val smsSettingLabels = linkedMapOf(
    "global_enabled" to "সব SMS চালু",
    "otp_enabled" to "OTP SMS",
    "donor_registration_enabled" to "ডোনার নিবন্ধন",
    "donor_approval_enabled" to "ডোনার অনুমোদন",
    "emergency_request_enabled" to "জরুরি রক্তের আবেদন",
    "request_approval_enabled" to "আবেদন অনুমোদন",
    "donor_contact_alert_enabled" to "ডোনার যোগাযোগ সতর্কতা",
    "donation_confirmation_enabled" to "রক্তদান নিশ্চিতকরণ",
    "campaign_sms_enabled" to "ক্যাম্পেইন SMS",
    "admin_alert_enabled" to "অ্যাডমিন সতর্কতা"
)

@Composable
fun AdminSmsSettingsNative(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var sender by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var keySaved by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    fun refresh() {
        scope.launch {
            loading = true; error = ""
            try {
                val s = Api.get("admin_sms_settings_get", auth = true).getJSONObject("settings")
                val map = mutableMapOf<String, Boolean>()
                val keys = s.keys()
                while (keys.hasNext()) { val k = keys.next(); map[k] = s.optJSONObject(k)?.optBoolean("enabled", false) ?: false }
                settings = map
                val p = Api.get("admin_sms_provider_status", auth = true)
                sender = p.optString("sender_id", ""); keySaved = p.optBoolean("api_key_saved", false)
            } catch (e: Exception) { error = e.message ?: "SMS Settings লোড করা যায়নি।" }
            loading = false
        }
    }
    LaunchedEffect(Unit) { refresh() }
    Screen("SMS Settings", onBack, actions = { TextButton(onClick = { refresh() }) { Text("রিফ্রেশ", color = MaterialTheme.colorScheme.onPrimary) } }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (loading) Loading()
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            Text("SMS Event Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            smsSettingLabels.forEach { (key, label) ->
                Row(Modifier.fillMaxWidth().clickable { settings = settings + (key to !(settings[key] ?: false)) }.padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, modifier = Modifier.weight(1f))
                    Switch(checked = settings[key] ?: false, onCheckedChange = { settings = settings + (key to it) })
                }
            }
            settings.keys.filter { it.startsWith("sms_event:") }.forEach { key ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(key.removePrefix("sms_event:"), Modifier.weight(1f))
                    Switch(checked = settings[key] ?: false, onCheckedChange = { settings = settings + (key to it) })
                }
            }
            Button(enabled = !saving && settings.isNotEmpty(), onClick = {
                scope.launch {
                    saving = true
                    try {
                        val obj = JSONObject(); settings.forEach { (k,v) -> obj.put(k,v) }
                        val res = Api.post("admin_sms_settings_save", JSONObject().put("settings", obj), true)
                        toast(ctx, res.optString("message", "সংরক্ষণ হয়েছে"))
                    } catch (e: Exception) { toast(ctx, e.message ?: "সংরক্ষণ ব্যর্থ") }
                    saving = false
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(if (saving) "সংরক্ষণ হচ্ছে…" else "SMS Settings সংরক্ষণ") }
            HorizontalDivider()
            Text("SMS Provider Configuration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("API Key কখনো সার্ভার থেকে অ্যাপে ফেরত আসে না। ফাঁকা রাখলে আগের Key অপরিবর্তিত থাকবে।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(sender, { sender = it }, label = { Text("Sender ID") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(apiKey, { apiKey = it }, label = { Text(if (keySaved) "নতুন API Key (ঐচ্ছিক)" else "API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text(if (keySaved) "API Key সংরক্ষিত আছে" else "API Key এখনো সংরক্ষিত নেই", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(enabled = !saving && sender.isNotBlank(), onClick = {
                scope.launch {
                    saving = true
                    try {
                        val res = Api.post("admin_sms_provider_save", JSONObject().put("sender_id", sender).put("api_key", apiKey), true)
                        toast(ctx, res.optString("message")); apiKey = ""; refresh()
                    } catch (e: Exception) { toast(ctx, e.message ?: "Provider সেটিংস সংরক্ষণ ব্যর্থ") }
                    saving = false
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Provider সংরক্ষণ") }
        }
    }
}

@Composable
fun AdminSmsBroadcastNative(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var contentId by remember { mutableStateOf("") }
    var blood by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var upazila by remember { mutableStateOf("") }
    var available by remember { mutableStateOf(true) }
    var previewCount by remember { mutableStateOf<Int?>(null) }
    var draftId by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf<JSONArray?>(null) }
    var notice by remember { mutableStateOf("") }
    fun load() { scope.launch { try { rows = Api.get("admin_sms_broadcasts", mapOf("limit" to "30"), true).optJSONArray("data") } catch (e: Exception) { notice = e.message ?: "তালিকা লোড হয়নি" } } }
    LaunchedEffect(Unit) { load() }
    Screen("Bulk Campaign SMS", onBack, actions = { TextButton(onClick = { load() }) { Text("রিফ্রেশ", color = MaterialTheme.colorScheme.onPrimary) } }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("নতুন SMS Campaign", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(title, { title = it }, label = { Text("Campaign Title") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(message, { message = it }, label = { Text("SMS Message (সর্বোচ্চ ১০০০ অক্ষর)") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            OutlinedTextField(contentId, { contentId = it }, label = { Text("Provider-approved Content ID") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(blood, { blood = it }, label = { Text("Blood Group (যেমন A+; ফাঁকা = সব)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(district, { district = it }, label = { Text("জেলা (ঐচ্ছিক)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(upazila, { upazila = it }, label = { Text("উপজেলা (ঐচ্ছিক)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Checkbox(available, { available = it }); Text("শুধু বর্তমানে রক্তদানে প্রস্তুত ডোনার") }
            Text("প্রথমে Preview হবে। Draft তৈরি না করা পর্যন্ত SMS পাঠানো হবে না। SMS পাঠালে প্রকৃত খরচ হতে পারে।", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Button(enabled = !busy && title.isNotBlank() && message.isNotBlank() && contentId.isNotBlank(), onClick = {
                scope.launch {
                    busy = true; notice = ""
                    try {
                        val f = JSONObject().put("blood_group", blood.trim()).put("district", district.trim()).put("upazila", upazila.trim()).put("available", available)
                        val p = Api.post("admin_sms_broadcast_preview", JSONObject().put("blood_group",blood.trim()).put("district",district.trim()).put("upazila",upazila.trim()).put("available",available), true)
                        previewCount = p.optInt("recipient_count")
                        val c = Api.post("admin_sms_broadcast_create", JSONObject().put("title",title).put("message",message).put("content_id",contentId).put("filters",f), true)
                        draftId = c.optInt("id"); notice = "Draft #$draftId তৈরি হয়েছে • ${c.optInt("recipient_count")} জন Recipient"; load()
                    } catch (e: Exception) { notice = e.message ?: "Campaign তৈরি হয়নি" }
                    busy = false
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "প্রক্রিয়াধীন…" else "Preview করে Draft তৈরি") }
            if (previewCount != null) Text("Preview Recipient: $previewCount জন", fontWeight = FontWeight.Bold)
            if (notice.isNotBlank()) Text(notice, color = MaterialTheme.colorScheme.primary)
            if (draftId > 0) {
                Text("SMS পাঠানোর আগে নিশ্চিত করুন: Content ID অনুমোদিত এবং বার্তাটি সঠিক। প্রতি Batch-এ সর্বোচ্চ ৫০টি SMS পাঠানো হবে।", fontSize = 12.sp)
                Button(enabled = !busy, onClick = {
                    scope.launch { busy = true; try { val r=Api.post("admin_sms_broadcast_batch", JSONObject().put("id",draftId), true); notice = "প্রসেস: ${r.optInt("processed")} • পাঠানো: ${r.optInt("sent")} • ব্যর্থ: ${r.optInt("failed")}"; load() } catch(e:Exception) { notice=e.message ?: "SMS পাঠানো যায়নি" }; busy=false }
                }, modifier = Modifier.fillMaxWidth()) { Text("এই Campaign-এর পরবর্তী ৫০টি SMS পাঠান") }
                OutlinedButton(enabled = !busy, onClick = { scope.launch { busy=true; try { notice=Api.post("admin_sms_broadcast_stop",JSONObject().put("id",draftId),true).optString("message") ; draftId=0; load() } catch(e:Exception){notice=e.message ?: "বন্ধ করা যায়নি"}; busy=false } }, modifier = Modifier.fillMaxWidth()) { Text("Campaign বন্ধ করুন") }
            }
            HorizontalDivider()
            Text("সাম্প্রতিক Campaign", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            val data = rows
            if (data == null) Text("তালিকা লোড হচ্ছে…") else if (data.length()==0) Text("কোনো Campaign নেই") else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until data.length()) {
                    val r=data.optJSONObject(i) ?: JSONObject()
                    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("#${r.optInt("id")} • ${r.optString("title")}", fontWeight = FontWeight.Bold)
                        Text("অবস্থা: ${r.optString("status")} • মোট: ${r.optInt("recipient_count")} • পাঠানো: ${r.optInt("sent_count")}")
                        Text("ব্যর্থ: ${r.optInt("failed_count")} • Blocked: ${r.optInt("blocked_count")}", fontSize = 12.sp)
                        if (r.optString("status") in listOf("draft","sending")) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { draftId=r.optInt("id"); title=r.optString("title"); notice="Campaign #$draftId নির্বাচিত" }) { Text("নির্বাচন") }
                            TextButton(onClick = { scope.launch { try { notice=Api.post("admin_sms_broadcast_stop",JSONObject().put("id",r.optInt("id")),true).optString("message"); load() } catch(e:Exception){notice=e.message ?: "বন্ধ করা যায়নি"} } }) { Text("বন্ধ") }
                        }
                    } }
                }
            }
        }
    }
}

@Composable
fun AdminEmergencySmsNative(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var requestId by remember { mutableStateOf("") }
    var requestInfo by remember { mutableStateOf("") }
    var donors by remember { mutableStateOf<JSONArray?>(null) }
    var selected by remember { mutableStateOf(setOf<Int>()) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    Screen("Emergency SMS Matching", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(requestId, { requestId=it.filter(Char::isDigit); donors=null; selected=emptySet() }, label={Text("অনুমোদিত Blood Request ID")}, modifier=Modifier.fillMaxWidth(), keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number), singleLine=true)
            Button(enabled=!busy && requestId.isNotBlank(), onClick={
                scope.launch { busy=true; notice=""; try { val r=Api.get("admin_emergency_sms_preview",mapOf("request_id" to requestId),true); val q=r.getJSONObject("request"); requestInfo="${q.optString("blood_group")} • ${q.optString("hospital")} • ${q.optString("district")}"; donors=r.optJSONArray("data") ?: JSONArray(); selected=emptySet(); notice="${donors?.length() ?: 0} জন উপযুক্ত ডোনার পাওয়া গেছে। এখনো SMS পাঠানো হয়নি।" } catch(e:Exception){notice=e.message ?: "Preview ব্যর্থ"}; busy=false }
            }, modifier=Modifier.fillMaxWidth()) { Text("ডোনার Preview") }
            if(requestInfo.isNotBlank()) Text("আবেদন: $requestInfo", fontWeight=FontWeight.Bold)
            if(notice.isNotBlank()) Text(notice, color=MaterialTheme.colorScheme.primary)
            donors?.let { arr ->
                Text("ডোনার নির্বাচন করুন (একবারে সর্বোচ্চ ২০ জন)", style=MaterialTheme.typography.titleMedium)
                for(i in 0 until arr.length()) {
                    val d=arr.optJSONObject(i) ?: JSONObject(); val id=d.optInt("id")
                    Row(Modifier.fillMaxWidth().clickable { selected=if(id in selected) selected-id else if(selected.size<20) selected+id else selected }.padding(vertical=5.dp), verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(checked=id in selected,onCheckedChange={checked-> selected=if(checked) { if(selected.size<20) selected+id else selected } else selected-id})
                        Column(Modifier.weight(1f)) { Text(d.optString("name"),fontWeight=FontWeight.SemiBold); Text("${d.optString("phone")} • ${d.optString("upazila")}, ${d.optString("district")}",fontSize=12.sp) }
                        Text(d.optString("blood_group"),fontWeight=FontWeight.Bold)
                    }
                }
                Text("নির্বাচিত: ${selected.size}/20")
                Text("এটি বাস্তব জরুরি SMS পাঠাবে। পাঠানোর আগে আবেদন ও ডোনার নিশ্চিত করুন।", fontSize=12.sp, color=MaterialTheme.colorScheme.error)
                Button(enabled=!busy && selected.isNotEmpty(), onClick={
                    scope.launch { busy=true; try { val ids=JSONArray(); selected.forEach{ids.put(it)}; val r=Api.post("admin_emergency_sms_send",JSONObject().put("request_id",requestId.toInt()).put("donor_ids",ids),true); notice="পাঠানো: ${r.optInt("sent")} • ব্যর্থ: ${r.optInt("failed")} • বাদ: ${r.optInt("skipped_or_blocked")}"; donors=null; selected=emptySet() } catch(e:Exception){notice=e.message ?: "SMS পাঠানো যায়নি"}; busy=false }
                }, modifier=Modifier.fillMaxWidth()) { Text(if(busy) "অপেক্ষা করুন…" else "নির্বাচিত ডোনারদের SMS পাঠান") }
            }
        }
    }
}
