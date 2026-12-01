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
fun AdminBulkEmailCampaignScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var campaignName by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf("") }
    var division by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var upazila by remember { mutableStateOf("") }
    var availability by remember { mutableStateOf("") }
    var confirmSend by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val filtersKey = listOf(bloodGroup, division, district, upazila, availability, refreshKey).joinToString("|")
    val (state, reload) = rememberFetch(filtersKey) {
        Api.get("admin_bulk_email_preview", buildMap {
            if (bloodGroup.isNotBlank()) put("blood_group", bloodGroup.trim())
            if (division.isNotBlank()) put("division", division.trim())
            if (district.isNotBlank()) put("district", district.trim())
            if (upazila.isNotBlank()) put("upazila", upazila.trim())
            if (availability.isNotBlank()) put("availability", availability)
        }, true)
    }
    Screen("Bulk Campaign Email", onBack, actions = {
        TextButton(onClick = { reload() }) { Text("রিফ্রেশ", color = MaterialTheme.colorScheme.onPrimary) }
    }) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionTitle("ডোনার নির্বাচন")
            Text("শুধু Active, যাচাইকৃত ডোনার এবং বৈধ ইমেইল ঠিকানা Preview-তে গণনা হবে। সর্বোচ্চ ১০০০ জন।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(bloodGroup, { bloodGroup = it.uppercase() }, label = { Text("রক্তের গ্রুপ (যেমন A+)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(division, { division = it }, label = { Text("বিভাগ") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(district, { district = it }, label = { Text("জেলা") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(upazila, { upazila = it }, label = { Text("উপজেলা") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text("Availability", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = availability == "", onClick = { availability = "" }, label = { Text("সব") })
                FilterChip(selected = availability == "1", onClick = { availability = "1" }, label = { Text("রক্তদানে প্রস্তুত") })
                FilterChip(selected = availability == "0", onClick = { availability = "0" }, label = { Text("প্রস্তুত নয়") })
            }
            when (val s = state) {
                is Fx.Loading -> Loading()
                is Fx.Err -> ErrorView(s.msg) { reload() }
                is Fx.Ok -> {
                    val count = s.v.optInt("eligible_count")
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("যোগ্য প্রাপক", fontWeight = FontWeight.SemiBold)
                            Text("$count জন", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                            Text("সর্বোচ্চ ${s.v.optInt("max_recipients", 1000)} জন", fontSize = 12.sp)
                            val sample = s.v.optJSONArray("sample")
                            if (sample != null) for (i in 0 until sample.length()) {
                                val r = sample.optJSONObject(i) ?: continue
                                Text("${r.optString("name")} • ${r.optString("email")} • ${r.optString("blood_group")}", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            Divider()
            SectionTitle("ইমেইল কনটেন্ট")
            OutlinedTextField(campaignName, { campaignName = it }, label = { Text("Campaign নাম") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(subject, { subject = it }, label = { Text("Email Subject") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(message, { message = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth(), minLines = 5)
            Button(
                onClick = { confirmSend = true },
                enabled = !sending && campaignName.isNotBlank() && subject.isNotBlank() && message.isNotBlank() &&
                    (state as? Fx.Ok)?.v?.optInt("eligible_count", 0)?.let { it in 1..1000 } == true,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (sending) "Queue করা হচ্ছে…" else "Preview অনুযায়ী ইমেইল Queue করুন") }
            Text("বোতাম চাপার পর আলাদা নিশ্চিতকরণ দেখানো হবে। ইমেইলগুলো সরাসরি পাঠানো নয়, বিদ্যমান Email Queue-তে যুক্ত হবে।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (state is Fx.Ok) {
                Divider()
                SectionTitle("সাম্প্রতিক Campaign")
                val history = state.v.optJSONArray("history")
                if (history == null || history.length() == 0) Text("কোনো Campaign History নেই।", fontSize = 13.sp)
                else for (i in 0 until history.length()) {
                    val h = history.optJSONObject(i) ?: continue
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(h.optString("campaign_name"), fontWeight = FontWeight.SemiBold)
                            Text(h.optString("subject"), fontSize = 12.sp)
                            Text("প্রাপক: ${h.optInt("total_recipients")} • পাঠানো: ${h.optInt("sent_count")} • ব্যর্থ: ${h.optInt("failed_count")} • অপেক্ষমাণ: ${h.optInt("pending_count")}", fontSize = 12.sp)
                            Text("${h.optString("status")} • ${h.optString("created_at")}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
    if (confirmSend) {
        AlertDialog(
            onDismissRequest = { if (!sending) confirmSend = false },
            title = { Text("ইমেইল Campaign নিশ্চিত করুন") },
            text = {
                val count = (state as? Fx.Ok)?.v?.optInt("eligible_count") ?: 0
                Text("এই ফিল্টারে $count জন যাচাইকৃত Active ডোনারের ইমেইল Queue-তে যুক্ত হবে। ইমেইল পাঠানোর খরচ/সীমা আপনার SMTP Provider অনুযায়ী হতে পারে। আপনি কি নিশ্চিত?")
            },
            confirmButton = {
                TextButton(enabled = !sending, onClick = {
                    confirmSend = false
                    sending = true
                    scope.launch {
                        try {
                            val f = JSONObject().put("blood_group", bloodGroup.trim()).put("division", division.trim())
                                .put("district", district.trim()).put("upazila", upazila.trim()).put("availability", availability)
                            val body = JSONObject().put("campaign_name", campaignName.trim()).put("subject", subject.trim())
                                .put("message", message.trim()).put("filters", f).put("confirm_send", true)
                            val result = Api.post("admin_bulk_email_create", body, true)
                            toast(ctx, result.optString("message"))
                            campaignName = ""; subject = ""; message = ""
                            refreshKey++
                        } catch (e: Exception) {
                            toast(ctx, e.message ?: "Campaign Queue করা যায়নি")
                        } finally { sending = false }
                    }
                }) { Text("নিশ্চিত করে Queue করুন") }
            },
            dismissButton = { TextButton(onClick = { confirmSend = false }) { Text("বাতিল") } }
        )
    }
}
