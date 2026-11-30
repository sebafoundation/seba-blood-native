package com.sebafoundation.blood

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun BarChart(values: List<Int>, firstLabel: String, lastLabel: String, modifier: Modifier = Modifier) {
    val maxV = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            values.forEach { v ->
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
                    Box(Modifier.fillMaxWidth().fillMaxHeight((v.toFloat() / maxV).coerceAtLeast(0.02f)).background(Red))
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(firstLabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text("সর্বোচ্চ ${bnum(maxV)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(lastLabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
    }
}

@Composable
fun HBarList(items: List<Pair<String, Int>>) {
    val maxV = (items.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    if (items.isEmpty()) Text("কোনো তথ্য নেই", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (label, n) ->
            Column {
                Row { Text(label, Modifier.weight(1f), fontSize = 13.sp); Text(bnum(n), fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                Box(Modifier.fillMaxWidth().height(7.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Box(Modifier.fillMaxWidth(n.toFloat() / maxV).fillMaxHeight().background(Red))
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp); content()
    } }
}

private fun JSONArray?.pairs(label: String, value: String): List<Pair<String, Int>> = objs().map { it.str(label) to it.optInt(value) }
private fun fmtDate(c: Calendar) = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.time)
private fun change(cur: Int, prev: Int) = if (prev == 0) "—" else "%+d%%".format(((cur - prev) * 100.0 / prev).toInt()).let(::bnum)

@Composable
fun AdminReportScreen(onBack: () -> Unit) {
    var start by remember { mutableStateOf(fmtDate(Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) })) }
    var end by remember { mutableStateOf(fmtDate(Calendar.getInstance())) }
    val (fx, reload) = rememberFetch(start + end) { Api.get("admin_reports", mapOf("start_date" to start, "end_date" to end), true).getJSONObject("data") }
    Screen("রিপোর্ট", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { DateField("শুরু", start, false) { start = it } }
                Box(Modifier.weight(1f)) { DateField("শেষ", end, false) { end = it } }
            }
            FxView(fx, reload) { d ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("নতুন সদস্য", bnum(d.optInt("members")), Modifier.weight(1f))
                    StatCard("নতুন ডোনার", bnum(d.optInt("new_donors")), Modifier.weight(1f))
                    StatCard("সক্রিয় ডোনার", bnum(d.optInt("active_donors")), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("সক্রিয় সদস্য", bnum(d.optInt("active_members")), Modifier.weight(1f))
                    StatCard("নতুন ভলান্টিয়ার", bnum(d.optInt("new_volunteers")), Modifier.weight(1f))
                    StatCard("অ্যাডমিন কার্যক্রম", bnum(d.optInt("activities")), Modifier.weight(1f))
                }
                val rq = d.getJSONObject("requests")
                Section("রক্তের আবেদন (মোট ${bnum(d.optInt("requests_total"))})") {
                    HBarList(listOf("অপেক্ষমাণ" to rq.optInt("pending"), "অনুমোদিত" to rq.optInt("approved"), "সম্পন্ন" to rq.optInt("completed"), "বাতিল" to rq.optInt("cancelled")))
                }
                Section("সাম্প্রতিক আবেদন") {
                    val rows = d.optJSONArray("recent_requests").objs()
                    if (rows.isEmpty()) Text("কোনো আবেদন নেই", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    rows.forEach { r ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BloodBadge(r.str("blood_group"), 34.dp)
                            Column(Modifier.weight(1f)) { Text(r.str("patient_name"), fontWeight = FontWeight.Bold, fontSize = 14.sp); Text("${r.str("hospital")} • ${r.str("created_at")}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            Tag(bn(r.str("status")), statusColor(r.str("status")))
                        }
                    }
                }
                Section("অ্যাডমিন কার্যক্রম (সর্বশেষ ২০)") {
                    val rows = d.optJSONArray("recent_activities").objs()
                    if (rows.isEmpty()) Text("কোনো কার্যক্রম নেই", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    rows.forEach { a ->
                        Column {
                            Text("${a.str("admin_name")} • ${a.str("action")}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            if (a.str("description").isNotEmpty()) Text(a.str("description"), fontSize = 12.sp)
                            Text("${a.str("created_at")} • ${a.str("ip_address")}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VisitorReportScreen(onBack: () -> Unit) {
    var range by rememberSaveable { mutableIntStateOf(7) }
    val (fx, reload) = rememberFetch(range) { Api.get("admin_visitors_report", mapOf("range" to range.toString()), true).getJSONObject("data") }
    val ranges = listOf(1 to "আজ", 7 to "৭ দিন", 30 to "৩০ দিন", 90 to "৯০ দিন")
    Screen("ভিজিটর রিপোর্ট", onBack, actions = { TextButton(onClick = reload) { Text("রিফ্রেশ", color = Color.White) } }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ranges.forEach { (v, label) -> FilterChip(selected = range == v, onClick = { range = v }, label = { Text(label) }) }
            }
            FxView(fx, reload) { d ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("এখন অনলাইন", bnum(d.optInt("online")), Modifier.weight(1f))
                    StatCard("আজকের ভিজিটর", bnum(d.optInt("today_visitors")), Modifier.weight(1f))
                    StatCard("আজকের ভিউ", bnum(d.optInt("today_views")), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("ভিজিটর (${change(d.optInt("total_visitors"), d.optInt("prev_visitors"))})", bnum(d.optInt("total_visitors")), Modifier.weight(1f))
                    StatCard("পেজ ভিউ (${change(d.optInt("total_views"), d.optInt("prev_views"))})", bnum(d.optInt("total_views")), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("প্রতি ভিজিটে পেজ", bnum(d.str("views_per_visit")), Modifier.weight(1f))
                    StatCard("Bounce", bnum(d.str("bounce_rate")) + "%", Modifier.weight(1f))
                    StatCard("দিনে গড়", bnum(d.str("avg_per_day")), Modifier.weight(1f))
                }
                val series = d.optJSONArray("series").objs()
                Section("দৈনিক ভিজিটর") {
                    BarChart(series.map { it.optInt("visitors") }, series.firstOrNull()?.str("date") ?: "", series.lastOrNull()?.str("date") ?: "")
                }
                Section("শীর্ষ পেজ") { HBarList(d.optJSONArray("pages").objs().map { it.str("label") to it.optInt("views") }) }
                Section("কোথা থেকে আসছে") { HBarList(d.optJSONArray("sources").pairs("label", "visitors")) }
                Section("ডিভাইস") { HBarList(d.optJSONArray("devices").pairs("label", "visitors")) }
                Section("ব্রাউজার") { HBarList(d.optJSONArray("browsers").pairs("label", "visitors")) }
                Section("রেফারার সাইট") { HBarList(d.optJSONArray("referrers").pairs("label", "visitors")) }
                Section("দিনের কোন সময়ে (০–২৩ ঘণ্টা)") {
                    val h = d.optJSONArray("hours"); BarChart((0 until 24).map { h?.optInt(it) ?: 0 }, "০টা", "২৩টা")
                }
                Section("সপ্তাহের কোন দিনে") {
                    val w = d.optJSONArray("weekdays"); val names = listOf("সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি", "রবি")
                    HBarList(names.mapIndexed { i, n -> n to (w?.optInt(i) ?: 0) })
                }
                val eng = d.getJSONObject("engagement")
                Section("এনগেজমেন্ট") {
                    val sessions = eng.optInt("sessions"); val avg = if (sessions > 0) eng.optInt("seconds") / sessions else 0
                    Text("গড় সময় প্রতি সেশনে: ${bnum(avg / 60)} মি ${bnum(avg % 60)} সে (${bnum(sessions)} সেশন)", fontSize = 13.sp)
                    HBarList(eng.optJSONArray("events").objs().map { it.str("name") to it.optInt("total") })
                }
                Section("সাম্প্রতিক ভিজিট") {
                    d.optJSONArray("recent").objs().forEach { r ->
                        Text("${r.str("visited_at")} • ${r.str("label")} • ${r.str("source")} • ${r.str("device")} • ${r.str("browser")}", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
