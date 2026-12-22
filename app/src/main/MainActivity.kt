package id.dhilzz.vyra

import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime

// ============================================================
// Warna
// ============================================================
private val Obsidian = Color(0xFF09090D)
private val Graphite = Color(0xFF171720)
private val Graphite2 = Color(0xFF21212D)
private val Violet = Color(0xFF9675FF)
private val Lavender = Color(0xFFD8D2FF)
private val Muted = Color(0xFF8B8AA0)
private val Good = Color(0xFF5CE0A0)
private val Bad = Color(0xFFFF6B7A)
private val Hair = Color(0x14FFFFFF)

// ============================================================
// Model
// ============================================================
data class VTask(val id: Long, val title: String, val done: Boolean, val prio: Int)
data class VHabit(val id: Long, val name: String, val days: Set<String>)
data class VNote(val id: Long, val title: String, val body: String, val ts: Long)

private val QUOTES = listOf(
    "Satu hal kecil yang selesai hari ini lebih baik dari sepuluh rencana besar.",
    "Fokus itu bukan soal lama, tapi soal sungguh-sungguh.",
    "Kebiasaan kecil yang konsisten membangun hidup yang besar.",
    "Rapikan hari ini, besok tinggal melanjutkan.",
    "Kamu tidak perlu sempurna, cukup mulai.",
    "Tenang. Selesaikan satu tugas, lalu satu lagi.",
    "Hidupmu, satu antarmuka. Kamu yang memegang kendali."
)

private fun today(): String = LocalDate.now().toString()

