package com.sebafoundation.blood

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import org.json.JSONObject

private data class Filters(val blood: String = "", val div: String = "", val dist: String = "", val upa: String = "")

@Composable
fun HomeScreen(onAccount: () -> Unit, onApplicantLogin: () -> Unit, onCampaign: (Int) -> Unit,
               onRequest: () -> Unit, onRegister: () -> Unit, onDonate: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("ডোনার" to Icons.Default.Search, "ক্যাম্পেইন" to Icons.Default.Favorite,
        "ভলান্টিয়ার" to Icons.Default.Face, "গ্যালারি" to Icons.Default.Star, "যোগাযোগ" to Icons.Default.Email)
    Screen(
        title = "সেবা ব্লাড ফাউন্ডেশন",
        actions = { IconButton(onClick = onAccount) { Icon(Icons.Default.AccountCircle, "অ্যাকাউন্ট") } },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(selected = tab == i, onClick = { tab = i },
                        icon = { Icon(icon, null) }, label = { Text(label, fontSize = 11.sp, maxLines = 1) })
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> DonorSearchTab(onApplicantLogin, onRequest, onRegister, onDonate)
                1 -> CampaignsTab(onCampaign)
                2 -> VolunteersTab()
                3 -> GalleryTab()
                else -> ContactTab()
            }
        }
    }
}

@Composable
private fun DonorSearchTab(onApplicantLogin: () -> Unit, onRequest: () -> Unit, onRegister: () -> Unit, onDonate: () -> Unit) {
    var f by remember { mutableStateOf(Filters()) }       // ফর্মের মান
    var applied by remember { mutableStateOf(Filters()) } // খোঁজার সময়ের মান
    val params = buildMap {
        if (applied.blood.isNotEmpty()) put("blood_group", applied.blood)
        if (applied.div.isNotEmpty()) put("division", applied.div)
        if (applied.dist.isNotEmpty()) put("district", applied.dist)
        if (applied.upa.isNotEmpty()) put("upazila", applied.upa)
    }
    val loader = rememberLoader("donor_search", params)
    PagedList(loader, "এই শর্তে কোনো ডোনার পাওয়া যায়নি", header = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Website-inspired native hero section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF8E0E15), Color(0xFFCB2434), Color(0xFF4A0710))),
                        RoundedCornerShape(24.dp)
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("সেবা ব্লাড ফাউন্ডেশন", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                    Text(
                        "রক্তদানে এগিয়ে আসুন, বাঁচাতে সাহায্য করুন একটি জীবন।",
                        color = Color.White.copy(alpha = 0.94f),
                        fontSize = 14.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRequest,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF8E0E15)),
                            shape = RoundedCornerShape(50)
                        ) { Text("জরুরি রক্তের আবেদন") }
                        OutlinedButton(
                            onClick = onRegister,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.8f)),
                            shape = RoundedCornerShape(50)
                        ) { Text("ডোনার হোন") }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("৬৪ জেলা" to "সারাদেশে কার্যক্রম", "৯০ দিন" to "রক্তদানের বিরতি").forEach { (value, label) ->
                    Card(Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(value, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Text("রক্তদাতা খুঁজুন", fontWeight = FontWeight.Bold, fontSize = 19.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDonate, modifier = Modifier.fillMaxWidth()) { Text("অনুদান দিয়ে পাশে থাকুন", maxLines = 1) }
            }
            Dropdown("রক্তের গ্রুপ", f.blood, BLOOD_GROUPS, "সব") { f = f.copy(blood = it) }
            LocationPicker(f.div, f.dist, f.upa, true) { d, di, u -> f = f.copy(div = d, dist = di, upa = u) }
            Button(onClick = { applied = f }, modifier = Modifier.fillMaxWidth()) { Text("ডোনার খুঁজুন") }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("রক্তের আবেদনকারী? ডোনারের ফোন নম্বর দেখতে আবেদনের ফোন ও PIN দিয়ে লগইন করুন।", fontSize = 13.sp)
                    TextButton(onClick = onApplicantLogin) { Text("আবেদনকারী লগইন") }
                }
            }
        }
    }) { d ->
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Avatar(mediaUrl(d.str("photo_url")))
                Column(Modifier.weight(1f)) {
                    Text(d.str("name"), fontWeight = FontWeight.Bold)
                    Text("${d.str("upazila")}, ${d.str("district")}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (d.str("last_donation_date").isNotEmpty()) Text("সর্বশেষ রক্তদান: ${d.str("last_donation_date")}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                BloodBadge(d.str("blood_group"))
            }
        }
    }
}

