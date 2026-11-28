package com.sebafoundation.blood

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun LogoutAction() {
    val scope = rememberCoroutineScope()
    IconButton(onClick = { scope.launch { Api.logout() } }) { Icon(Icons.AutoMirrored.Filled.ExitToApp, "লগআউট") }
}

@Composable
fun MenuItem(label: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Text(label, Modifier.padding(16.dp), fontSize = 16.sp)
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Card(modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Column(Modifier.padding(14.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Red)
            Text(label, fontSize = 12.sp)
        }
    }
}

@Composable
fun MemberHome(go: (String) -> Unit) {
    val (fx, reload) = rememberFetch(Session.token) { Api.get("donor_dashboard", auth = true).getJSONObject("data") }
    Screen("আমার অ্যাকাউন্ট", actions = { LogoutAction() }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("স্বাগতম, ${Session.name}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            FxView(fx, reload) { d ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("রক্তদান", d.str("approved_donations").ifEmpty { "0" }, Modifier.weight(1f))
                    StatCard("চলমান অনুরোধ", d.str("active_assignments").ifEmpty { "0" }, Modifier.weight(1f))
                    StatCard("অপঠিত", d.str("unread_notifications").ifEmpty { "0" }, Modifier.weight(1f)) { go("m_notif") }
                }
            }
            MenuItem("আমার প্রোফাইল") { go("m_profile") }
            MenuItem("রক্তদানের অনুরোধ (Assignments)") { go("m_assign") }
            MenuItem("রক্তদানের ইতিহাস") { go("m_history") }
            MenuItem("নোটিফিকেশন") { go("m_notif") }
            MenuItem("ভলান্টিয়ার হিসেবে আবেদন") { go("m_volunteer") }
        }
    }
}

