package com.sebafoundation.blood

import androidx.compose.foundation.clickable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun AdminUsersScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("") }
    var dialogUser by remember { mutableStateOf<JSONObject?>(null) }
    var deleteUser by remember { mutableStateOf<JSONObject?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var exportBytes by remember { mutableStateOf<ByteArray?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            try { ctx.contentResolver.openOutputStream(uri)?.use { out -> out.write(exportBytes ?: byteArrayOf()) }; toast(ctx, "CSV ফাইল সংরক্ষণ হয়েছে।") }
            catch (e: Exception) { toast(ctx, e.message ?: "CSV সংরক্ষণ করা যায়নি") }
        }
        exportBytes = null
    }
    val (state, reload) = rememberFetch("$search|$roleFilter|$statusFilter") {
        Api.get("admin_users_list", mapOf("search" to search, "role" to roleFilter, "status" to statusFilter), true)
    }
    Screen("ইউজার ম্যানেজমেন্ট", onBack, actions = {
        TextButton(onClick = {
            scope.launch {
                try {
                    val params = mutableMapOf("search" to search, "role" to roleFilter, "status" to statusFilter)
                    val result = Api.get("admin_users_export", params, true)
                    val rows = result.optJSONArray("data")
                    val header = listOf("ID", "Name", "Email", "Phone", "Role", "Status", "Created At")
                    val lines = mutableListOf(header.joinToString(","))
                    if (rows != null) for (i in 0 until rows.length()) {
                        val row = rows.optJSONObject(i) ?: continue
                        val values = listOf("id", "name", "email", "phone", "role", "status", "created_at").map { key ->
                            "\"" + row.optString(key).replace("\"", "\"\"") + "\""
                        }
                        lines.add(values.joinToString(","))
                    }
                    exportBytes = ("\uFEFF" + lines.joinToString("\r\n")).toByteArray(Charsets.UTF_8)
                    exportLauncher.launch("seba-users-${System.currentTimeMillis()}.csv")
                } catch (e: Exception) { toast(ctx, e.message ?: "Export করা যায়নি") }
            }
        }) { Text("CSV/Excel", color = MaterialTheme.colorScheme.onPrimary) }
        TextButton(onClick = { showCreate = true }) { Text("+ নতুন ইউজার", color = MaterialTheme.colorScheme.onPrimary) }
        TextButton(onClick = reload) { Text("রিফ্রেশ", color = MaterialTheme.colorScheme.onPrimary) }
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(12.dp)) {
            Field("নাম, ফোন বা ইমেইল দিয়ে খুঁজুন", search, { search = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { Dropdown("Role", roleFilter, listOf("user","donor","volunteer","moderator"), "সব") { roleFilter = it } }
                Box(Modifier.weight(1f)) { Dropdown("Status", statusFilter, listOf("active","pending","blocked"), "সব") { statusFilter = it } }
            }
            Spacer(Modifier.height(10.dp))
            when (val s = state) {
                is Fx.Loading -> Loading()
                is Fx.Err -> ErrorView(s.msg, reload)
                is Fx.Ok -> {
                    val rows = s.v.optJSONArray("data").objs()
                    if (rows.isEmpty()) EmptyState("কোনো ইউজার পাওয়া যায়নি")
                    else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(rows, key = { it.optInt("id") }) { u ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(u.str("name"), style = MaterialTheme.typography.titleMedium)
                                    Text("${u.str("role")} • ${u.str("status")}", style = MaterialTheme.typography.bodyMedium)
                                    Text(listOf(u.str("phone"),u.str("email")).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("ID: ${u.optInt("id")}  |  ${u.str("created_at")}",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { dialogUser = JSONObject(u.toString()) }) { Text("সম্পাদনা") }
                                        TextButton(onClick = { deleteUser = JSONObject(u.toString()) }) { Text("মুছুন", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showCreate) AdminAccountEditor(title = "নতুন ইউজার", admin = false, initial = null,
        onDismiss = { showCreate = false }, onSave = { body ->
            scope.launch {
                try { val r=Api.post("admin_user_create",body,true); toast(ctx,r.optString("message")); showCreate=false; reload() }
                catch(e:Exception){ toast(ctx,e.message ?: "তৈরি করা যায়নি") }
            }
        })
    deleteUser?.let { u ->
        AlertDialog(
            onDismissRequest = { deleteUser = null },
            title = { Text("সদস্য মুছবেন?") },
            text = { Text("${u.str("name")} — এই সদস্যের Donor/Volunteer প্রোফাইলও মুছে যাবে। এই কাজ ফিরিয়ে আনা যাবে না।") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            val r = Api.post("admin_user_delete", JSONObject().put("id", u.optInt("id")), true)
                            toast(ctx, r.optString("message"))
                            deleteUser = null
                            reload()
                        } catch (e: Exception) { toast(ctx, e.message ?: "মুছে ফেলা যায়নি") }
                    }
                }) { Text("মুছে ফেলুন", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteUser = null }) { Text("বাতিল") } }
        )
    }
    dialogUser?.let { u -> AdminAccountEditor(title = "ইউজার সম্পাদনা", admin = false, initial = u,
        onDismiss = { dialogUser = null }, onSave = { body ->
            scope.launch {
                try { val r=Api.post("admin_user_update",body,true); toast(ctx,r.optString("message")); dialogUser=null; reload() }
                catch(e:Exception){ toast(ctx,e.message ?: "আপডেট করা যায়নি") }
            }
        }) }
}

@Composable
fun AdminAdminsScreen(onBack: () -> Unit, openPermissions: (Int) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    var editAdmin by remember { mutableStateOf<JSONObject?>(null) }
    val (state, reload) = rememberFetch(search) {
        Api.get("admin_admins_list", mapOf("search" to search), true)
    }
    Screen("অ্যাডমিন ম্যানেজমেন্ট", onBack, actions = {
        if (Session.isSuper) TextButton(onClick = { showCreate = true }) { Text("+ নতুন Admin", color = MaterialTheme.colorScheme.onPrimary) }
        TextButton(onClick = reload) { Text("রিফ্রেশ", color = MaterialTheme.colorScheme.onPrimary) }
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(12.dp)) {
            Field("অ্যাডমিন খুঁজুন", search, { search = it })
            Spacer(Modifier.height(10.dp))
            when (val s = state) {
                is Fx.Loading -> Loading()
                is Fx.Err -> ErrorView(s.msg, reload)
                is Fx.Ok -> {
                    val rows = s.v.optJSONArray("data").objs()
                    if (rows.isEmpty()) EmptyState("কোনো অ্যাডমিন পাওয়া যায়নি")
                    else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(rows, key = { it.optInt("id") }) { a ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(a.str("name"), style = MaterialTheme.typography.titleMedium)
                                    Text("${a.str("admin_level")} • ${a.str("status")}")
                                    Text("${a.str("email")}  ${a.str("phone")}", style = MaterialTheme.typography.bodySmall)
                                    if (a.str("admin_level") == "admin") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { openPermissions(a.optInt("id")) }) { Text("পারমিশন পরিচালনা") }
                                            OutlinedButton(onClick = { editAdmin = JSONObject(a.toString()) }) { Text("সম্পাদনা") }
                                        }
                                    } else Text("Super Admin", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showCreate) AdminAccountEditor(title = "নতুন Admin", admin = true, initial = null,
        onDismiss = { showCreate = false }, onSave = { body ->
            scope.launch {
                try { val r=Api.post("admin_admin_create",body,true); toast(ctx,r.optString("message")); showCreate=false; reload() }
                catch(e:Exception){ toast(ctx,e.message ?: "Admin তৈরি করা যায়নি") }
            }
        })
    editAdmin?.let { a -> AdminAccountEditor(title = "Admin সম্পাদনা", admin = true, initial = a,
        onDismiss = { editAdmin = null }, onSave = { body ->
            scope.launch {
                try { val r=Api.post("admin_admin_update",body,true); toast(ctx,r.optString("message")); editAdmin=null; reload() }
                catch(e:Exception){ toast(ctx,e.message ?: "Admin আপডেট করা যায়নি") }
            }
        }) }
}

@Composable
private fun AdminAccountEditor(
    title: String,
    admin: Boolean,
    initial: JSONObject?,
    onDismiss: () -> Unit,
    onSave: (JSONObject) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.str("name").orEmpty()) }
    var email by remember(initial) { mutableStateOf(initial?.str("email").orEmpty()) }
    var phone by remember(initial) { mutableStateOf(initial?.str("phone").orEmpty()) }
    var password by remember { mutableStateOf("") }
    var role by remember(initial) { mutableStateOf(initial?.str("role")?.takeIf { it in listOf("user","donor","volunteer","moderator") } ?: "user") }
    var status by remember(initial) { mutableStateOf(initial?.str("status")?.takeIf { it in listOf("active","pending","blocked") } ?: "active") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("নাম", name, { name = it })
                Field("ইমেইল", email, { email = it }, KeyboardOptions(keyboardType = KeyboardType.Email))
                Field("মোবাইল", phone, { phone = it }, KeyboardOptions(keyboardType = KeyboardType.Phone))
                if (initial == null) Field("পাসওয়ার্ড (কমপক্ষে ৮ অক্ষর)", password, { password = it }, password = true)
                else Field("নতুন পাসওয়ার্ড (ঐচ্ছিক)", password, { password = it }, password = true)
                if (!admin) {
                    Dropdown("Role", role, if (initial == null) listOf("user","donor","volunteer") else listOf("user","donor","volunteer","moderator")) { role = it }
                    Dropdown("Status", status, if (initial == null) listOf("active") else listOf("active","pending","blocked")) { status = it }
                } else {
                    Dropdown("Status", status, listOf("active","blocked")) { status = it }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val body = JSONObject().put("name",name.trim()).put("email",email.trim()).put("phone",phone.trim())
                if (initial == null) body.put("password",password)
                else {
                    body.put("id",initial.optInt("id"))
                    if (admin) body.put("new_password",password) else body.put("new_password",password)
                }
                if (!admin) body.put("role",role).put("status",status) else body.put("status",status)
                onSave(body)
            }, enabled = name.trim().length >= 2 && (initial != null || password.length >= 8)) { Text("সংরক্ষণ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun AdminPermissionsScreen(adminId: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val (state, reload) = rememberFetch(adminId) {
        Api.get("admin_permissions_get", mapOf("admin_id" to adminId.toString()), true)
    }
    var selected by remember(adminId) { mutableStateOf(setOf<String>()) }
    var initialized by remember(adminId) { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    Screen("অ্যাডমিন পারমিশন", onBack, actions = {
        TextButton(enabled = !saving && initialized, onClick = {
            scope.launch {
                saving = true
                try {
                    val arr = JSONArray()
                    selected.sorted().forEach { arr.put(it) }
                    val result = Api.post("admin_permissions_save",
                        JSONObject().put("admin_id", adminId).put("permissions", arr), true)
                    toast(ctx, result.optString("message"))
                    reload()
                } catch (e: Exception) { toast(ctx, e.message ?: "সংরক্ষণ করা যায়নি") }
                saving = false
            }
        }) { Text(if (saving) "সংরক্ষণ..." else "সংরক্ষণ", color = MaterialTheme.colorScheme.onPrimary) }
    }) { pad ->
        when (val s = state) {
            is Fx.Loading -> Loading()
            is Fx.Err -> ErrorView(s.msg, reload)
            is Fx.Ok -> {
                val admin = s.v.optJSONObject("admin")
                val availableJson = s.v.optJSONArray("available_permissions") ?: JSONArray()
                val currentJson = s.v.optJSONArray("permissions") ?: JSONArray()
                val available = (0 until availableJson.length()).map { availableJson.optString(it) }
                val current = (0 until currentJson.length()).map { currentJson.optString(it) }
                if (!initialized) {
                    selected = current.toSet()
                    initialized = true
                }
                Column(Modifier.padding(pad).fillMaxSize().padding(12.dp)) {
                    Text(admin?.optString("name").orEmpty(), style = MaterialTheme.typography.titleLarge)
                    Text(admin?.optString("email").orEmpty(), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { selected = available.toSet() }) { Text("সব নির্বাচন") }
                        OutlinedButton(onClick = { selected = emptySet() }) { Text("সব বাতিল") }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items(available) { key ->
                            Row(Modifier.fillMaxWidth().clickable {
                                selected = if (key in selected) selected - key else selected + key
                            }.padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(key, modifier = Modifier.weight(1f))
                                Checkbox(checked = key in selected, onCheckedChange = {
                                    selected = if (it) selected + key else selected - key
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}
