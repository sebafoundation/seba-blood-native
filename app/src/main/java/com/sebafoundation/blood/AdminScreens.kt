package com.sebafoundation.blood

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun AdminHome(go: (String) -> Unit) {
    val (fx, reload) = rememberFetch(Session.token) { Api.get("admin_dashboard", auth = true).getJSONObject("counts") }
    Screen("অ্যাডমিন প্যানেল", actions = { LogoutAction() }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("স্বাগতম, ${Session.name}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            FxView(fx, reload) { c ->
                val stats = listOf(
                    Triple("ডোনার", "donors", "a_list/donors"), Triple("অপেক্ষমাণ আবেদন", "pending_requests", "a_list/requests"),
                    Triple("অনুমোদিত আবেদন", "approved_requests", "a_list/requests"), Triple("ভলান্টিয়ার", "volunteers", "a_list/volunteers"),
                    Triple("ক্যাম্পেইন", "campaigns", "a_list/campaigns"), Triple("বার্তা", "messages", "a_list/messages")
                )
                stats.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (label, key, route) ->
                            StatCard(label, c.str(key).ifEmpty { "—" }, Modifier.weight(1f)) { go(route) }
                        }
                    }
                }
            }
            MenuItem("ডোনার") { go("a_list/donors") }
            MenuItem("রক্তের আবেদন") { go("a_list/requests") }
            MenuItem("ভলান্টিয়ার") { go("a_list/volunteers") }
            MenuItem("ক্যাম্পেইন") { go("a_list/campaigns") }
            MenuItem("অনুদান") { go("a_list/donations") }
            MenuItem("যোগাযোগের বার্তা") { go("a_list/messages") }
            MenuItem("গ্যালারি") { go("a_list/gallery") }
            MenuItem("ক্যাম্পেইন নিবন্ধন") { go("a_regs/0") }
            MenuItem("Bulk Campaign Email") { go("a_bulk_email") }
            MenuItem("ডিজিটাল আইডি কার্ড") { go("a_idcards") }
            MenuItem("সার্টিফিকেট") { go("a_certs") }
            MenuItem("রক্তদানের রিপোর্ট (অনুমোদন)") { go("a_donreports") }
            MenuItem("রিপোর্ট") { go("a_reports") }
            if (Session.isSuper) MenuItem("ভিজিটর রিপোর্ট") { go("a_visitors") }
            MenuItem("ডিজিটাল স্বাক্ষর (আইডি কার্ড/সার্টিফিকেট)") { go("a_signature") }
            MenuItem("ইউজার ম্যানেজমেন্ট") { go("a_users") }
            if (Session.isSuper) {
                MenuItem("অ্যাডমিন ম্যানেজমেন্ট") { go("a_admins") }
                MenuItem("ওয়েবসাইট সেটিংস") { go("a_settings") }
                MenuItem("SMS টেমপ্লেট") { go("a_smstpl") }
                MenuItem("SMS ড্যাশবোর্ড") { go("a_smsdash") }
                MenuItem("SMS Settings ও Provider") { go("a_sms_settings") }
                MenuItem("নিরাপত্তা ও ইমেইল ব্যবস্থাপনা") { go("a_security") }
                MenuItem("Backup Management") { go("a_backup") }
            }
            MenuItem("Bulk Campaign SMS") { go("a_sms_broadcast") }
            MenuItem("Emergency SMS Matching") { go("a_emergency_sms") }
            MenuItem("আমার প্রোফাইল ও পাসওয়ার্ড") { go("a_profile") }
        }
    }
}