// ============================================================
// ViewModel (MVVM, offline-first, simpan di perangkat)
// ============================================================
class VyraVM(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("vyra", Context.MODE_PRIVATE)
    private var nid = System.currentTimeMillis()

    var name by mutableStateOf("")
        private set
    var tasks by mutableStateOf(listOf<VTask>())
        private set
    var habits by mutableStateOf(listOf<VHabit>())
        private set
    var notes by mutableStateOf(listOf<VNote>())
        private set
    var focusLog by mutableStateOf(mapOf<String, Int>())
        private set
    var sessions by mutableIntStateOf(0)
        private set

    var focusTotal by mutableIntStateOf(25 * 60)
        private set
    var focusLeft by mutableIntStateOf(25 * 60)
        private set
    var focusRunning by mutableStateOf(false)
        private set
    var focusDone by mutableStateOf(false)
        private set

    init {
        load()
    }

    private fun newId(): Long {
        nid += 1
        return nid
    }

    // ---------- simpan dan muat ----------
    private fun save() {
        try {
            val o = JSONObject()
            o.put("name", name)
            o.put("sessions", sessions)
            val ta = JSONArray()
            tasks.forEach {
                ta.put(JSONObject().put("id", it.id).put("t", it.title).put("d", it.done).put("p", it.prio))
            }
            o.put("tasks", ta)
            val ha = JSONArray()
            habits.forEach {
                val days = JSONArray()
                it.days.forEach { d -> days.put(d) }
                ha.put(JSONObject().put("id", it.id).put("n", it.name).put("days", days))
            }
            o.put("habits", ha)
            val na = JSONArray()
            notes.forEach {
                na.put(JSONObject().put("id", it.id).put("t", it.title).put("b", it.body).put("ts", it.ts))
            }
            o.put("notes", na)
            val fl = JSONObject()
            focusLog.forEach { (k, v) -> fl.put(k, v) }
            o.put("focus", fl)
            prefs.edit().putString("data", o.toString()).apply()
        } catch (_: Exception) {
        }
    }

    private fun load() {
        val raw = prefs.getString("data", null)
        if (raw == null) {
            seed()
            save()
            return
        }
        try {
            val o = JSONObject(raw)
            name = o.optString("name", "")
            sessions = o.optInt("sessions", 0)
            val ta = o.optJSONArray("tasks") ?: JSONArray()
            tasks = (0 until ta.length()).map {
                val x = ta.getJSONObject(it)
                VTask(x.getLong("id"), x.getString("t"), x.optBoolean("d", false), x.optInt("p", 1))
            }
            val ha = o.optJSONArray("habits") ?: JSONArray()
            habits = (0 until ha.length()).map {
                val x = ha.getJSONObject(it)
                val da = x.optJSONArray("days") ?: JSONArray()
                VHabit(x.getLong("id"), x.getString("n"), (0 until da.length()).map { i -> da.getString(i) }.toSet())
            }
            val na = o.optJSONArray("notes") ?: JSONArray()
            notes = (0 until na.length()).map {
                val x = na.getJSONObject(it)
                VNote(x.getLong("id"), x.getString("t"), x.optString("b", ""), x.optLong("ts", 0L))
            }
            val fl = o.optJSONObject("focus")
            val m = mutableMapOf<String, Int>()
            if (fl != null) {
                val keys = fl.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    m[k] = fl.optInt(k, 0)
                }
            }
            focusLog = m
        } catch (_: Exception) {
            seed()
        }
    }

    private fun seed() {
        tasks = listOf(
            VTask(newId(), "Rencanakan hari ini", false, 2),
            VTask(newId(), "Balas pesan penting", false, 1)
        )
        habits = listOf(
            VHabit(newId(), "Minum air putih", emptySet()),
            VHabit(newId(), "Baca 10 menit", emptySet())
        )
        notes = listOf(
            VNote(newId(), "Selamat datang di VYRA", "Catat ide, tautan, atau apa pun yang ingin kamu simpan di sini.", System.currentTimeMillis())
        )
    }

    // ---------- profil ----------
    fun setName(n: String) {
        name = n.trim().take(24)
        save()
    }

    // ---------- tugas ----------
    fun addTask(title: String, prio: Int) {
        val t = title.trim()
        if (t.isEmpty()) return
        tasks = listOf(VTask(newId(), t.take(80), false, prio)) + tasks
        save()
    }

    fun toggleTask(id: Long) {
        tasks = tasks.map { if (it.id == id) it.copy(done = !it.done) else it }
        save()
    }

    fun deleteTask(id: Long) {
        tasks = tasks.filter { it.id != id }
        save()
    }

    // ---------- kebiasaan ----------
    fun addHabit(n: String) {
        val t = n.trim()
        if (t.isEmpty()) return
        habits = habits + VHabit(newId(), t.take(40), emptySet())
        save()
    }

    fun toggleHabitToday(id: Long) {
        val d = today()
        habits = habits.map {
            if (it.id == id) it.copy(days = if (d in it.days) it.days - d else it.days + d) else it
        }
        save()
    }

    fun deleteHabit(id: Long) {
        habits = habits.filter { it.id != id }
        save()
    }

    fun streak(h: VHabit): Int {
        var d = LocalDate.now()
        if (d.toString() !in h.days) d = d.minusDays(1)
        var n = 0
        while (d.toString() in h.days) {
            n += 1
            d = d.minusDays(1)
        }
        return n
    }

    fun habitsDoneOn(date: String): Int = habits.count { date in it.days }

    // ---------- arsip ----------
    fun addNote(title: String, body: String) {
        val t = title.trim()
        if (t.isEmpty() && body.isBlank()) return
        notes = listOf(
            VNote(newId(), if (t.isEmpty()) "Tanpa judul" else t.take(60), body.trim().take(2000), System.currentTimeMillis())
        ) + notes
        save()
    }

    fun deleteNote(id: Long) {
        notes = notes.filter { it.id != id }
        save()
    }

    // ---------- fokus ----------
    fun minutesOn(date: String): Int = focusLog[date] ?: 0

    fun setFocusMinutes(m: Int) {
        if (focusRunning) return
        focusTotal = m * 60
        focusLeft = m * 60
        focusDone = false
    }

    fun toggleFocus() {
        if (focusLeft <= 0) {
            focusLeft = focusTotal
        }
        focusDone = false
        focusRunning = !focusRunning
    }

    fun resetFocus() {
        focusRunning = false
        focusLeft = focusTotal
        focusDone = false
    }

    fun tickFocus() {
        if (!focusRunning) return
        focusLeft -= 1
        if (focusLeft <= 0) {
            focusLeft = 0
            focusRunning = false
            focusDone = true
            sessions += 1
            val d = today()
            focusLog = focusLog + (d to ((focusLog[d] ?: 0) + focusTotal / 60))
            save()
        }
    }
}

// ============================================================
// Activity
// ============================================================
class MainActivity : ComponentActivity() {
    private val vm: VyraVM by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VyraTheme {
                VyraRoot(vm)
            }
        }
    }
}

@Composable
fun VyraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Violet,
            onPrimary = Obsidian,
            secondary = Lavender,
            background = Obsidian,
            onBackground = Color.White,
            surface = Graphite,
            onSurface = Color.White
        ),
        content = content
    )
}

