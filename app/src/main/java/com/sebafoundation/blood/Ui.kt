package com.sebafoundation.blood

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.coroutines.cancellation.CancellationException

val Red = Color(0xFFB5121B)

@Composable
fun SebaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Red, onPrimary = Color.White, secondary = Color(0xFF8E0E15),
            primaryContainer = Color(0xFFFDE7E8), onPrimaryContainer = Color(0xFF410004)
        ), content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Screen(
    title: String, onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1) },
                navigationIcon = {
                    if (onBack != null) IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "পেছনে")
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Red, titleContentColor = Color.White,
                    navigationIconContentColor = Color.White, actionIconContentColor = Color.White
                )
            )
        },
        bottomBar = bottomBar, content = content
    )
}

@Composable fun Loading() = Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() }

@Composable
fun ErrorView(msg: String, onRetry: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(msg, color = Color(0xFF9A1B1B))
        if (onRetry != null) TextButton(onClick = onRetry) { Text("আবার চেষ্টা করুন") }
    }
}

@Composable
fun BloodBadge(group: String, size: Dp = 44.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(Red), Alignment.Center) {
        Text(group.ifBlank { "?" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.36f).sp)
    }
}

@Composable
fun Avatar(url: String?, size: Dp = 48.dp) {
    if (url == null) {
        Box(Modifier.size(size).clip(CircleShape).background(Color(0xFFEEEEEE)), Alignment.Center) {
            Icon(Icons.Default.Person, null, tint = Color.Gray)
        }
    } else AsyncImage(url, null, Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
}

@Composable
fun Tag(text: String, color: Color = Color(0xFF555555)) {
    Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
        Text(text, color = color, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
    }
}

fun statusColor(s: String) = when (s) {
    "approved", "published", "completed", "accepted", "active" -> Color(0xFF1B7F3B)
    "rejected", "cancelled" -> Color(0xFFB5121B)
    else -> Color(0xFFB36B00)
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, color = Color.Gray, modifier = Modifier.width(120.dp), fontSize = 14.sp)
        Text(value, modifier = Modifier.weight(1f), fontSize = 14.sp)
    }
}

@Composable
fun KeyValueCard(obj: JSONObject, hide: Set<String> = emptySet()) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            obj.keys().forEach { k ->
                if (k in hide || k == "id" || k.endsWith("_id") || k.endsWith("_hash")) return@forEach
                val v = obj.str(k)
                if (v.isBlank()) return@forEach
                val shown = when {
                    k in FLAG_KEYS -> if (v == "1") "হ্যাঁ" else "না"
                    k.contains("status") -> bn(v)
                    else -> v
                }
                InfoRow(FIELD_LABELS[k] ?: k, shown)
            }
        }
    }
}

@Composable
fun SectionTitle(t: String) = Text(t, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(top = 8.dp))

@Composable
fun Field(label: String, value: String, onChange: (String) -> Unit,
          keyboard: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
          singleLine: Boolean = true, password: Boolean = false) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        modifier = Modifier.fillMaxWidth(), singleLine = singleLine, keyboardOptions = keyboard,
        visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation()
        else androidx.compose.ui.text.input.VisualTransformation.None
    )
}

@Composable
fun Dropdown(label: String, value: String, options: List<String>, emptyLabel: String? = null, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value.ifEmpty { emptyLabel ?: "" }, onValueChange = {}, readOnly = true,
            label = { Text(label) }, modifier = Modifier.fillMaxWidth(),
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) }
        )
        Box(Modifier.matchParentSize().clickable { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (emptyLabel != null) DropdownMenuItem(text = { Text(emptyLabel) }, onClick = { onSelect(""); open = false })
            options.forEach { o -> DropdownMenuItem(text = { Text(o) }, onClick = { onSelect(o); open = false }) }
        }
    }
}

