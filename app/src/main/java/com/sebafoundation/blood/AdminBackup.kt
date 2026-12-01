package com.sebafoundation.blood

import androidx.compose.foundation.layout.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
fun AdminBackupScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf("full") }
    var includePrivate by remember { mutableStateOf(false) }
    var confirmCreate by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var pendingDownload by remember { mutableStateOf<ByteArray?>(null) }
    val saveBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            try { ctx.contentResolver.openOutputStream(uri)?.use { it.write(pendingDownload ?: byteArrayOf()) }; toast(ctx, "Backup ZIP সংরক্ষণ হয়েছে।") }
            catch (e: Exception) { toast(ctx, e.message ?: "Backup সংরক্ষণ করা যায়নি") }
        }
        pendingDownload = null
    }
    var refreshKey by remember { mutableIntStateOf(0) }
    val (state, reload) = rememberFetch(refreshKey) { Api.get("admin_backup_list", auth = true) }
    Screen("Backup Management", onBack, actions = {
        TextButton(onClick = { refreshKey++; reload() }) { Text("রিফ্রেশ", color = MaterialTheme.colorScheme.onPrimary) }
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle("নতুন Backup তৈরি")
            Text("ওয়েবসাইটের বিদ্যমান Backup Engine ব্যবহার হবে। এটি সার্ভারে ZIP ফাইল তৈরি করবে।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = type == "full", onClick = { type = "full" }, label = { Text("সম্পূর্ণ") })
                FilterChip(selected = type == "database", onClick = { type = "database" }, label = { Text("Database") })
                FilterChip(selected = type == "files", onClick = { type = "files" }, label = { Text("Files") })
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(checked = includePrivate, onCheckedChange = { includePrivate = it })
                        Column(Modifier.weight(1f)) {
                            Text("Private configuration অন্তর্ভুক্ত", fontWeight = FontWeight.SemiBold)
                            Text("Database config, SMTP/SMS secrets-সহ private ফাইল ZIP-এ থাকতে পারে।", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            Button(onClick = { confirmCreate = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (busy) "Backup তৈরি হচ্ছে…" else "Backup তৈরি করুন")
            }
            Divider()
            SectionTitle("সংরক্ষিত Backup")
            when (val s = state) {
                is Fx.Loading -> Loading()
                is Fx.Err -> ErrorView(s.msg) { refreshKey++; reload() }
                is Fx.Ok -> {
                    Text("মোট ${s.v.optInt("count")}টি • মোট সাইজ: ${s.v.optLong("total_size").let { if (it >= 1024*1024) String.format("%.2f MB", it/1024.0/1024.0) else "$it B" }}", fontSize = 12.sp)
                    val arr = s.v.optJSONArray("data")
                    if (arr == null || arr.length() == 0) EmptyState("কোনো Backup পাওয়া যায়নি")
                    else for (i in 0 until arr.length()) {
                        val b = arr.optJSONObject(i) ?: continue
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(b.optString("name"), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                Text("ধরন: ${b.optString("type")} • সাইজ: ${b.optString("size_label")}", fontSize = 12.sp)
                                Text("সময়: ${b.optString("created_at")}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(enabled = !busy, onClick = {
                                        val name = b.optString("name")
                                        busy = true
                                        scope.launch {
                                            try {
                                                pendingDownload = Api.downloadBytes("admin_backup_download", mapOf("name" to name), true)
                                                saveBackupLauncher.launch(name)
                                            } catch (e: Exception) { toast(ctx, e.message ?: "Backup ডাউনলোড করা যায়নি") }
                                            finally { busy = false }
                                        }
                                    }) { Text("ZIP ডাউনলোড") }
                                    TextButton(onClick = { deleting = b.optString("name") }, enabled = !busy) { Text("Backup মুছুন", color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
            Divider()
            Text("গুরুত্বপূর্ণ: Backup ZIP এখন অ্যাপ থেকেই সংরক্ষণ করা যাবে। Restore চালু করা হয়নি, কারণ ভুল Restore করলে লাইভ Database ও Website data মুছে যেতে পারে।", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirmCreate) AlertDialog(
        onDismissRequest = { if (!busy) confirmCreate = false },
        title = { Text("Backup নিশ্চিত করুন") },
        text = { Text("আপনি ${type} Backup তৈরি করতে যাচ্ছেন। ${if (includePrivate) "Private configuration ও secret-যুক্ত ফাইলও ZIP-এ থাকবে—ফাইলটি অত্যন্ত গোপন রাখুন।" else "Private configuration ZIP-এ অন্তর্ভুক্ত হবে না।"}") },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                confirmCreate = false; busy = true
                scope.launch {
                    try {
                        val res = Api.post("admin_backup_create", JSONObject().put("type", type)
                            .put("include_private", includePrivate).put("keep", 10).put("confirm", true), true)
                        toast(ctx, res.optString("message"))
                        refreshKey++; reload()
                    } catch (e: Exception) { toast(ctx, e.message ?: "Backup তৈরি করা যায়নি") }
                    finally { busy = false }
                }
            }) { Text("তৈরি করুন") }
        },
        dismissButton = { TextButton(onClick = { confirmCreate = false }) { Text("বাতিল") } }
    )
    deleting?.let { name ->
        AlertDialog(
            onDismissRequest = { if (!busy) deleting = null },
            title = { Text("Backup মুছে ফেলবেন?") },
            text = { Text("$name স্থায়ীভাবে মুছে যাবে। এই কাজ Undo করা যাবে না।") },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    deleting = null; busy = true
                    scope.launch {
                        try {
                            val res = Api.post("admin_backup_delete", JSONObject().put("name", name), true)
                            toast(ctx, res.optString("message")); refreshKey++; reload()
                        } catch (e: Exception) { toast(ctx, e.message ?: "মুছে ফেলা যায়নি") }
                        finally { busy = false }
                    }
                }) { Text("স্থায়ীভাবে মুছুন", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("বাতিল") } }
        )
    }
}
