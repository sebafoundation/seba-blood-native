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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.view.WindowCompat
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.coroutines.cancellation.CancellationException

/** Bundled Hind Siliguri type family used across all Compose screens. */
private val HindSiliguri = FontFamily(
    Font(R.font.hind_siliguri_light, FontWeight.Light),
    Font(R.font.hind_siliguri_regular, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
    Font(R.font.hind_siliguri_bold, FontWeight.Bold)
)

val Red = Color(0xFFB5121B)
private val DeepRed = Color(0xFF8E0E15)

private fun android.content.Context.findActivity(): android.app.Activity? {
    var context = this
    while (context is android.content.ContextWrapper) {
        if (context is android.app.Activity) return context
        context = context.baseContext
    }
    return context as? android.app.Activity
}

/** Theme preference is shared by every screen and survives app restarts. */
object UiPreferences {
    var darkMode by mutableStateOf(false)
        private set

    fun init(context: android.content.Context) {
        darkMode = context.applicationContext
            .getSharedPreferences("seba_ui_preferences", android.content.Context.MODE_PRIVATE)
            .getBoolean("dark_mode", false)
    }

    fun toggle(context: android.content.Context) {
        darkMode = !darkMode
        context.applicationContext
            .getSharedPreferences("seba_ui_preferences", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("dark_mode", darkMode).apply()
    }
}

@Composable
fun SebaTheme(content: @Composable () -> Unit) {
    val dark = UiPreferences.darkMode
    val colors = if (dark) {
        darkColorScheme(
            primary = Color(0xFFFF737A), onPrimary = Color(0xFF3B0004),
            secondary = Color(0xFFFFB4B8), onSecondary = Color(0xFF4A1115),
            primaryContainer = Color(0xFF6F1018), onPrimaryContainer = Color(0xFFFFDADB),
            background = Color(0xFF101113), onBackground = Color(0xFFF2F2F3),
            surface = Color(0xFF191B1E), onSurface = Color(0xFFF2F2F3),
            surfaceVariant = Color(0xFF292D32), onSurfaceVariant = Color(0xFFC1C5CB),
            outline = Color(0xFF555B63), outlineVariant = Color(0xFF40464D),
            error = Color(0xFFFFB4AB),
            errorContainer = Color(0xFF690005), onErrorContainer = Color(0xFFFFDAD6)
        )
    } else {
        lightColorScheme(
            primary = Red, onPrimary = Color.White,
            secondary = DeepRed, onSecondary = Color.White,
            primaryContainer = Color(0xFFFDE7E8), onPrimaryContainer = Color(0xFF410004),
            background = Color(0xFFF6F7F9), onBackground = Color(0xFF1B1B1F),
            surface = Color.White, onSurface = Color(0xFF1B1B1F),
            surfaceVariant = Color(0xFFF0F1F3), onSurfaceVariant = Color(0xFF60646B),
            outline = Color(0xFF777B82), outlineVariant = Color(0xFFD8DADF),
            error = Color(0xFFBA1A1A),
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002)
        )
    }
    val base = Typography()
    val typography = base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = HindSiliguri, fontWeight = FontWeight.Bold),
        displayMedium = base.displayMedium.copy(fontFamily = HindSiliguri, fontWeight = FontWeight.Bold),
        displaySmall = base.displaySmall.copy(fontFamily = HindSiliguri, fontWeight = FontWeight.Bold),
        headlineLarge = base.headlineLarge.copy(fontFamily = HindSiliguri, fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontFamily = HindSiliguri, fontWeight = FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.copy(fontFamily = HindSiliguri, fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontFamily = HindSiliguri, fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontFamily = HindSiliguri, fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontFamily = HindSiliguri, fontWeight = FontWeight.Medium),
        bodyLarge = base.bodyLarge.copy(fontFamily = HindSiliguri, lineHeight = 24.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = HindSiliguri, lineHeight = 21.sp),
        bodySmall = base.bodySmall.copy(fontFamily = HindSiliguri, lineHeight = 18.sp),
        labelLarge = base.labelLarge.copy(fontFamily = HindSiliguri, fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontFamily = HindSiliguri),
        labelSmall = base.labelSmall.copy(fontFamily = HindSiliguri)
    )
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(26.dp)
    )
    val view = LocalView.current
    SideEffect {
        if (!view.isInEditMode) {
            val window = view.context.findActivity()?.window
            if (window != null) {
                window.statusBarColor = (if (dark) Color(0xFF101113) else DeepRed).toArgb()
                window.navigationBarColor = (if (dark) Color(0xFF101113) else Color(0xFFF6F7F9)).toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(colorScheme = colors, typography = typography, shapes = shapes, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Screen(
    title: String, onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val context = LocalContext.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(title, maxLines = 1, style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold)
                },
                navigationIcon = {
                    if (onBack != null) IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "পেছনে")
                    }
                },
                actions = {
                    actions()
                    IconButton(
                        onClick = { UiPreferences.toggle(context) },
                        modifier = Modifier.semantics {
                            contentDescription = if (UiPreferences.darkMode) "লাইট মোড চালু করুন" else "ডার্ক মোড চালু করুন"
                        }
                    ) {
                        Text(if (UiPreferences.darkMode) "☀" else "☾", fontSize = 21.sp,
                            color = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepRed, titleContentColor = Color.White,
                    navigationIconContentColor = Color.White, actionIconContentColor = Color.White
                )
            )
        },
        bottomBar = bottomBar,
        content = { padding ->
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                Box(Modifier.widthIn(max = 1080.dp).fillMaxWidth().fillMaxHeight().align(Alignment.TopCenter)) {
                    content(padding)
                }
            }
        }
    )
}

