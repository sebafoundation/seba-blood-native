package com.sebafoundation.blood

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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

private fun memberLabel(m: JSONObject) = "${m.str("name")} • ${m.str("phone")} [#${m.optInt("id")}]"
private fun memberId(label: String) = label.substringAfterLast("[#", "").removeSuffix("]").toIntOrNull() ?: 0

@Composable
fun AdminDonorFormScreen(id: Int, onBack: () -> Unit) {
    if (id == 0) { DonorForm(0, JSONObject(), onBack); return }
    val (fx, reload) = rememberFetch(id) { Api.get("admin_donor_details", mapOf("id" to id.toString()), true).getJSONObject("data").getJSONObject("donor") }
    FxView(fx, reload) { d -> DonorForm(id, d, onBack) }
}

@Composable
private fun DonorForm(id: Int, d: JSONObject, onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (mem, memReload) = rememberFetch(id) { if (id == 0) Api.get("admin_donor_members", auth = true).optJSONArray("data").objs() else emptyList() }
    var member by remember { mutableStateOf("") }
    var name by remember { mutableStateOf(d.str("name")) }; var phone by remember { mutableStateOf(d.str("phone")) }; var email by remember { mutableStateOf(d.str("email")) }
    var blood by remember { mutableStateOf(d.str("blood_group")) }
    var div by remember { mutableStateOf(d.str("division")) }; var dist by remember { mutableStateOf(d.str("district")) }; var upa by remember { mutableStateOf(d.str("upazila")) }
    var last by remember { mutableStateOf(d.str("last_donation_date")) }; var avail by remember { mutableStateOf(if (id == 0) true else d.flag("available")) }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    Screen(if (id == 0) "ডোনার যুক্ত করুন" else "ডোনার সম্পাদনা", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (id == 0) {
                FxView(mem, memReload) { list ->
                    if (list.isEmpty()) Text("ডোনার প্রোফাইল নেই এমন কোনো ডোনার-সদস্য পাওয়া যায়নি।", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Dropdown("সদস্য নির্বাচন", member, list.map(::memberLabel)) { member = it }
                }
            } else {
                Field("নাম", name, { name = it })
                Field("ফোন", phone, { phone = it }, KeyboardOptions(keyboardType = KeyboardType.Phone))
                Field("ইমেইল", email, { email = it }, KeyboardOptions(keyboardType = KeyboardType.Email))
            }
            Dropdown("রক্তের গ্রুপ", blood, BLOOD_GROUPS) { blood = it }
            LocationPicker(div, dist, upa, false) { a, b, c -> div = a; dist = b; upa = c }
            DateField("সর্বশেষ রক্তদানের তারিখ (ঐচ্ছিক)", last, false) { last = it }
            if (last.isNotEmpty()) TextButton(onClick = { last = "" }) { Text("তারিখ মুছুন") }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("রক্তদানে প্রস্তুত", Modifier.weight(1f)); Switch(avail, { avail = it }) }
            err?.let { Text(it, color = Red) }
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true; err = null
                scope.launch {
                    try {
                        val body = JSONObject().put("blood_group", blood).put("division", div).put("district", dist).put("upazila", upa).put("last_donation_date", last).put("available", if (avail) 1 else 0)
                        val r = if (id == 0) Api.post("admin_donor_create", body.put("user_id", memberId(member)), true)
                        else Api.post("admin_donor_update", body.put("id", id).put("name", name).put("phone", phone.trim()).put("email", email.trim()), true)
                        toast(ctx, r.optString("message")); onBack()
                    } catch (e: Exception) { err = e.message }
                    busy = false
                }
            }) { Text(if (id == 0) "ডোনার যুক্ত করুন" else "পরিবর্তন সংরক্ষণ") }
        }
    }
}

@Composable
fun AdminVolunteerFormScreen(id: Int, onBack: () -> Unit) {
    if (id == 0) { VolunteerForm(0, JSONObject(), onBack); return }
    val (fx, reload) = rememberFetch(id) { Api.get("admin_volunteer_details", mapOf("id" to id.toString()), true).getJSONObject("data") }
    FxView(fx, reload) { v -> VolunteerForm(id, v, onBack) }
}