@Composable
private fun CampaignsTab(onOpen: (Int) -> Unit) {
    val loader = rememberLoader("public_campaigns")
    PagedList(loader, "এখন কোনো ক্যাম্পেইন নেই") { c ->
        Card(Modifier.fillMaxWidth().clickableCard { onOpen(c.optInt("id")) }) {
            Column {
                mediaUrl(c.str("image"))?.let {
                    AsyncImage(it, null, Modifier.fillMaxWidth().height(160.dp), contentScale = ContentScale.Crop)
                }
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(c.str("title"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (c.str("location").isNotEmpty()) Text("📍 ${c.str("location")}", fontSize = 13.sp)
                    if (c.str("event_date").isNotEmpty()) Text("🗓 ${c.str("event_date")}", fontSize = 13.sp)
                    if (c.flag("registration_open")) Tag("নিবন্ধন চলছে", statusColor("approved"))
                }
            }
        }
    }
}

fun Modifier.clickableCard(onClick: () -> Unit) = this.then(Modifier.clickable(onClick = onClick))

@Composable
fun CampaignDetailScreen(id: Int, onBack: () -> Unit) {
    val (fx, reload) = rememberFetch(id) { Api.get("public_campaign_details", mapOf("id" to id.toString())).getJSONObject("data") }
    var showReg by remember { mutableStateOf(false) }
    Screen("ক্যাম্পেইন", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FxView(fx, reload) { c ->
                mediaUrl(c.str("image"))?.let { AsyncImage(it, null, Modifier.fillMaxWidth().height(200.dp), contentScale = ContentScale.Crop) }
                Text(c.str("title"), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                KeyValueCard(c, setOf("title", "image", "description"))
                if (c.str("description").isNotEmpty()) Text(c.str("description"))
                if (c.flag("registration_open")) Button(onClick = { showReg = true }, modifier = Modifier.fillMaxWidth()) { Text("ক্যাম্পেইনে নিবন্ধন করুন") }
                if (showReg) CampaignRegisterDialog(id) { showReg = false }
            }
        }
    }
}

@Composable
private fun CampaignRegisterDialog(campaignId: Int, onClose: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }; var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }; var blood by remember { mutableStateOf("") }
    var div by remember { mutableStateOf("") }; var dist by remember { mutableStateOf("") }; var upa by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose, title = { Text("নিবন্ধন") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("পুরো নাম", name, { name = it })
                Field("মোবাইল (০১XXXXXXXXX)", phone, { phone = it }, KeyboardOptions(keyboardType = KeyboardType.Phone))
                Field("ইমেইল (ঐচ্ছিক)", email, { email = it }, KeyboardOptions(keyboardType = KeyboardType.Email))
                Dropdown("রক্তের গ্রুপ (ঐচ্ছিক)", blood, BLOOD_GROUPS, "—") { blood = it }
                LocationPicker(div, dist, upa, true) { d, di, u -> div = d; dist = di; upa = u }
                Field("নোট (ঐচ্ছিক)", notes, { notes = it }, singleLine = false)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    try {
                        val r = Api.post("campaign_register", JSONObject().put("campaign_id", campaignId).put("full_name", name)
                            .put("phone", phone).put("email", email).put("blood_group", blood)
                            .put("division", div).put("district", dist).put("upazila", upa).put("notes", notes))
                        toast(ctx, r.optString("message")); onClose()
                    } catch (e: Exception) { toast(ctx, e.message ?: "ব্যর্থ"); busy = false }
                }
            }) { Text("জমা দিন") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("বাতিল") } }
    )
}

@Composable
private fun VolunteersTab() {
    val loader = rememberLoader("public_volunteers")
    PagedList(loader, "কোনো ভলান্টিয়ার পাওয়া যায়নি") { v ->
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Avatar(mediaUrl(v.str("photo")), 52.dp)
                Column {
                    Text(v.str("name"), fontWeight = FontWeight.Bold)
                    Text("${v.str("upazila")}, ${v.str("district")}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (v.str("skills").isNotEmpty()) Text(v.str("skills"), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun GalleryTab() {
    val loader = rememberLoader("public_gallery")
    PagedList(loader, "গ্যালারিতে কোনো ছবি নেই") { g ->
        Card(Modifier.fillMaxWidth()) {
            Column {
                mediaUrl(g.str("image_path"))?.let { AsyncImage(it, null, Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 360.dp), contentScale = ContentScale.Crop) }
                Column(Modifier.padding(10.dp)) {
                    if (g.str("caption").isNotEmpty()) Text(g.str("caption"))
                    Text("— ${g.str("contributor")}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ContactTab() {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }; var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }; var subject by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("আমাদের বার্তা পাঠান", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Field("নাম", name, { name = it })
        Field("ইমেইল", email, { email = it }, KeyboardOptions(keyboardType = KeyboardType.Email))
        Field("ফোন (ঐচ্ছিক)", phone, { phone = it }, KeyboardOptions(keyboardType = KeyboardType.Phone))
        Field("বিষয়", subject, { subject = it })
        Field("বার্তা", msg, { msg = it }, singleLine = false)
        Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            busy = true
            scope.launch {
                try {
                    val r = Api.post("contact_submit", JSONObject().put("name", name).put("email", email).put("phone", phone).put("subject", subject).put("message", msg))
                    toast(ctx, r.optString("message")); name = ""; email = ""; phone = ""; subject = ""; msg = ""
                } catch (e: Exception) { toast(ctx, e.message ?: "ব্যর্থ") }
                busy = false
            }
        }) { Text("পাঠান") }
    }
}
