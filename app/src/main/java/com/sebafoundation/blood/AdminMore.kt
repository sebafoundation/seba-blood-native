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
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NoteDialog(title: String, label: String, required: Boolean, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(title) },
        text = { OutlinedTextField(note, { note = it }, label = { Text(label) }, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { TextButton(enabled = !required || note.isNotBlank(), onClick = { onDismiss(); onConfirm(note.trim()) }) { Text("নিশ্চিত") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

private fun today() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

@Composable
fun AdminMessageDetail(id: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(id) { Api.get("admin_message_details", mapOf("id" to id.toString()), true).getJSONObject("data") }
    var reply by remember { mutableStateOf("") }; var confirmDelete by remember { mutableStateOf(false) }
    Screen("বার্তা", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FxView(fx, reload) { m ->
                Text(m.str("subject"), fontWeight = FontWeight.Bold, fontSize = 19.sp)
                KeyValueCard(m, setOf("subject", "message", "admin_reply"))
                Card(Modifier.fillMaxWidth()) { Text(m.str("message"), Modifier.padding(14.dp)) }
                if (m.str("phone").isNotEmpty()) OutlinedButton(onClick = { dial(ctx, m.str("phone")) }, modifier = Modifier.fillMaxWidth()) { Text("কল করুন: ${m.str("phone")}") }
                if (m.str("admin_reply").isNotEmpty()) {
                    SectionTitle("আপনার পাঠানো উত্তর")
                    Card(Modifier.fillMaxWidth()) { Text(m.str("admin_reply"), Modifier.padding(14.dp)) }
                }
                SectionTitle("উত্তর লিখুন (ইমেইলে যাবে)")
                OutlinedTextField(reply, { reply = it }, modifier = Modifier.fillMaxWidth(), minLines = 3, label = { Text("উত্তর") })
                Button(enabled = reply.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
                    scope.runAction(ctx, "admin_message_action", JSONObject().put("id", id).put("action", "reply").put("reply", reply)) { reply = ""; reload() }
                }) { Text("উত্তর পাঠান") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { scope.runAction(ctx, "admin_message_action", JSONObject().put("id", id).put("action", "important")) { reload() } }, modifier = Modifier.weight(1f)) {
                        Text(if (m.flag("is_important")) "গুরুত্ব সরান" else "গুরুত্বপূর্ণ", maxLines = 1)
                    }
                    OutlinedButton(onClick = { scope.runAction(ctx, "admin_message_action", JSONObject().put("id", id).put("action", "unread")) { reload() } }, modifier = Modifier.weight(1f)) { Text("অপঠিত", maxLines = 1) }
                    OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.weight(1f)) { Text("মুছুন", color = Red, maxLines = 1) }
                }
            }
        }
    }
    if (confirmDelete) ConfirmDialog("বার্তা মুছবেন?", "এটি স্থায়ীভাবে মুছে যাবে।", {
        scope.runAction(ctx, "admin_message_action", JSONObject().put("id", id).put("action", "delete")) { onBack() }
    }, { confirmDelete = false })
}

