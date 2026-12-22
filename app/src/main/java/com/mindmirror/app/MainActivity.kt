package com.mindmirror.app

import android.content.Context
import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.*

data class Note(val text: String, val mood: Int, val score: Int, val time: Long) {
    val date: LocalDate get() = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()
}

val colors = darkColorScheme(
    primary = Color(0xFFB39DDB), onPrimary = Color(0xFF24104F),
    background = Color(0xFF0F1420), surface = Color(0xFF0F1420),
    surfaceContainer = Color(0xFF171E2E), surfaceContainerHighest = Color(0xFF1C2436)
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
    val a = JSONArray(json)
    return List(a.length()) { i ->
        val o = a.get(i) as? JSONObject
        if (o == null) Note(a.getString(i), 1, 3, System.currentTimeMillis() - i)
        else Note(o.getString("text"), o.getInt("mood"), o.optInt("score", 3), o.getLong("time"))
    }
}

@Composable
fun App() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("journal", Context.MODE_PRIVATE) }
    var notes by remember { mutableStateOf(load(prefs.getString("notes", "[]")!!)) }
    var tab by rememberSaveable { mutableIntStateOf(0) }

    fun save(updated: List<Note>) {
        notes = updated
        val a = JSONArray()
        updated.forEach {
            a.put(JSONObject().put("text", it.text).put("mood", it.mood).put("score", it.score).put("time", it.time))
        }
        prefs.edit().putString("notes", a.toString()).apply()
    }

    val tabs = listOf("🏠" to "الرئيسية", "✍️" to "اكتب", "📖" to "يومياتي", "📊" to "إحصاءات", "⚙️" to "المزيد")
    Scaffold(bottomBar = {
        NavigationBar {
            tabs.forEachIndexed { i, t ->
                NavigationBarItem(
                    selected = tab == i, onClick = { tab = i },
                    icon = { Text(t.first, fontSize = 18.sp) },
                    label = { Text(t.second, fontSize = 11.sp) }
                )
            }
        }
    }) { padding ->
        key(tab) {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                when (tab) {
                    0 -> home(notes) { tab = 1 }
                    1 -> item { WriteScreen { save(listOf(it) + notes); tab = 2 } }
                    2 -> item { Journal(notes) { save(notes - it) } }
                    3 -> stats(notes)
                    else -> item { More { save(emptyList()) } }
                }
            }
        }
    }
}
