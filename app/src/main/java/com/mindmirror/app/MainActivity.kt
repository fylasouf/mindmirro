package com.mindmirror.app

import android.content.Context
import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class Note(val text: String, val mood: Int, val time: Long) {
    val date: LocalDate get() = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()
}

val moods = listOf("😊 فرح", "😌 هدوء", "🎯 تركيز", "😟 قلق")
val moodColors = listOf(Color(0xFFF6B85C), Color(0xFF4FD1B5), Color(0xFF6EA8FF), Color(0xFFF2708A))

val colors = darkColorScheme(
    primary = Color(0xFF4FD1B5),
    onPrimary = Color(0xFF06221C),
    background = Color(0xFF0E1116),
    surface = Color(0xFF0E1116),
    surfaceContainer = Color(0xFF171C24),
    surfaceContainerHighest = Color(0xFF1B212B)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(TRANSPARENT), SystemBarStyle.dark(TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = colors) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { App() }
            }
        }
    }
}

fun load(json: String): List<Note> {
    val array = JSONArray(json)
    return List(array.length()) { i ->
        // الملاحظات القديمة كانت نصاً فقط
        when (val item = array.get(i)) {
            is JSONObject -> Note(item.getString("text"), item.getInt("mood"), item.getLong("time"))
            else -> Note(item.toString(), 1, System.currentTimeMillis() - i)
        }
    }
}

@Composable
fun App() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("journal", Context.MODE_PRIVATE) }
    var notes by remember { mutableStateOf(load(prefs.getString("notes", "[]")!!)) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var text by rememberSaveable { mutableStateOf("") }
    var mood by rememberSaveable { mutableIntStateOf(0) }

    fun save(updated: List<Note>) {
        notes = updated
        val array = JSONArray()
        updated.forEach {
            array.put(JSONObject().put("text", it.text).put("mood", it.mood).put("time", it.time))
        }
        prefs.edit().putString("notes", array.toString()).apply()
    }

    Scaffold(bottomBar = {
        NavigationBar {
            listOf("📝" to "يومياتي", "📊" to "إحصاءاتي").forEachIndexed { i, item ->
                NavigationBarItem(
                    selected = tab == i,
                    onClick = { tab = i },
                    icon = { Text(item.first, fontSize = 20.sp) },
                    label = { Text(item.second) }
                )
            }
        }
    }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            if (tab == 0) {
                item { Title("كيف كان يومك؟") }
                item {
                    Panel {
                        moods.indices.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { i ->
                                    FilterChip(
                                        selected = mood == i,
                                        onClick = { mood = i },
                                        label = { Text(moods[i]) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            placeholder = { Text("اكتب ما حدث معك...") },
                            modifier = Modifier.fillMaxWidth().height(130.dp).padding(vertical = 8.dp),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Button(
                            onClick = {
                                save(listOf(Note(text.trim(), mood, System.currentTimeMillis())) + notes)
                                text = ""
                            },
                            enabled = text.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("حفظ") }
                    }
                }
                items(notes, key = { it.time }) { note ->
                    Panel {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).background(moodColors[note.mood], RoundedCornerShape(5.dp)))
                            Text(
                                "  ${moods[note.mood]} · ${note.date.format(DateTimeFormatter.ofPattern("d MMMM", Locale("ar")))}",
                                Modifier.weight(1f), fontSize = 13.sp
                            )
                            TextButton(onClick = { save(notes - note) }) { Text("حذف") }
                        }
                        Text(note.text)
                    }
                }
            } else {
                item { Title("إحصاءاتي") }
                item {
                    val days = notes.map { it.date }.toSet()
                    var day = LocalDate.now()
                    if (day !in days) day = day.minusDays(1)
                    var streak = 0
                    while (day in days) { streak++; day = day.minusDays(1) }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Stat("🔥 أيام متتالية", streak, Modifier.weight(1f))
                        Stat("📖 الملاحظات", notes.size, Modifier.weight(1f))
                    }
                }
                item {
                    Panel {
                        Text("توزيع المشاعر", fontWeight = FontWeight.Bold)
                        if (notes.isEmpty()) Text("اكتب أول ملاحظة لتظهر النتائج")
                        else {
                            Canvas(Modifier.padding(24.dp).size(160.dp).align(Alignment.CenterHorizontally)) {
                                var start = -90f
                                moodColors.forEachIndexed { i, color ->
                                    val sweep = 360f * notes.count { it.mood == i } / notes.size
                                    drawArc(color, start, sweep, false, style = Stroke(28.dp.toPx()))
                                    start += sweep
                                }
                            }
                            moods.forEachIndexed { i, name ->
                                Text("$name: ${notes.count { it.mood == i }}", color = moodColors[i])
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Title(text: String) = Text(text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

@Composable
fun Panel(modifier: Modifier = Modifier.fillMaxWidth(), content: @Composable ColumnScope.() -> Unit) {
    Card(modifier, shape = RoundedCornerShape(20.dp)) { Column(Modifier.padding(14.dp), content = content) }
}

@Composable
fun Stat(label: String, value: Int, modifier: Modifier) = Panel(modifier) {
    Text("$value", style = MaterialTheme.typography.headlineLarge)
    Text(label, fontSize = 13.sp)
}