@Composable
fun AssignmentsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val loader = rememberLoader("donor_assignments", auth = true)
    var confirm by remember { mutableStateOf<Pair<Int, String>?>(null) }
    Screen("রক্তদানের অনুরোধ", onBack) { pad ->
        Box(Modifier.padding(pad)) {
            PagedList(loader, "কোনো অনুরোধ নেই") { a ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BloodBadge(a.str("blood_group"))
                            Column(Modifier.weight(1f)) {
                                Text(a.str("patient_name"), fontWeight = FontWeight.Bold)
                                Text("${a.str("hospital")} • ${a.str("upazila")}, ${a.str("district")}", fontSize = 13.sp)
                            }
                            Tag(bn(a.str("assignment_status")), statusColor(a.str("assignment_status")))
                        }
                        Text("প্রয়োজন: ${a.str("needed_date")} • ${a.str("units")} ব্যাগ", fontSize = 13.sp)
                        if (a.str("assignment_status") == "assigned") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { confirm = a.optInt("assignment_id") to "accepted" }) { Text("গ্রহণ করুন") }
                                OutlinedButton(onClick = { confirm = a.optInt("assignment_id") to "rejected" }) { Text("প্রত্যাখ্যান") }
                            }
                        }
                    }
                }
            }
        }
    }
    confirm?.let { (id, resp) ->
        ConfirmDialog("নিশ্চিত করুন", if (resp == "accepted") "এই অনুরোধ গ্রহণ করবেন?" else "এই অনুরোধ প্রত্যাখ্যান করবেন?",
            { scope.runAction(ctx, "assignment_respond", JSONObject().put("assignment_id", id).put("response", resp)) { loader.refresh() } },
            { confirm = null })
    }
}

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val loader = rememberLoader("donor_blood_history", auth = true)
    Screen("রক্তদানের ইতিহাস", onBack) { pad ->
        Box(Modifier.padding(pad)) {
            PagedList(loader, "এখনো কোনো রক্তদান নেই") { h ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(h.str("donation_date"), fontWeight = FontWeight.Bold)
                            Text("${h.str("units")} ব্যাগ", fontSize = 13.sp)
                            if (h.str("admin_note").isNotEmpty()) Text(h.str("admin_note"), fontSize = 12.sp, color = Color.Gray)
                        }
                        Tag(bn(h.str("status")), statusColor(h.str("status")))
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val loader = rememberLoader("notifications_list", auth = true)
    Screen("নোটিফিকেশন", onBack) { pad ->
        Box(Modifier.padding(pad)) {
            PagedList(loader, "কোনো নোটিফিকেশন নেই") { n ->
                val unread = !n.flag("is_read")
                Card(Modifier.fillMaxWidth().clickable(enabled = unread) {
                    scope.launch {
                        try { Api.post("notification_mark_read", JSONObject().put("id", n.optInt("id")), true); loader.refresh() } catch (_: Exception) {}
                    }
                }, colors = CardDefaults.cardColors(containerColor = if (unread) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(n.str("title"), fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal)
                        Text(n.str("message"), fontSize = 13.sp)
                        Text(n.str("created_at"), fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(Session.token) { Api.get("donor_profile", auth = true).optJSONObject("data") ?: JSONObject() }
    Screen("আমার প্রোফাইল", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FxView(fx, reload) { p ->
                if (p.str("blood_group").isEmpty()) {
                    Text("আপনার ডোনার প্রোফাইল নেই। ডোনার হিসেবে নিবন্ধন করতে ওয়েবসাইটের নিবন্ধন পেজ ব্যবহার করুন।")
                    KeyValueCard(p, setOf("photo", "photo_url", "verified", "available", "created_at", "detailed_address"))
                } else {
                    var name by remember { mutableStateOf(p.str("name")) }
                    var email by remember { mutableStateOf(p.str("email")) }
                    var phone by remember { mutableStateOf(p.str("phone")) }
                    var blood by remember { mutableStateOf(p.str("blood_group")) }
                    var div by remember { mutableStateOf(p.str("division")) }
                    var dist by remember { mutableStateOf(p.str("district")) }
                    var upa by remember { mutableStateOf(p.str("upazila")) }
                    var addr by remember { mutableStateOf(p.str("detailed_address")) }
                    var avail by remember { mutableStateOf(p.flag("available")) }
                    var busy by remember { mutableStateOf(false) }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Avatar(p.str("photo_url"), 64.dp)
                        Tag(if (p.flag("verified")) "যাচাইকৃত ডোনার" else "যাচাই অপেক্ষমাণ", statusColor(if (p.flag("verified")) "approved" else "pending"))
                    }
                    Field("নাম", name, { name = it })
                    Field("ইমেইল", email, { email = it }, KeyboardOptions(keyboardType = KeyboardType.Email))
                    Field("ফোন", phone, { phone = it }, KeyboardOptions(keyboardType = KeyboardType.Phone))
                    Dropdown("রক্তের গ্রুপ", blood, BLOOD_GROUPS) { blood = it }
                    Text("রক্তের গ্রুপ বদলালে অ্যাডমিন আবার যাচাই না করা পর্যন্ত ভেরিফিকেশন স্থগিত থাকবে।", fontSize = 12.sp, color = Color.Gray)
                    LocationPicker(div, dist, upa, false) { d, di, u -> div = d; dist = di; upa = u }
                    Field("বিস্তারিত ঠিকানা", addr, { addr = it }, singleLine = false)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("রক্তদানে প্রস্তুত", Modifier.weight(1f)); Switch(avail, { avail = it })
                    }
                    Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                        busy = true
                        scope.launch {
                            try {
                                val r = Api.post("donor_profile_update", JSONObject().put("name", name).put("email", email).put("phone", phone)
                                    .put("blood_group", blood).put("division", div).put("district", dist).put("upazila", upa)
                                    .put("detailed_address", addr).put("available", if (avail) 1 else 0), true)
                                toast(ctx, r.optString("message")); reload()
                            } catch (e: Exception) { toast(ctx, e.message ?: "ব্যর্থ") }
                            busy = false
                        }
                    }) { Text("সংরক্ষণ করুন") }
                }
            }
        }
    }
}

@Composable
fun VolunteerApplyScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var div by remember { mutableStateOf("") }; var dist by remember { mutableStateOf("") }; var upa by remember { mutableStateOf("") }
    var skills by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    Screen("ভলান্টিয়ার আবেদন", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LocationPicker(div, dist, upa, false) { d, di, u -> div = d; dist = di; upa = u }
            Field("দক্ষতা / আগ্রহ", skills, { skills = it }, singleLine = false)
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true
                scope.launch {
                    try {
                        val r = Api.post("volunteer_apply", JSONObject().put("division", div).put("district", dist).put("upazila", upa).put("skills", skills), true)
                        toast(ctx, r.optString("message")); onBack()
                    } catch (e: Exception) { toast(ctx, e.message ?: "ব্যর্থ") }
                    busy = false
                }
            }) { Text("আবেদন জমা দিন") }
        }
    }
}

@Composable
fun ApplicantHome() {
    val ctx = LocalContext.current
    val (fx, reload) = rememberFetch(Session.token) { Api.get("applicant_me", auth = true).getJSONObject("application") }
    val loader = rememberLoader("applicant_donors", auth = true)
    Screen("ডোনারের তালিকা", actions = { LogoutAction() }) { pad ->
        Box(Modifier.padding(pad)) {
            PagedList(loader, "এই মুহূর্তে মিলছে এমন কোনো ডোনার নেই", header = {
                FxView(fx, reload) { a ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            BloodBadge(a.str("blood_group"), 52.dp)
                            Column {
                                Text("${a.str("units")} ব্যাগ • ${a.str("needed_date")}", fontWeight = FontWeight.Bold)
                                Text("${a.str("hospital")}, ${a.str("upazila")}, ${a.str("district")}", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }) { d ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Avatar(mediaUrl(d.str("donor_photo").ifEmpty { d.str("user_photo") }))
                        Column(Modifier.weight(1f)) {
                            Text(d.str("name"), fontWeight = FontWeight.Bold)
                            Text("${d.str("upazila")}, ${d.str("district")}", fontSize = 13.sp, color = Color.Gray)
                            Text(d.str("phone"), fontSize = 14.sp)
                        }
                        Button(onClick = { dial(ctx, d.str("phone")) }) { Text("কল") }
                    }
                }
            }
        }
    }
}