@Composable
private fun VolunteerForm(id: Int, v: JSONObject, onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (mem, memReload) = rememberFetch(id) { if (id == 0) Api.get("admin_volunteer_members", auth = true).optJSONArray("data").objs() else emptyList() }
    var member by remember { mutableStateOf("") }
    var name by remember { mutableStateOf(v.str("name")) }; var phone by remember { mutableStateOf(v.str("phone")) }; var email by remember { mutableStateOf(v.str("email")) }
    var div by remember { mutableStateOf(v.str("division")) }; var dist by remember { mutableStateOf(v.str("district")) }; var upa by remember { mutableStateOf(v.str("upazila")) }
    var skills by remember { mutableStateOf(v.str("skills")) }; var status by remember { mutableStateOf(v.str("status").ifEmpty { "pending" }) }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    val labels = listOf("অপেক্ষমাণ" to "pending", "অনুমোদিত" to "approved", "প্রত্যাখ্যাত" to "rejected")
    Screen(if (id == 0) "ভলান্টিয়ার যুক্ত করুন" else "ভলান্টিয়ার সম্পাদনা", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (id == 0) {
                FxView(mem, memReload) { list ->
                    if (list.isEmpty()) Text("ভলান্টিয়ার প্রোফাইল নেই এমন কোনো ভলান্টিয়ার-সদস্য পাওয়া যায়নি।", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Dropdown("সদস্য নির্বাচন", member, list.map(::memberLabel)) { member = it }
                }
            } else {
                Field("নাম", name, { name = it })
                Field("ফোন", phone, { phone = it }, KeyboardOptions(keyboardType = KeyboardType.Phone))
                Field("ইমেইল", email, { email = it }, KeyboardOptions(keyboardType = KeyboardType.Email))
            }
            LocationPicker(div, dist, upa, true) { a, b, c -> div = a; dist = b; upa = c }
            Field("দক্ষতা", skills, { skills = it }, singleLine = false)
            Dropdown("স্ট্যাটাস", labels.firstOrNull { it.second == status }?.first ?: "", labels.map { it.first }) { l -> status = labels.first { it.first == l }.second }
            err?.let { Text(it, color = Red) }
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true; err = null
                scope.launch {
                    try {
                        val body = JSONObject().put("division", div).put("district", dist).put("upazila", upa).put("skills", skills).put("status", status)
                        val r = if (id == 0) Api.post("admin_volunteer_create", body.put("user_id", memberId(member)), true)
                        else Api.post("admin_volunteer_update", body.put("id", id).put("name", name).put("phone", phone.trim()).put("email", email.trim()), true)
                        toast(ctx, r.optString("message")); onBack()
                    } catch (e: Exception) { err = e.message }
                    busy = false
                }
            }) { Text(if (id == 0) "যুক্ত করুন" else "পরিবর্তন সংরক্ষণ") }
        }
    }
}

@Composable
fun AdminRequestFormScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var patient by remember { mutableStateOf("") }; var blood by remember { mutableStateOf("") }; var units by remember { mutableStateOf("1") }
    var hospital by remember { mutableStateOf("") }; var div by remember { mutableStateOf("") }; var dist by remember { mutableStateOf("") }; var upa by remember { mutableStateOf("") }
    var needed by remember { mutableStateOf("") }; var phone by remember { mutableStateOf("") }; var email by remember { mutableStateOf("") }; var pin by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }; var photo by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    Screen("নতুন রক্তের আবেদন", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("রোগীর নাম", patient, { patient = it })
            Dropdown("রক্তের গ্রুপ", blood, BLOOD_GROUPS) { blood = it }
            Field("কত ব্যাগ (১–২০)", units, { units = it.filter(Char::isDigit) }, KeyboardOptions(keyboardType = KeyboardType.Number))
            Field("হাসপাতাল", hospital, { hospital = it })
            LocationPicker(div, dist, upa, false) { a, b, c -> div = a; dist = b; upa = c }
            DateField("রক্ত প্রয়োজনের তারিখ ও সময়", needed, true) { needed = it }
            Field("যোগাযোগের ফোন", phone, { phone = it }, KeyboardOptions(keyboardType = KeyboardType.Phone))
            Field("ইমেইল (ঐচ্ছিক)", email, { email = it }, KeyboardOptions(keyboardType = KeyboardType.Email))
            Field("আবেদনকারীর PIN (৪–৬ সংখ্যা)", pin, { pin = it }, KeyboardOptions(keyboardType = KeyboardType.NumberPassword), password = true)
            Field("রোগীর সমস্যা / কেন রক্ত দরকার", details, { details = it }, singleLine = false)
            PhotoPicker("রোগীর ছবি (ঐচ্ছিক)") { photo = it }
            err?.let { Text(it, color = Red) }
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true; err = null
                scope.launch {
                    try {
                        val b = JSONObject().put("patient_name", patient).put("blood_group", blood).put("units", units).put("hospital", hospital).put("division", div).put("district", dist)
                            .put("upazila", upa).put("needed_date", needed).put("contact_phone", phone).put("email", email.trim()).put("access_pin", pin).put("details", details)
                        photo?.let { b.put("patient_photo", it) }
                        toast(ctx, Api.post("admin_request_create", b, true).optString("message")); onBack()
                    } catch (e: Exception) { err = e.message }
                    busy = false
                }
            }) { Text("আবেদন সংরক্ষণ করুন") }
        }
    }
}