// ============================================================
// Komponen dasar
// ============================================================
fun Modifier.bounce(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "bounce"
    )
    this
        .graphicsLayer {
            scaleX = s
            scaleY = s
        }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(Graphite2, Graphite)))
            .border(BorderStroke(1.dp, Hair), RoundedCornerShape(24.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
fun VButton(text: String, icon: ImageVector? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .bounce(onClick)
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(Violet, Color(0xFF7B5CF0))))
            .padding(horizontal = 20.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
fun IconTap(icon: ImageVector, tint: Color = Muted, size: Dp = 22.dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .bounce(onClick)
            .clip(CircleShape)
            .background(Color(0x0DFFFFFF)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size))
    }
}

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) Violet else Color(0x14FFFFFF), label = "pill")
    Box(
        modifier = Modifier
            .bounce(onClick)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text,
            color = if (selected) Color.White else Lavender,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = Violet,
    unfocusedBorderColor = Color(0x33FFFFFF),
    cursorColor = Violet,
    focusedContainerColor = Color(0x0DFFFFFF),
    unfocusedContainerColor = Color(0x0DFFFFFF),
    focusedPlaceholderColor = Muted,
    unfocusedPlaceholderColor = Muted
)

@Composable
fun VField(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(hint) },
        singleLine = singleLine,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors(),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun Ring(
    progress: Float,
    diameter: Dp,
    stroke: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(800), label = "ring")
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val tl = Offset(sw / 2, sw / 2)
            val sz = Size(size.width - sw, size.height - sw)
            drawArc(
                color = Color(0x1FFFFFFF),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = tl,
                size = sz,
                style = Stroke(sw, cap = StrokeCap.Round)
            )
            drawArc(
                color = Violet,
                startAngle = -90f,
                sweepAngle = 360f * p,
                useCenter = false,
                topLeft = tl,
                size = sz,
                style = Stroke(sw, cap = StrokeCap.Round)
            )
        }
        content()
    }
}