@Composable
fun Loading() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(30.dp), strokeWidth = 3.dp,
            color = MaterialTheme.colorScheme.primary
        )
        Text("লোড হচ্ছে…", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun EmptyState(message: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Search, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Text("কোনো তথ্য নেই", style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface)
            Text(message, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ErrorView(msg: String, onRetry: (() -> Unit)?) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("সমস্যা হয়েছে", style = MaterialTheme.typography.titleMedium)
            Text(msg, style = MaterialTheme.typography.bodyMedium)
            if (onRetry != null) {
                OutlinedButton(onClick = onRetry) { Text("আবার চেষ্টা করুন") }
            }
        }
    }
}

@Composable
fun SuccessView(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1B7F3B).copy(alpha = 0.10f),
        contentColor = if (MaterialTheme.colorScheme.background == Color(0xFF101113)) Color(0xFF9BE3B2) else Color(0xFF176B35),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("✓", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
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
        Box(Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), Alignment.Center) {
            Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else AsyncImage(url, null, Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
}

@Composable
fun Tag(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
    }
}

@Composable
fun statusColor(s: String): Color {
    val dark = UiPreferences.darkMode
    return when (s) {
        "approved", "published", "completed", "accepted", "active" ->
            if (dark) Color(0xFF8CE0A5) else Color(0xFF1B7F3B)
        "rejected", "cancelled" ->
            if (dark) Color(0xFFFF9297) else Color(0xFFB5121B)
        else -> if (dark) Color(0xFFFFCC80) else Color(0xFF9A5A00)
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(120.dp), fontSize = 14.sp)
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
fun SectionTitle(t: String) = Text(t, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 8.dp))

@Composable
fun Field(label: String, value: String, onChange: (String) -> Unit,
          keyboard: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
          singleLine: Boolean = true, password: Boolean = false) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        modifier = Modifier.fillMaxWidth(), singleLine = singleLine, keyboardOptions = keyboard,
        shape = RoundedCornerShape(14.dp),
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
            shape = RoundedCornerShape(14.dp), trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) }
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
    private val action: String,
    initialParams: Map<String, String>,
    private val auth: Boolean,
    private val scope: CoroutineScope,
    private val limit: Int = 20
) {
    private var params: Map<String, String> = initialParams.toMap()
    private var requestJob: Job? = null
    private var generation = 0

    var items by mutableStateOf<List<JSONObject>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var endReached by mutableStateOf(false); private set
    var stats by mutableStateOf<JSONObject?>(null); private set
    var totalCount by mutableIntStateOf(-1); private set

    private var page = 1

    /** Apply the new filters, cancel the previous request, and reload from page one. */
    fun applyParamsAndRefresh(newParams: Map<String, String>) {
        params = newParams.filterValues { it.isNotBlank() }.toMap()
        refresh()
    }

    fun refresh() {
        generation++
        requestJob?.cancel()
        requestJob = null

        page = 1
        endReached = false
        items = emptyList()
        loading = false
        error = null
        stats = null
        totalCount = -1

        loadMore()
    }

    fun loadMore() {
        if (loading || endReached) return

        val requestGeneration = generation
        val requestedPage = page
        val requestParams = params.toMap() + mapOf(
            "page" to requestedPage.toString(),
            "limit" to limit.toString()
        )

        loading = true
        error = null

        requestJob = scope.launch {
            try {
                val response = Api.get(action, requestParams, auth)
                if (requestGeneration != generation) return@launch

                val data = response.optJSONArray("data").objs()
                response.optJSONObject("stats")?.let { stats = it }
                response.optJSONObject("pagination")?.let {
                    totalCount = it.optInt("total", totalCount)
                }

                items = if (requestedPage == 1) data else items + data
                page = requestedPage + 1
                endReached = data.size < limit
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (requestGeneration == generation) {
                    error = e.message ?: "ত্রুটি হয়েছে"
                }
            } finally {
                // An older request must not clear the newer request's loading state.
                if (requestGeneration == generation) {
                    loading = false
                    requestJob = null
                }
            }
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
                loader.items.isEmpty() -> EmptyState(empty)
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