@Composable
fun LocationPicker(div: String, dist: String, upa: String, allowAll: Boolean, onChange: (String, String, String) -> Unit) {
    val all = if (allowAll) "সব" else null
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Dropdown("বিভাগ", div, Locations.divisions.map { it.name }, all) { onChange(it, "", "") }
        Dropdown("জেলা", dist, Locations.districts(div).map { it.name }, all) { onChange(div, it, "") }
        Dropdown("উপজেলা/থানা", upa, Locations.upazilas(div, dist), all) { onChange(div, dist, it) }
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(title) }, text = { Text(text) },
        confirmButton = { TextButton(onClick = { onDismiss(); onConfirm() }) { Text("নিশ্চিত") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

// ---------- ডেটা লোডিং ----------

class PagedLoader(
    private val action: String, private val params: Map<String, String>,
    private val auth: Boolean, private val scope: CoroutineScope, private val limit: Int = 20
) {
    var items by mutableStateOf<List<JSONObject>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var endReached by mutableStateOf(false); private set
    private var page = 1
    private var gen = 0

    fun refresh() { gen++; page = 1; endReached = false; items = emptyList(); loading = false; error = null; loadMore() }

    fun loadMore() {
        if (loading || endReached) return
        loading = true; error = null
        val g = gen
        scope.launch {
            try {
                val r = Api.get(action, params + mapOf("page" to page.toString(), "limit" to limit.toString()), auth)
                if (g != gen) return@launch
                val d = r.optJSONArray("data").objs()
                items = items + d; endReached = d.size < limit; page++
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { if (g == gen) error = e.message ?: "ত্রুটি হয়েছে" }
            finally { if (g == gen) loading = false }
        }
    }
}

@Composable
fun rememberLoader(action: String, params: Map<String, String> = emptyMap(), auth: Boolean = false): PagedLoader {
    val scope = rememberCoroutineScope()
    return remember(action, params, auth) { PagedLoader(action, params, auth, scope) }
}

@Composable
fun PagedList(
    loader: PagedLoader, empty: String = "কিছু পাওয়া যায়নি",
    modifier: Modifier = Modifier, header: (@Composable () -> Unit)? = null,
    row: @Composable (JSONObject) -> Unit
) {
    LaunchedEffect(loader) { if (loader.items.isEmpty() && !loader.loading && loader.error == null) loader.loadMore() }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (header != null) item { header() }
        itemsIndexed(loader.items) { i, obj ->
            row(obj)
            if (i == loader.items.lastIndex) LaunchedEffect(loader.items.size) { loader.loadMore() }
        }
        item {
            when {
                loader.loading -> Loading()
                loader.error != null -> ErrorView(loader.error ?: "", { loader.loadMore() })
                loader.items.isEmpty() -> Text(empty, color = Color.Gray, modifier = Modifier.padding(24.dp))
            }
        }
    }
}

sealed interface Fx<out T> {
    object Loading : Fx<Nothing>
    data class Ok<T>(val v: T) : Fx<T>
    data class Err(val msg: String) : Fx<Nothing>
}

/** একবারের ফেচ; দ্বিতীয় মান কল করলে রিলোড হয়। */
@Composable
fun <T> rememberFetch(key: Any? = Unit, block: suspend () -> T): Pair<Fx<T>, () -> Unit> {
    var tick by remember { mutableIntStateOf(0) }
    var state by remember(key) { mutableStateOf<Fx<T>>(Fx.Loading) }
    LaunchedEffect(key, tick) {
        state = Fx.Loading
        state = try { Fx.Ok(block()) } catch (e: CancellationException) { throw e
        } catch (e: Exception) { Fx.Err(e.message ?: "ত্রুটি হয়েছে") }
    }
    return state to { tick++ }
}

@Composable
fun <T> FxView(fx: Fx<T>, retry: () -> Unit, content: @Composable (T) -> Unit) {
    when (fx) {
        is Fx.Loading -> Loading()
        is Fx.Err -> ErrorView(fx.msg, retry)
        is Fx.Ok -> content(fx.v)
    }
}

fun CoroutineScope.runAction(ctx: android.content.Context, action: String, body: JSONObject, onDone: () -> Unit) {
    launch {
        try {
            val r = Api.post(action, body, true)
            toast(ctx, r.optString("message", "সম্পন্ন হয়েছে"))
            onDone()
        } catch (e: CancellationException) { throw e
        } catch (e: Exception) { toast(ctx, e.message ?: "ব্যর্থ হয়েছে") }
    }
}