@Composable
fun ScreenTitle(small: String, big: String) {
    Column(Modifier.padding(top = 8.dp)) {
        Text(small, color = Muted, fontSize = 13.sp)
        Text(big, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Empty(text: String) {
    GlassCard {
        Text(text, color = Muted, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

// ============================================================
// Root dan navigasi
// ============================================================
@Composable
fun VyraRoot(vm: VyraVM) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(vm.focusRunning) {
        while (vm.focusRunning) {
            delay(1000)
            vm.tickFocus()
        }
    }

    val labels = listOf("Beranda", "Tugas", "Kebiasaan", "Fokus", "Arsip")
    val icons = listOf(
        Icons.Rounded.Home,
        Icons.Rounded.TaskAlt,
        Icons.Rounded.Autorenew,
        Icons.Rounded.Timer,
        Icons.Rounded.Inventory2
    )

    Scaffold(
        containerColor = Obsidian,
        bottomBar = {
            NavigationBar(containerColor = Graphite) {
                labels.forEachIndexed { i, l ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(icons[i], contentDescription = l) },
                        label = { Text(l, fontSize = 11.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Lavender,
                            indicatorColor = Violet,
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).background(Obsidian)) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) },
                label = "tab"
            ) { t ->
                when (t) {
                    0 -> HomeScreen(vm)
                    1 -> TasksScreen(vm)
                    2 -> HabitsScreen(vm)
                    3 -> FocusScreen(vm)
                    else -> ArchiveScreen(vm)
                }
            }
        }
    }
}

// ============================================================
// Beranda
// ============================================================
@Composable
fun HomeScreen(vm: VyraVM) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var showName by remember { mutableStateOf(false) }
    var qi by rememberSaveable { mutableIntStateOf(LocalDate.now().dayOfYear) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000)
        }
    }

    val h = now.hour
    val greet = when {
        h < 11 -> "Selamat pagi"
        h < 15 -> "Selamat siang"
        h < 18 -> "Selamat sore"
        else -> "Selamat malam"
    }
    val tDone = vm.tasks.count { it.done }
    val tAll = vm.tasks.size
    val td = today()
    val hDone = vm.habitsDoneOn(td)
    val hAll = vm.habits.size
    val total = tAll + hAll
    val prog = if (total == 0) 0f else (tDone + hDone).toFloat() / total

    val week = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
    val values = week.map { vm.habitsDoneOn(it.toString()) }
    val dayNames = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val weekFocus = week.sumOf { vm.minutesOn(it.toString()) }
    val bestStreak = vm.habits.maxOfOrNull { vm.streak(it) } ?: 0

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(48.dp)
                        .bounce { showName = true }
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Violet, Lavender))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (vm.name.isEmpty()) "V" else vm.name.take(1).uppercase(),
                        color = Obsidian,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(greet, color = Muted, fontSize = 13.sp)
                    Text(
                        if (vm.name.isEmpty()) "Halo!" else vm.name,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "%02d:%02d:%02d".format(now.hour, now.minute, now.second),
                        color = Lavender,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("${now.dayOfMonth}/${now.monthValue}/${now.year}", color = Muted, fontSize = 12.sp)
                }
            }
        }
        item {
            Text("YOUR LIFE. ONE INTERFACE.", color = Violet, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
        }
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Ring(prog, 110.dp, 11.dp) {
                        Text("${(prog * 100).toInt()}%", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Text("Ringkasan hari ini", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("Tugas  $tDone/$tAll", color = Lavender, fontSize = 14.sp)
                        Text("Kebiasaan  $hDone/$hAll", color = Lavender, fontSize = 14.sp)
                        Text("Fokus  ${vm.minutesOn(td)} menit", color = Lavender, fontSize = 14.sp)
                    }
                }
            }
        }
        item {
            GlassCard {
                Text("Insight 7 hari", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Kebiasaan selesai per hari", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                Canvas(Modifier.fillMaxWidth().height(110.dp)) {
                    val n = values.size
                    val gap = 12.dp.toPx()
                    val bw = (size.width - gap * (n - 1)) / n
                    val mx = maxOf(1, values.maxOrNull() ?: 1)
                    values.forEachIndexed { i, v ->
                        val bh = maxOf(6.dp.toPx(), size.height * v / mx)
                        drawRoundRect(
                            color = if (i == n - 1) Violet else Violet.copy(alpha = 0.4f),
                            topLeft = Offset(i * (bw + gap), size.height - bh),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(8.dp.toPx())
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth()) {
                    week.forEach {
                        Text(
                            dayNames[it.dayOfWeek.value - 1],
                            color = Muted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Fokus minggu ini $weekFocus menit. Streak terbaik $bestStreak hari.",
                    color = Lavender,
                    fontSize = 13.sp
                )
            }
        }
        item {
            GlassCard(Modifier.bounce { qi += 1 }) {
                Text("\u201c", color = Violet, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Text(
                    QUOTES[qi % QUOTES.size],
                    color = Color.White,
                    fontSize = 16.sp,
                    lineHeight = 23.sp
                )
            }
        }
    }

    if (showName) {
        var t by remember { mutableStateOf(vm.name) }
        AlertDialog(
            onDismissRequest = { showName = false },
            containerColor = Graphite,
            title = { Text("Siapa namamu?", color = Color.White) },
            text = { VField(t, { t = it.take(24) }, "Nama panggilan") },
            confirmButton = {
                TextButton(onClick = {
                    vm.setName(t)
                    showName = false
                }) { Text("Simpan", color = Violet) }
            },
            dismissButton = {
                TextButton(onClick = { showName = false }) { Text("Batal", color = Muted) }
            }
        )
    }
}

// ============================================================
// Tugas
// ============================================================
@Composable
fun TasksScreen(vm: VyraVM) {
    var text by remember { mutableStateOf("") }
    var prio by remember { mutableIntStateOf(1) }
    val sorted = vm.tasks.sortedWith(compareBy<VTask> { it.done }.thenByDescending { it.prio })

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenTitle("Produktivitas", "Tugas") }
        item {
            GlassCard {
                VField(text, { text = it }, "Tugas baru...")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Rendah", prio == 0) { prio = 0 }
                    Pill("Sedang", prio == 1) { prio = 1 }
                    Pill("Tinggi", prio == 2) { prio = 2 }
                }
                Spacer(Modifier.height(12.dp))
                VButton("Tambah", Icons.Rounded.Add, Modifier.fillMaxWidth()) {
                    vm.addTask(text, prio)
                    text = ""
                }
            }
        }
        if (sorted.isEmpty()) item { Empty("Belum ada tugas. Tambahkan yang pertama.") }
        items(sorted, key = { it.id }) { t ->
            val pc = when (t.prio) {
                2 -> Bad
                1 -> Violet
                else -> Good
            }
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val bg by animateColorAsState(if (t.done) Good else Color(0x14FFFFFF), label = "chk")
                    Box(
                        Modifier
                            .size(30.dp)
                            .bounce { vm.toggleTask(t.id) }
                            .clip(CircleShape)
                            .background(bg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (t.done) Icon(Icons.Rounded.Check, null, tint = Obsidian, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(pc))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        t.title,
                        color = if (t.done) Muted else Color.White,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconTap(Icons.Rounded.Delete, Bad) { vm.deleteTask(t.id) }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

// ============================================================
// Kebiasaan
// ============================================================
@Composable
fun HabitsScreen(vm: VyraVM) {
    var text by remember { mutableStateOf("") }
    val d0 = LocalDate.now()
    val td = d0.toString()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenTitle("Konsistensi", "Kebiasaan") }
        item {
            GlassCard {
                VField(text, { text = it }, "Kebiasaan baru...")
                Spacer(Modifier.height(12.dp))
                VButton("Tambah", Icons.Rounded.Add, Modifier.fillMaxWidth()) {
                    vm.addHabit(text)
                    text = ""
                }
            }
        }
        if (vm.habits.isEmpty()) item { Empty("Belum ada kebiasaan. Mulai dari yang kecil.") }
        items(vm.habits, key = { it.id }) { h ->
            val doneToday = td in h.days
            val st = vm.streak(h)
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(h.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalFireDepartment, null, tint = Color(0xFFFFB35A), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("$st hari berturut-turut", color = Muted, fontSize = 12.sp)
                        }
                    }
                    IconTap(Icons.Rounded.Delete, Bad) { vm.deleteHabit(h.id) }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (6 downTo 0).forEach { i ->
                        val ds = d0.minusDays(i.toLong()).toString()
                        val on = ds in h.days
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (on) Violet else Color(0x14FFFFFF)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (on) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                VButton(
                    if (doneToday) "Selesai hari ini" else "Tandai selesai",
                    Icons.Rounded.Check,
                    Modifier.fillMaxWidth()
                ) { vm.toggleHabitToday(h.id) }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

// ============================================================
// Fokus
// ============================================================
@Composable
fun FocusScreen(vm: VyraVM) {
    val left = vm.focusLeft
    val prog = if (vm.focusTotal == 0) 0f else 1f - left.toFloat() / vm.focusTotal
    val td = today()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item { Box(Modifier.fillMaxWidth()) { ScreenTitle("Satu hal dalam satu waktu", "Fokus") } }
        item {
            Ring(prog, 260.dp, 16.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "%02d:%02d".format(left / 60, left % 60),
                        color = Color.White,
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        when {
                            vm.focusDone -> "Sesi selesai"
                            vm.focusRunning -> "Sedang fokus"
                            else -> "Siap mulai"
                        },
                        color = Lavender,
                        fontSize = 14.sp
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 25, 45, 60).forEach { m ->
                    Pill("$m mnt", vm.focusTotal == m * 60) { vm.setFocusMinutes(m) }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                VButton(
                    if (vm.focusRunning) "Jeda" else "Mulai",
                    if (vm.focusRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
                ) { vm.toggleFocus() }
                IconTap(Icons.Rounded.Refresh, Lavender, 24.dp) { vm.resetFocus() }
            }
        }
        item {
            AnimatedVisibility(visible = vm.focusDone, enter = fadeIn(), exit = fadeOut()) {
                GlassCard {
                    Text("Kerja bagus! Satu sesi fokus tercatat.", color = Good, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item {
            GlassCard {
                Text("Hari ini", color = Muted, fontSize = 12.sp)
                Text("${vm.minutesOn(td)} menit fokus", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Total sesi selesai: ${vm.sessions}", color = Lavender, fontSize = 13.sp)
            }
        }
    }
}

// ============================================================
// Arsip
// ============================================================
@Composable
fun ArchiveScreen(vm: VyraVM) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenTitle("Personal Archive", "Arsip") }
        item {
            GlassCard {
                VField(title, { title = it }, "Judul")
                Spacer(Modifier.height(8.dp))
                VField(body, { body = it }, "Isi catatan...", singleLine = false)
                Spacer(Modifier.height(12.dp))
                VButton("Simpan catatan", Icons.Rounded.Add, Modifier.fillMaxWidth()) {
                    vm.addNote(title, body)
                    title = ""
                    body = ""
                }
            }
        }
        if (vm.notes.isEmpty()) item { Empty("Arsip masih kosong.") }
        items(vm.notes, key = { it.id }) { n ->
            GlassCard {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(n.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        if (n.body.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(n.body, color = Lavender, fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    }
                    IconTap(Icons.Rounded.Delete, Bad) { vm.deleteNote(n.id) }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}