@Composable
fun AdminListScreen(kind: String, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val action = mapOf(
        "donors" to "admin_donors_list", "requests" to "admin_requests_list", "volunteers" to "admin_volunteers_list",
        "campaigns" to "admin_campaigns_list", "donations" to "admin_donations_list",
        "messages" to "admin_messages_list", "gallery" to "admin_gallery_list"
    )[kind] ?: "admin_donors_list"
    val title = mapOf("donors" to "ডোনার", "requests" to "রক্তের আবেদন", "volunteers" to "ভলান্টিয়ার", "campaigns" to "ক্যাম্পেইন",
        "donations" to "অনুদান", "messages" to "বার্তা", "gallery" to "গ্যালারি")[kind] ?: ""
    var donorSearch by remember(kind) { mutableStateOf("") }
    var donorBloodGroup by remember(kind) { mutableStateOf("") }
    var donorDivision by remember(kind) { mutableStateOf("") }
    var donorDistrict by remember(kind) { mutableStateOf("") }
    var donorUpazila by remember(kind) { mutableStateOf("") }
    var donorAvailability by remember(kind) { mutableStateOf("") }
    var donorVerification by remember(kind) { mutableStateOf("") }
    // Donor search keeps one loader instance; Search/Clear explicitly replace its
    // query parameters and reload, so the old list cannot remain on screen.
    val loader = rememberLoader(action, auth = true)
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var rejectId by remember { mutableStateOf<Int?>(null) }; var deleteId by remember { mutableStateOf<Int?>(null) }
    var donorDeleteId by remember { mutableStateOf<Int?>(null) }
    var confirmAll by remember { mutableStateOf(false) }; var uploading by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            uploading = true
            try {
                val arr = JSONArray()
                withContext(Dispatchers.IO) { uris.take(10).forEach { u -> encodeImage(ctx, u)?.let { arr.put(it) } } }
                if (arr.length() == 0) toast(ctx, "ছবি পড়া যায়নি।")
                else { toast(ctx, Api.post("admin_gallery_upload", JSONObject().put("photos", arr), true).optString("message")); loader.refresh() }
            } catch (e: Exception) { toast(ctx, e.message ?: "আপলোড ব্যর্থ") }
            uploading = false
        }
    }
    val galleryAct: (Int, String, String) -> Unit = { id, a, note -> scope.runAction(ctx, "admin_gallery_action", JSONObject().put("id", id).put("action", a).put("note", note)) { loader.refresh() } }
    Screen(title, onBack, actions = {
        if (kind == "campaigns") TextButton(onClick = { onOpen("a_campaign_form/0") }) { Text("+ নতুন", color = Color.White) }
        if (kind == "donors") TextButton(onClick = { onOpen("a_donor_form/0") }) { Text("+ নতুন", color = Color.White) }
        if (kind == "volunteers") TextButton(onClick = { onOpen("a_volunteer_form/0") }) { Text("+ নতুন", color = Color.White) }
        if (kind == "requests") TextButton(onClick = { onOpen("a_request_form") }) { Text("+ নতুন", color = Color.White) }
        if (kind == "gallery") {
            TextButton(enabled = !uploading, onClick = { picker.launch("image/*") }) { Text(if (uploading) "আপলোড হচ্ছে…" else "আপলোড", color = Color.White) }
            TextButton(onClick = { confirmAll = true }) { Text("সব অনুমোদন", color = Color.White) }
        }
        TextButton(onClick = { loader.refresh() }) { Text("রিফ্রেশ", color = Color.White) }
    }) { pad ->
        Box(Modifier.padding(pad)) {
            PagedList(
                loader,
                header = if (kind == "donors") ({
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionTitle("ডোনার Search & Filter")
                                Field("নাম / মোবাইল / ইমেইল", donorSearch, { donorSearch = it })
                                Dropdown("রক্তের গ্রুপ", donorBloodGroup,
                                    listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-"), "সব গ্রুপ") {
                                    donorBloodGroup = it
                                }
                                LocationPicker(donorDivision, donorDistrict, donorUpazila, true) { d, di, up ->
                                    donorDivision = d.takeUnless { it == "সব" } ?: ""
                                    donorDistrict = di.takeUnless { it == "সব" } ?: ""
                                    donorUpazila = up.takeUnless { it == "সব" } ?: ""
                                }
                                Dropdown("রক্তদানের প্রাপ্যতা", donorAvailability,
                                    listOf("রক্তদানে প্রস্তুত", "এই মুহূর্তে অনুপলব্ধ"), "সব অবস্থা") {
                                    donorAvailability = when (it) {
                                        "রক্তদানে প্রস্তুত" -> "1"
                                        "এই মুহূর্তে অনুপলব্ধ" -> "0"
                                        else -> ""
                                    }
                                }
                                Dropdown("যাচাইকরণ", donorVerification,
                                    listOf("যাচাইকৃত", "যাচাই বাকি"), "সব") {
                                    donorVerification = when (it) {
                                        "যাচাইকৃত" -> "1"
                                        "যাচাই বাকি" -> "0"
                                        else -> ""
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        val f = linkedMapOf<String, String>()
                                        if (donorSearch.isNotBlank()) f["search"] = donorSearch.trim()
                                        if (donorBloodGroup.isNotBlank()) f["blood_group"] = donorBloodGroup
                                        if (donorDivision.isNotBlank()) f["division"] = donorDivision
                                        if (donorDistrict.isNotBlank()) f["district"] = donorDistrict
                                        if (donorUpazila.isNotBlank()) f["upazila"] = donorUpazila
                                        if (donorAvailability.isNotBlank()) f["availability"] = donorAvailability
                                        if (donorVerification.isNotBlank()) f["verification"] = donorVerification
                                        loader.applyParamsAndRefresh(f)
                                    }, modifier = Modifier.weight(1f)) { Text("Search") }
                                    OutlinedButton(onClick = {
                                        donorSearch = ""; donorBloodGroup = ""; donorDivision = ""
                                        donorDistrict = ""; donorUpazila = ""; donorAvailability = ""
                                        donorVerification = ""
                                        loader.applyParamsAndRefresh(emptyMap())
                                    }, modifier = Modifier.weight(1f)) { Text("Clear") }
                                }
                            }
                        }
                        loader.stats?.let { st ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatCard("মোট ডোনার", st.optString("total", "0"), Modifier.weight(1f)) {}
                                StatCard("যাচাইকৃত", st.optString("verified", "0"), Modifier.weight(1f)) {}
                                StatCard("প্রস্তুত", st.optString("available", "0"), Modifier.weight(1f)) {}
                            }
                            Text("ফিল্টারে পাওয়া গেছে: ${st.optString("filtered", loader.totalCount.toString())} জন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }) else null
            ) { r ->
                val id = r.optInt("id")
                val openable = kind in setOf("donors", "requests", "volunteers", "campaigns", "messages")
                Card(Modifier.fillMaxWidth().then(if (openable) Modifier.clickableCard { onOpen("a_${kind.dropLast(1)}/$id") } else Modifier)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        when (kind) {
                            "donors" -> {
                                BloodBadge(r.str("blood_group"))
                                Column(Modifier.weight(1f)) {
                                    Text(r.str("name"), fontWeight = FontWeight.Bold)
                                    Text("${r.str("phone")} • ${r.str("upazila")}, ${r.str("district")}", fontSize = 13.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Tag(if (r.flag("verified")) "যাচাইকৃত" else "যাচাই বাকি", statusColor(if (r.flag("verified")) "approved" else "pending"))
                                        Tag(if (r.flag("available")) "রক্তদানে প্রস্তুত" else "অপ্রস্তুত", statusColor(if (r.flag("available")) "approved" else "pending"))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        TextButton(onClick = { onOpen("a_donor/$id") }) { Text("View") }
                                        TextButton(onClick = { onOpen("a_donor_form/$id") }) { Text("Edit") }
                                        TextButton(onClick = {
                                            scope.runAction(ctx, "admin_donor_set_flags",
                                                JSONObject().put("id", id).put("field", "verified")
                                                    .put("value", if (r.flag("verified")) 0 else 1)
                                            ) { loader.refresh() }
                                        }) { Text(if (r.flag("verified")) "Unverify" else "Verify") }
                                        TextButton(onClick = {
                                            scope.runAction(ctx, "admin_donor_set_flags",
                                                JSONObject().put("id", id).put("field", "available")
                                                    .put("value", if (r.flag("available")) 0 else 1)
                                            ) { loader.refresh() }
                                        }) { Text(if (r.flag("available")) "Unavailable" else "Available") }
                                        TextButton(onClick = { donorDeleteId = id }) { Text("Delete", color = Red) }
                                    }
                                }
                            }
                            "requests" -> {
                                BloodBadge(r.str("blood_group"))
                                Column(Modifier.weight(1f)) {
                                    Text(r.str("patient_name"), fontWeight = FontWeight.Bold)
                                    Text("${r.str("hospital")} • ${r.str("needed_date")} • ${r.str("units")} ব্যাগ", fontSize = 13.sp)
                                }
                                Tag(bn(r.str("status")), statusColor(r.str("status")))
                            }
                            "volunteers" -> {
                                Column(Modifier.weight(1f)) {
                                    Text(r.str("name"), fontWeight = FontWeight.Bold)
                                    Text("${r.str("phone")} • ${r.str("upazila")}, ${r.str("district")}", fontSize = 13.sp)
                                }
                                Tag(bn(r.str("status")), statusColor(r.str("status")))
                            }
                            "campaigns" -> {
                                Column(Modifier.weight(1f)) {
                                    Text(r.str("title"), fontWeight = FontWeight.Bold)
                                    Text("${r.str("event_date")} • ${r.str("location")}", fontSize = 13.sp)
                                }
                                Tag(bn(r.str("status")), statusColor(r.str("status")))
                            }
                            "donations" -> {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(r.str("donor_name"), fontWeight = FontWeight.Bold)
                                    Text("৳${r.str("amount")} • ${r.str("payment_method")} • ${r.str("transaction_id")}", fontSize = 13.sp)
                                    Text(r.str("created_at"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (r.str("status") == "pending") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { scope.runAction(ctx, "admin_donation_set_status", JSONObject().put("id", id).put("action", "verify")) { loader.refresh() } }) { Text("Verify") }
                                        OutlinedButton(onClick = { scope.runAction(ctx, "admin_donation_set_status", JSONObject().put("id", id).put("action", "reject")) { loader.refresh() } }) { Text("প্রত্যাখ্যান") }
                                    }
                                }
                                Tag(bn(r.str("status")), statusColor(r.str("status")))
                            }
                            "messages" -> {
                                Column(Modifier.weight(1f)) {
                                    Text(r.str("subject"), fontWeight = FontWeight.Bold)
                                    Text("${r.str("name")} • ${r.str("phone")} • ${r.str("email")}", fontSize = 13.sp)
                                    Text(r.str("created_at"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (r.flag("is_important")) Tag("গুরুত্বপূর্ণ", Red)
                            }
                            else -> Column {
                                mediaUrl(r.str("image_path"))?.let { AsyncImage(it, null, Modifier.fillMaxWidth().heightIn(max = 260.dp), contentScale = ContentScale.Crop) }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(r.str("caption"), Modifier.weight(1f))
                                    Tag(bn(r.str("status")), statusColor(r.str("status")))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (r.str("status") != "approved") Button(onClick = { galleryAct(id, "approve", "") }) { Text("অনুমোদন") }
                                    if (r.str("status") == "pending") OutlinedButton(onClick = { rejectId = id }) { Text("বাতিল") }
                                    TextButton(onClick = { deleteId = id }) { Text("মুছুন", color = Red) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    GalleryDialogs(rejectId, deleteId, confirmAll,
        { id, n -> galleryAct(id, "reject", n) }, { id -> galleryAct(id, "delete", "") },
        { scope.runAction(ctx, "admin_gallery_action", JSONObject().put("action", "approve_all")) { loader.refresh() } },
        { rejectId = null; deleteId = null; confirmAll = false })
    if (donorDeleteId != null) ConfirmDialog(
        "ডোনার মুছবেন?",
        "ডোনার প্রোফাইল মুছে যাবে; মূল ইউজার অ্যাকাউন্ট অক্ষত থাকবে।",
        {
            scope.runAction(ctx, "admin_donor_delete", JSONObject().put("id", donorDeleteId)) {
                donorDeleteId = null
                loader.refresh()
            }
        },
        { donorDeleteId = null }
    )
}

@Composable
private fun GalleryDialogs(rejectId: Int?, deleteId: Int?, confirmAll: Boolean, onReject: (Int, String) -> Unit, onDelete: (Int) -> Unit, onAll: () -> Unit, close: () -> Unit) {
    if (rejectId != null) NoteDialog("ছবি বাতিল", "কারণ (ঐচ্ছিক)", false, { n -> onReject(rejectId, n) }, close)
    if (deleteId != null) ConfirmDialog("ছবি মুছবেন?", "এটি স্থায়ীভাবে মুছে যাবে।", { onDelete(deleteId) }, close)
    if (confirmAll) ConfirmDialog("সব অনুমোদন", "অপেক্ষমাণ সব ছবি (সর্বোচ্চ ১০০টি) অনুমোদন করবেন?", onAll, close)
}

@Composable
private fun StatusButtons(options: List<Pair<String, String>>, current: String, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        options.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (value, label) ->
                    OutlinedButton(onClick = { onPick(value) }, enabled = value != current, modifier = Modifier.weight(1f)) { Text(label) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun AdminDonorDetail(id: Int, onBack: () -> Unit, onEdit: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(id) { Api.get("admin_donor_details", mapOf("id" to id.toString()), true).getJSONObject("data") }
    var delDonor by remember { mutableStateOf(false) }
    Screen("ডোনারের তথ্য", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FxView(fx, reload) { data ->
                val d = data.getJSONObject("donor")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Avatar(mediaUrl(d.str("donor_photo").ifEmpty { d.str("user_photo") }), 64.dp)
                    Column(Modifier.weight(1f)) { Text(d.str("name"), fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                    BloodBadge(d.str("blood_group"), 52.dp)
                }
                if (d.str("phone").isNotEmpty()) Button(onClick = { dial(ctx, d.str("phone")) }, modifier = Modifier.fillMaxWidth()) { Text("কল করুন: ${d.str("phone")}") }
                KeyValueCard(d, setOf("name", "donor_photo", "user_photo", "blood_group", "available", "verified"))
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("যাচাইকৃত ডোনার", Modifier.weight(1f))
                            Switch(d.flag("verified"), { v -> scope.runAction(ctx, "admin_donor_set_flags", JSONObject().put("id", id).put("field", "verified").put("value", if (v) 1 else 0)) { reload() } })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("রক্তদানে প্রস্তুত", Modifier.weight(1f))
                            Switch(d.flag("available"), { v -> scope.runAction(ctx, "admin_donor_set_flags", JSONObject().put("id", id).put("field", "available").put("value", if (v) 1 else 0)) { reload() } })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) { Text("সম্পাদনা") }
                    OutlinedButton(onClick = { delDonor = true }, modifier = Modifier.weight(1f)) { Text("মুছুন", color = Red) }
                }
                SectionTitle("রক্তদানের ইতিহাস")
                val hist = data.optJSONArray("donation_history").objs()
                if (hist.isEmpty()) Text("কোনো রক্তদান নেই", color = MaterialTheme.colorScheme.onSurfaceVariant)
                hist.forEach { h ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${h.str("donation_date")} • ${h.str("units")} ব্যাগ", Modifier.weight(1f))
                            Tag(bn(h.str("status")), statusColor(h.str("status")))
                        }
                    }
                }
            }
        }
    }
    if (delDonor) ConfirmDialog("ডোনার প্রোফাইল মুছবেন?", "ইউজার অ্যাকাউন্ট থাকবে; শুধু ডোনার প্রোফাইল মুছে যাবে।", { scope.runAction(ctx, "admin_donor_delete", JSONObject().put("id", id)) { onBack() } }, { delDonor = false })
}

@Composable
fun AdminRequestDetail(id: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(id) { Api.get("admin_request_details", mapOf("id" to id.toString()), true).getJSONObject("data") }
    var pending by remember { mutableStateOf<String?>(null) }
    var reason by remember { mutableStateOf("") }
    var showAssign by remember { mutableStateOf(false) }
    var delReq by remember { mutableStateOf(false) }
    Screen("রক্তের আবেদন", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FxView(fx, reload) { data ->
                val r = data.getJSONObject("request")
                KeyValueCard(r)
                SectionTitle("অবস্থা পরিবর্তন")
                StatusButtons(listOf("approved" to "অনুমোদন", "rejected" to "প্রত্যাখ্যান", "cancelled" to "বাতিল", "completed" to "সম্পন্ন"), r.str("status")) { pending = it }
                OutlinedButton(onClick = { delReq = true }, modifier = Modifier.fillMaxWidth()) { Text("আবেদন মুছুন", color = Red) }
                SectionTitle("নির্ধারিত ডোনার")
                if (r.str("status") == "approved") Button(onClick = { showAssign = true }, modifier = Modifier.fillMaxWidth()) { Text("ডোনার Assign করুন") }
                else Text("ডোনার Assign করতে আগে আবেদনটি অনুমোদন করুন।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val asg = data.optJSONArray("assignments").objs()
                if (asg.isEmpty()) Text("এখনো কোনো ডোনার নির্ধারণ করা হয়নি", color = MaterialTheme.colorScheme.onSurfaceVariant)
                asg.forEach { a ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BloodBadge(a.str("blood_group"), 38.dp)
                            Column(Modifier.weight(1f)) {
                                Text(a.str("name"), fontWeight = FontWeight.Bold)
                                Text("${a.str("phone")} • ${a.str("upazila")}, ${a.str("district")}", fontSize = 12.sp)
                            }
                            Tag(bn(a.str("status")), statusColor(a.str("status")))
                        }
                    }
                }
            }
        }
    }
    if (showAssign) AssignDonorDialog(id, { showAssign = false }, { reload() })
    if (delReq) ConfirmDialog("আবেদন মুছবেন?", "রক্তদানের রিপোর্ট যুক্ত থাকলে মোছা যাবে না।", { scope.runAction(ctx, "admin_request_delete", JSONObject().put("id", id)) { onBack() } }, { delReq = false })
    pending?.let { st ->
        AlertDialog(
            onDismissRequest = { pending = null }, title = { Text("অবস্থা: ${bn(st)}") },
            text = {
                if (st == "rejected") OutlinedTextField(reason, { reason = it }, label = { Text("প্রত্যাখ্যানের কারণ") })
                else Text("আবেদনের অবস্থা '${bn(st)}' করবেন?")
            },
            confirmButton = {
                TextButton(onClick = {
                    val body = JSONObject().put("id", id).put("status", st).put("rejection_reason", reason)
                    scope.runAction(ctx, "admin_request_set_status", body) { reload() }
                    pending = null
                }) { Text("নিশ্চিত") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("বাতিল") } }
        )
    }
}

@Composable
fun AdminVolunteerDetail(id: Int, onBack: () -> Unit, onEdit: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(id) { Api.get("admin_volunteer_details", mapOf("id" to id.toString()), true).getJSONObject("data") }
    var pending by remember { mutableStateOf<String?>(null) }
    var delVol by remember { mutableStateOf(false) }
    Screen("ভলান্টিয়ার", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FxView(fx, reload) { v ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Avatar(mediaUrl(v.str("photo")), 64.dp)
                    Text(v.str("name"), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                if (v.str("phone").isNotEmpty()) Button(onClick = { dial(ctx, v.str("phone")) }, modifier = Modifier.fillMaxWidth()) { Text("কল করুন: ${v.str("phone")}") }
                KeyValueCard(v, setOf("name", "photo"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) { Text("সম্পাদনা") }
                    OutlinedButton(onClick = { delVol = true }, modifier = Modifier.weight(1f)) { Text("মুছুন", color = Red) }
                }
                SectionTitle("অবস্থা পরিবর্তন")
                StatusButtons(listOf("approved" to "অনুমোদন", "rejected" to "প্রত্যাখ্যান", "pending" to "অপেক্ষমাণ"), v.str("status")) { pending = it }
            }
        }
    }
    if (delVol) ConfirmDialog("ভলান্টিয়ার মুছবেন?", "সদস্য সাধারণ ইউজার হয়ে যাবেন।", { scope.runAction(ctx, "admin_volunteer_delete", JSONObject().put("id", id)) { onBack() } }, { delVol = false })
    pending?.let { st ->
        ConfirmDialog("নিশ্চিত করুন", "ভলান্টিয়ারের অবস্থা '${bn(st)}' করবেন?",
            { scope.runAction(ctx, "admin_volunteer_set_status", JSONObject().put("id", id).put("status", st)) { reload() } },
            { pending = null })
    }
}

@Composable
fun AdminCampaignDetail(id: Int, onBack: () -> Unit, onRegs: () -> Unit, onEdit: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(id) { Api.get("admin_campaign_details", mapOf("id" to id.toString()), true).getJSONObject("data") }
    var pending by remember { mutableStateOf<String?>(null) }
    var delCamp by remember { mutableStateOf(false) }
    Screen("ক্যাম্পেইন", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FxView(fx, reload) { data ->
                val c = data.getJSONObject("campaign")
                mediaUrl(c.str("image"))?.let { AsyncImage(it, null, Modifier.fillMaxWidth().height(180.dp), contentScale = ContentScale.Crop) }
                KeyValueCard(c, setOf("image"))
                OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) { Text("ক্যাম্পেইন সম্পাদনা করুন") }
                SectionTitle("অবস্থা পরিবর্তন")
                StatusButtons(listOf("draft" to "খসড়া", "published" to "প্রকাশ", "completed" to "সম্পন্ন"), c.str("status")) { pending = it }
                OutlinedButton(onClick = { delCamp = true }, modifier = Modifier.fillMaxWidth()) { Text("ক্যাম্পেইন মুছুন", color = Red) }
                SectionTitle("নিবন্ধন (সর্বশেষ ১০০)")
                Button(onClick = onRegs, modifier = Modifier.fillMaxWidth()) { Text("নিবন্ধন অনুমোদন ও উপস্থিতি") }
                val regs = data.optJSONArray("registrations").objs()
                if (regs.isEmpty()) Text("কোনো নিবন্ধন নেই", color = MaterialTheme.colorScheme.onSurfaceVariant)
                regs.forEach { g ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (g.str("blood_group").isNotEmpty()) BloodBadge(g.str("blood_group"), 38.dp)
                            Column(Modifier.weight(1f)) {
                                Text(g.str("full_name"), fontWeight = FontWeight.Bold)
                                Text("${g.str("phone")} • ${g.str("upazila")}, ${g.str("district")}", fontSize = 12.sp)
                            }
                            TextButton(onClick = { dial(ctx, g.str("phone")) }) { Text("কল") }
                        }
                    }
                }
            }
        }
    }
    if (delCamp) ConfirmDialog("ক্যাম্পেইন মুছবেন?", "ক্যাম্পেইন ও এর ছবি স্থায়ীভাবে মুছে যাবে।", { scope.runAction(ctx, "admin_campaign_delete", JSONObject().put("id", id)) { onBack() } }, { delCamp = false })
    pending?.let { st ->
        ConfirmDialog("নিশ্চিত করুন", "ক্যাম্পেইনের অবস্থা '${bn(st)}' করবেন?",
            { scope.runAction(ctx, "admin_campaign_set_status", JSONObject().put("id", id).put("status", st)) { reload() } },
            { pending = null })
    }
}
