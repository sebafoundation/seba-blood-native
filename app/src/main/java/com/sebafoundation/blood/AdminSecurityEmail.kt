package com.sebafoundation.blood

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun AdminSecurityHub(onBack: () -> Unit, go: (String) -> Unit) {
    val (fx, reload) = rememberFetch(Session.token) { Api.get("admin_security_overview", auth = true) }
    Screen("নিরাপত্তা ও ইমেইল", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FxView(fx, reload) { r ->
                val c = r.optJSONObject("counts") ?: JSONObject()
                SectionTitle("সিস্টেম নিরাপত্তা")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("সক্রিয় Admin Session", c.optInt("active_admin_sessions").toString(), Modifier.weight(1f)) {}
                    StatCard("সক্রিয় User Session", c.optInt("active_user_sessions").toString(), Modifier.weight(1f)) {}
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Failed Email (৭ দিন)", c.optInt("failed_emails_7d").toString(), Modifier.weight(1f)) {}
                    StatCard("Failed SMS (৭ দিন)", c.optInt("failed_sms_7d").toString(), Modifier.weight(1f)) {}
                }
            }
            MenuItem("Admin Session পরিচালনা") { go("a_security_sessions") }
            MenuItem("Admin Activity Log") { go("a_activity_logs") }
            MenuItem("Email Queue ও History") { go("a_email_center") }
            MenuItem("Email Notification Settings") { go("a_email_settings") }
            Text("ব্যাকআপ Restore এবং SMTP গোপন পাসওয়ার্ড অ্যাপের মাধ্যমে উন্মুক্ত করা হয়নি।", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

@Composable
fun AdminSecuritySessionsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val loader = rememberLoader("admin_security_sessions", auth = true)
    Screen("Admin Session", onBack) {
        PagedList(loader, "কোনো Session নেই") { r ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(r.str("name"), fontWeight = FontWeight.Bold)
                    Text("${r.str("email")} • ${r.str("role")}", fontSize = 12.sp)
                    Text("ডিভাইস: ${r.str("device_name").ifEmpty { "অজানা" }}", fontSize = 12.sp)
                    Text("সর্বশেষ ব্যবহার: ${r.str("last_used_at").ifEmpty { "—" }}", fontSize = 12.sp)
                    Tag(bn(r.str("session_status")), statusColor(r.str("session_status")))
                    if (r.str("session_status") == "active") {
                        OutlinedButton(onClick = {
                            scope.runAction(ctx, "admin_security_revoke_session", JSONObject().put("id", r.optInt("id"))) { loader.refresh() }
                        }) { Text("Session বাতিল করুন") }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminActivityLogsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val loader = rememberLoader("admin_security_activity_logs", auth = true)
    var confirmClear by remember { mutableStateOf(false) }
    Screen("Admin Activity Log", onBack, actions = {
        if (Session.isSuper) TextButton(onClick = { confirmClear = true }) { Text("Error Log পরিষ্কার", color = MaterialTheme.colorScheme.onPrimary) }
    }) {
        PagedList(loader, "কোনো Activity Log নেই") { r ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(r.str("description").ifEmpty { r.str("action") }, fontWeight = FontWeight.SemiBold)
                    Text("${r.str("admin_name")} • ${r.str("created_at")}", fontSize = 12.sp)
                    Text("Action: ${r.str("action")} • ${r.str("target_type")} #${r.str("target_id")}", fontSize = 12.sp)
                    if (r.str("ip_address").isNotEmpty()) Text("IP: ${r.str("ip_address")}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text("Error Log পরিষ্কার করবেন?") },
        text = { Text("ওয়েবসাইটের admin/security.php যে error_log ফাইলগুলো পরিষ্কার করে, একই ফাইলগুলো খালি করা হবে। এটি Admin Activity History মুছবে না।") },
        confirmButton = { TextButton(onClick = {
            confirmClear = false
            scope.launch {
                try { val res = Api.post("admin_security_clear_logs", JSONObject().put("confirm", true), true); toast(ctx, res.optString("message")); loader.refresh() }
                catch (e: Exception) { toast(ctx, e.message ?: "Error Log পরিষ্কার করা যায়নি") }
            }
        }) { Text("পরিষ্কার করুন", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("বাতিল") } }
    )
}

@Composable
fun AdminEmailCenterScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val loader = rememberLoader("admin_email_queue", auth = true)
    var testDialog by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    Screen("Email Queue ও History", onBack, actions = { TextButton(onClick = { testDialog = true }) { Text("টেস্ট ইমেইল", color = MaterialTheme.colorScheme.onPrimary) } }) {
        PagedList(loader, "কোনো Email Queue নেই") { r ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(r.str("subject"), fontWeight = FontWeight.Bold)
                    Text(r.str("recipient_email"), fontSize = 12.sp)
                    Text("${r.str("event_key")} • ${bn(r.str("status"))}", fontSize = 12.sp)
                    Text("তৈরি: ${r.str("created_at")} • Attempts: ${r.str("attempts")}", fontSize = 11.sp)
                    if (r.str("last_error").isNotEmpty()) Text("Error: ${r.str("last_error")}", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    if (r.str("status") == "failed") OutlinedButton(onClick = {
                        scope.runAction(ctx, "admin_email_retry", JSONObject().put("id", r.optInt("id"))) { loader.refresh() }
                    }) { Text("Retry") }
                }
            }
        }
    }
    if (testDialog) AlertDialog(
        onDismissRequest = { testDialog = false },
        title = { Text("টেস্ট ইমেইল Queue করুন") },
        text = { OutlinedTextField(email, { email = it }, label = { Text("প্রাপকের ইমেইল") }, singleLine = true) },
        confirmButton = { TextButton(enabled = email.contains("@"), onClick = {
            testDialog = false
            scope.launch { try { val res = Api.post("admin_email_test_queue", JSONObject().put("email", email.trim()), true); toast(ctx, res.optString("message")); loader.refresh() } catch (e: Exception) { toast(ctx, e.message ?: "ইমেইল Queue করা যায়নি") } }
        }) { Text("Queue করুন") } },
        dismissButton = { TextButton(onClick = { testDialog = false }) { Text("বাতিল") } }
    )
}

@Composable
fun AdminEmailSettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(Session.token) { Api.get("admin_email_settings_get", auth = true).getJSONObject("settings") }
    var values by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var ready by remember { mutableStateOf(false) }
    Screen("Email Notification Settings", onBack, actions = { TextButton(onClick = {
        scope.launch { try { val obj = JSONObject(); values.forEach { (k,v) -> obj.put(k,v) }; val res = Api.post("admin_email_settings_save", JSONObject().put("settings",obj), true); toast(ctx,res.optString("message")); reload() } catch(e:Exception) { toast(ctx,e.message ?: "সংরক্ষণ ব্যর্থ") } }
    }) { Text("সংরক্ষণ", color = MaterialTheme.colorScheme.onPrimary) } }) { pad ->
        FxView(fx, reload) { settings ->
            LaunchedEffect(settings) {
                val map = mutableMapOf<String,Boolean>(); val keys=settings.keys()
                while(keys.hasNext()) { val k=keys.next(); map[k]=settings.optJSONObject(k)?.optBoolean("enabled",true) ?: true }
                values=map; ready=true
            }
            Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("প্রতিটি Notification Event আলাদাভাবে চালু বা বন্ধ করতে পারবেন।", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                values.toSortedMap().forEach { (key, enabled) ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp, vertical=8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(key, Modifier.weight(1f), fontSize = 13.sp)
                            Switch(checked=enabled, enabled=ready, onCheckedChange={ checked -> values=values.toMutableMap().also { it[key]=checked } })
                        }
                    }
                }
            }
        }
    }
}