@Composable
fun AdminDonationReportsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var status by rememberSaveable { mutableStateOf("pending") }
    val loader = rememberLoader("admin_donation_reports", if (status.isEmpty()) emptyMap() else mapOf("status" to status), true)
    var reject by remember { mutableStateOf<Int?>(null) }; var approve by remember { mutableStateOf<Int?>(null) }
    Screen("রক্তদানের রিপোর্ট", onBack) { pad ->
        Box(Modifier.padding(pad)) {
            PagedList(loader, "কোনো রিপোর্ট নেই", header = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("pending" to "অপেক্ষমাণ", "approved" to "অনুমোদিত", "rejected" to "বাতিল", "" to "সব").forEach { (v, l) -> FilterChip(selected = status == v, onClick = { status = v }, label = { Text(l) }) }
                }
            }) { r ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BloodBadge(r.str("blood_group"), 38.dp)
                            Column(Modifier.weight(1f)) {
                                Text(r.str("donor_name"), fontWeight = FontWeight.Bold)
                                Text("${r.str("donation_date")} • ${bnum(r.str("units"))} ব্যাগ • ${r.str("donor_phone")}", fontSize = 12.sp)
                                if (r.str("patient_name").isNotEmpty()) Text("আবেদন: ${r.str("patient_name")} • ${r.str("hospital")}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Tag(bn(r.str("status")), statusColor(r.str("status")))
                        }
                        if (r.str("admin_note").isNotEmpty()) Text("নোট: ${r.str("admin_note")}", fontSize = 12.sp)
                        if (r.str("status") == "pending") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { approve = r.optInt("id") }) { Text("অনুমোদন") }
                            OutlinedButton(onClick = { reject = r.optInt("id") }) { Text("বাতিল") }
                        }
                    }
                }
            }
        }
    }
    approve?.let { id -> ConfirmDialog("রিপোর্ট অনুমোদন", "ডোনারের সর্বশেষ রক্তদানের তারিখ আপডেট হবে এবং আবেদনের ব্যাগ পূর্ণ হলে আবেদন স্বয়ংক্রিয়ভাবে সম্পন্ন হবে।", {
        scope.runAction(ctx, "admin_donation_report_action", JSONObject().put("donation_id", id).put("action", "approve")) { loader.refresh() } }, { approve = null }) }
    reject?.let { id -> NoteDialog("রিপোর্ট বাতিল", "মন্তব্য (ঐচ্ছিক)", false, { n ->
        scope.runAction(ctx, "admin_donation_report_action", JSONObject().put("donation_id", id).put("action", "reject").put("note", n)) { loader.refresh() } }) { reject = null } }
}

@Composable
fun AdminProfileScreen(onBack: () -> Unit, onPassword: () -> Unit) {
    val (fx, reload) = rememberFetch(Unit) { Api.get("admin_me", auth = true).getJSONObject("admin") }
    FxView(fx, reload) { a -> AdminProfileForm(a, onBack, onPassword) }
}

@Composable
private fun AdminProfileForm(a: JSONObject, onBack: () -> Unit, onPassword: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(a.str("name")) }; var email by remember { mutableStateOf(a.str("email")) }; var phone by remember { mutableStateOf(a.str("phone")) }
    var photo by remember { mutableStateOf<String?>(null) }; var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    Screen("আমার প্রোফাইল", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("নাম", name, { name = it })
            Field("ইমেইল", email, { email = it }, KeyboardOptions(keyboardType = KeyboardType.Email))
            Field("মোবাইল", phone, { phone = it }, KeyboardOptions(keyboardType = KeyboardType.Phone))
            PhotoPicker("প্রোফাইল ছবি বদলান (ঐচ্ছিক)") { photo = it }
            err?.let { Text(it, color = Red) }
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true; err = null
                scope.launch {
                    try {
                        val b = JSONObject().put("name", name).put("email", email.trim()).put("phone", phone.trim()); photo?.let { b.put("photo", it) }
                        toast(ctx, Api.post("admin_profile_update", b, true).optString("message")); onBack()
                    } catch (e: Exception) { err = e.message }
                    busy = false
                }
            }) { Text("সংরক্ষণ করুন") }
            OutlinedButton(onClick = onPassword, modifier = Modifier.fillMaxWidth()) { Text("পাসওয়ার্ড পরিবর্তন") }
        }
    }
}