@Composable
fun AdminRegistrationsScreen(campaignId: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var status by rememberSaveable { mutableStateOf("") }
    val params = buildMap { if (campaignId > 0) put("campaign_id", campaignId.toString()); if (status.isNotEmpty()) put("status", status) }
    val loader = rememberLoader("admin_campaign_registrations", params, true)
    val act: (Int, String) -> Unit = { id, a -> scope.runAction(ctx, "admin_campaign_registration_action", JSONObject().put("id", id).put("action", a)) { loader.refresh() } }
    val attendanceBn = mapOf("not_marked" to "উপস্থিতি চিহ্নিত নয়", "present" to "উপস্থিত", "absent" to "অনুপস্থিত")
    Screen("ক্যাম্পেইন নিবন্ধন", onBack) { pad ->
        Box(Modifier.padding(pad)) {
            PagedList(loader, "কোনো নিবন্ধন নেই", header = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("" to "সব", "pending" to "অপেক্ষমাণ", "approved" to "অনুমোদিত").forEach { (v, l) ->
                        FilterChip(selected = status == v, onClick = { status = v }, label = { Text(l) })
                    }
                }
            }) { r ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (r.str("blood_group").isNotEmpty()) BloodBadge(r.str("blood_group"), 38.dp)
                            Column(Modifier.weight(1f)) {
                                Text(r.str("full_name"), fontWeight = FontWeight.Bold)
                                Text("${r.str("phone")} • ${r.str("upazila")}, ${r.str("district")}", fontSize = 12.sp)
                                Text(r.str("campaign_title"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Tag(bn(r.str("status")), statusColor(r.str("status")))
                        }
                        if (r.str("status") == "approved") Text(attendanceBn[r.str("attendance")] ?: "", fontSize = 12.sp)
                        val id = r.optInt("id")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { dial(ctx, r.str("phone")) }) { Text("কল") }
                            when (r.str("status")) {
                                "pending" -> { Button(onClick = { act(id, "approve") }) { Text("অনুমোদন") }; OutlinedButton(onClick = { act(id, "reject") }) { Text("প্রত্যাখ্যান") } }
                                "approved" -> {
                                    Button(onClick = { act(id, "present") }, enabled = r.str("attendance") != "present") { Text("উপস্থিত") }
                                    OutlinedButton(onClick = { act(id, "absent") }, enabled = r.str("attendance") != "absent") { Text("অনুপস্থিত") }
                                    TextButton(onClick = { act(id, "cancel") }) { Text("বাতিল", color = Red) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminIdCardsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var status by rememberSaveable { mutableStateOf("pending") }
    val (fx, reload) = rememberFetch(status) { Api.get("admin_id_cards_list", mapOf("status" to status), true) }
    var dialog by remember { mutableStateOf<Pair<Int, String>?>(null) }
    val filters = listOf("pending" to "অপেক্ষমাণ", "approved" to "অনুমোদিত", "rejected" to "প্রত্যাখ্যাত", "revoked" to "বাতিল", "all" to "সব")
    Screen("ডিজিটাল আইডি কার্ড", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                filters.forEach { (v, l) -> FilterChip(selected = status == v, onClick = { status = v }, label = { Text(l) }) }
            }
            FxView(fx, reload) { r ->
                val counts = r.optJSONObject("counts")
                if (counts != null) Text("অপেক্ষমাণ ${bnum(counts.optInt("pending"))} • অনুমোদিত ${bnum(counts.optInt("approved"))} • প্রত্যাখ্যাত ${bnum(counts.optInt("rejected"))} • বাতিল ${bnum(counts.optInt("revoked"))}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val rows = r.optJSONArray("data").objs()
                if (rows.isEmpty()) Text("কোনো কার্ড নেই", color = MaterialTheme.colorScheme.onSurfaceVariant)
                rows.forEach { c ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                BloodBadge(c.str("blood_group"), 38.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(c.str("name"), fontWeight = FontWeight.Bold)
                                    Text("${c.str("card_number")} • ${c.str("phone")}", fontSize = 12.sp)
                                    Text("${c.str("upazila")}, ${c.str("district")}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Tag(bn(c.str("status")), statusColor(c.str("status")))
                            }
                            if (c.str("review_note").isNotEmpty()) Text("নোট: ${c.str("review_note")}", fontSize = 12.sp)
                            val id = c.optInt("id")
                            when (c.str("status")) {
                                "pending" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { dialog = id to "approve" }) { Text("অনুমোদন") }
                                    OutlinedButton(onClick = { dialog = id to "reject" }) { Text("প্রত্যাখ্যান") }
                                }
                                "approved" -> OutlinedButton(onClick = { dialog = id to "revoke" }) { Text("কার্ড বাতিল", color = Red) }
                            }
                        }
                    }
                }
            }
        }
    }
    dialog?.let { (id, a) ->
        val run: (String) -> Unit = { note -> scope.runAction(ctx, "admin_id_card_action", JSONObject().put("id", id).put("action", a).put("note", note)) { reload() } }
        when (a) {
            "approve" -> ConfirmDialog("কার্ড অনুমোদন", "এই ডোনারের ডিজিটাল আইডি কার্ড অনুমোদন করবেন?", { run("") }, { dialog = null })
            "reject" -> NoteDialog("প্রত্যাখ্যান", "কারণ (বাধ্যতামূলক)", true, run) { dialog = null }
            else -> NoteDialog("কার্ড বাতিল", "কারণ (ঐচ্ছিক)", false, run) { dialog = null }
        }
    }
}

@Composable
fun AdminCertificatesScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val (fx, reload) = rememberFetch(Unit) { Api.get("admin_certificates", auth = true) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var issueFor by remember { mutableStateOf<Int?>(null) }
    var honor by remember { mutableStateOf("") }; var issueDate by remember { mutableStateOf(today()) }
    Screen("সার্টিফিকেট", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("ইস্যুর অপেক্ষায়") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("ইস্যুকৃত") })
            }
            FxView(fx, reload) { r ->
                if (tab == 0) {
                    val rows = r.optJSONArray("pending").objs()
                    if (rows.isEmpty()) Text("ইস্যু করার মতো অনুমোদিত রক্তদান নেই", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    rows.forEach { p ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                BloodBadge(p.str("blood_group"), 38.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(p.str("name"), fontWeight = FontWeight.Bold)
                                    Text("${p.str("donation_date")} • ${p.str("units")} ব্যাগ", fontSize = 12.sp)
                                }
                                Button(onClick = { honor = ""; issueDate = today(); issueFor = p.optInt("donation_id") }) { Text("ইস্যু") }
                            }
                        }
                    }
                } else {
                    val rows = r.optJSONArray("issued").objs()
                    if (rows.isEmpty()) Text("এখনো কোনো সার্টিফিকেট ইস্যু হয়নি", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    rows.forEach { c ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(c.str("name"), fontWeight = FontWeight.Bold)
                                    Text("${c.str("certificate_no")} • ${c.str("display_issue_date")}", fontSize = 12.sp)
                                    Tag(if (c.str("status") == "active") "সক্রিয়" else "বাতিল", statusColor(if (c.str("status") == "active") "approved" else "rejected"))
                                }
                                val did = c.optInt("donation_id"); val active = c.str("status") == "active"
                                OutlinedButton(onClick = {
                                    scope.runAction(ctx, "admin_certificate_action", JSONObject().put("donation_id", did).put("action", if (active) "revoke" else "activate")) { reload() }
                                }) { Text(if (active) "বাতিল" else "সক্রিয়", color = if (active) Red else Color.Unspecified) }
                            }
                        }
                    }
                }
            }
        }
    }
    issueFor?.let { did ->
        AlertDialog(
            onDismissRequest = { issueFor = null }, title = { Text("সার্টিফিকেট ইস্যু") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateField("প্রদানের তারিখ", issueDate, false) { issueDate = it }
                    OutlinedTextField(honor, { honor = it }, label = { Text("সম্মাননা বার্তা (ঐচ্ছিক)") }, minLines = 2)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.runAction(ctx, "admin_certificate_action", JSONObject().put("donation_id", did).put("action", "issue").put("issue_date", issueDate).put("honor_message", honor)) { reload() }
                    issueFor = null
                }) { Text("ইস্যু করুন") }
            },
            dismissButton = { TextButton(onClick = { issueFor = null }) { Text("বাতিল") } }
        )
    }
}
