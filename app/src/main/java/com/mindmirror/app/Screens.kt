package com.mindmirror.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

val faces = listOf("😞", "🙁", "😐", "🙂", "😄")
val moods = listOf("فرح", "هدوء", "تركيز", "قلق")
val tips = listOf(
    "🌬️ خذ خمسة أنفاس بطيئة، واجعل الزفير أطول من الشهيق.",
    "🚶 امشِ عشر دقائق في الهواء الطلق إن استطعت.",
    "🙏 اكتب ثلاثة أشياء أنت ممتن لها اليوم.",
    "📵 ابتعد عن الشاشة نصف ساعة قبل النوم.",
    "💬 تواصل مع شخص تثق به، ولو برسالة قصيرة.",
    "✅ قسّم مهمتك الكبيرة إلى خطوة صغيرة وابدأ بها."
)

@Composable
fun Title(text: String) = Text(text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun Bar(label: String, fraction: Float, value: String) {
    Text("$label  $value", fontSize = 14.sp)
    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(8.dp))
}

fun average(list: List<Note>) = if (list.isEmpty()) "—" else "%.1f/5".format(list.map { it.score }.average())

fun LazyListScope.home(notes: List<Note>, write: () -> Unit) {
    item { Title("مرحباً 👋") }
    item {
        val days = notes.map { it.date }.toSet()
        var day = LocalDate.now()
        if (day !in days) day = day.minusDays(1)
        var streak = 0
        while (day in days) { streak++; day = day.minusDays(1) }
        Panel {
            Text("🔥 أيام متتالية: $streak")
            Text("📖 عدد الملاحظات: ${notes.size}")
            Text("💜 متوسط مزاج آخر 7 أيام: " + average(notes.filter { it.date > LocalDate.now().minusDays(7) }))
            Button(onClick = write, modifier = Modifier.fillMaxWidth()) { Text("اكتب عن يومك") }
        }
    }
    item {
        Panel {
            Text("نصيحة اليوم", fontWeight = FontWeight.Bold)
            Text(tips[LocalDate.now().dayOfYear % tips.size])
        }
    }
}

@Composable
fun WriteScreen(save: (Note) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var score by rememberSaveable { mutableIntStateOf(3) }
    var mood by rememberSaveable { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Title("كيف كان يومك؟")
        Panel {
            Text("قيّم مزاجك: $score من 5")
            Row {
                faces.forEachIndexed { i, face ->
                    TextButton(onClick = { score = i + 1 }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(0.dp)) {
                        Text(face, fontSize = if (score == i + 1) 36.sp else 22.sp)
                    }
                }
            }
            moods.indices.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { i ->
                        FilterChip(mood == i, { mood = i }, { Text(moods[i]) }, Modifier.weight(1f))
                    }
                }
            }
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().height(180.dp),
                placeholder = { Text("اكتب ما حدث معك...") })
            Button(
                onClick = { save(Note(text.trim(), mood, score, System.currentTimeMillis())) },
                enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth()
            ) { Text("حفظ") }
        }
    }
}

@Composable
fun Journal(notes: List<Note>, delete: (Note) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var pending by remember { mutableStateOf<Note?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Title("يومياتي")
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("🔍 ابحث في ذكرياتك") })
        val found = notes.filter { it.text.contains(query, ignoreCase = true) }
        if (found.isEmpty()) Text("لا توجد ملاحظات")
        found.forEach { note ->
            Panel {
                Text("${faces[note.score - 1]} ${moods[note.mood]} · ${note.date}", color = MaterialTheme.colorScheme.primary)
                Text(note.text)
                TextButton(onClick = { pending = note }) { Text("حذف") }
            }
        }
    }
    pending?.let { note ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("حذف الملاحظة؟") },
            confirmButton = { TextButton(onClick = { delete(note); pending = null }) { Text("حذف") } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("إلغاء") } }
        )
    }
}

fun LazyListScope.stats(notes: List<Note>) {
    item { Title("إحصاءاتي") }
    item {
        Panel {
            Text("المزاج خلال آخر 7 أيام", fontWeight = FontWeight.Bold)
            (0L..6L).forEach { back ->
                val day = LocalDate.now().minusDays(back)
                val list = notes.filter { it.date == day }
                val value = if (list.isEmpty()) 0f else list.map { it.score }.average().toFloat()
                Bar("${day.dayOfMonth}/${day.monthValue}", value / 5f, average(list))
            }
        }
    }
    item {
        Panel {
            Text("توزيع المشاعر", fontWeight = FontWeight.Bold)
            moods.forEachIndexed { i, name ->
                val count = notes.count { it.mood == i }
                Bar(name, count.toFloat() / maxOf(notes.size, 1), "$count")
            }
        }
    }
}
