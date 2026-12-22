package com.mindmirror.app

import android.Manifest
import android.app.*
import android.content.*
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Calendar

fun settings(c: Context): SharedPreferences = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

fun schedule(c: Context) {
    val s = settings(c)
    val alarm = c.getSystemService(AlarmManager::class.java)
    val intent = PendingIntent.getBroadcast(c, 0, Intent(c, ReminderReceiver::class.java), PendingIntent.FLAG_IMMUTABLE)
    alarm.cancel(intent)
    if (!s.getBoolean("on", false)) return
    val time = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, s.getInt("hour", 20))
        set(Calendar.MINUTE, s.getInt("minute", 0))
        set(Calendar.SECOND, 0)
        if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
    }
    alarm.setInexactRepeating(AlarmManager.RTC_WAKEUP, time.timeInMillis, AlarmManager.INTERVAL_DAY, intent)
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED) return schedule(c)
        val manager = c.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("daily", "التذكير اليومي", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(c, 1, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        manager.notify(1, Notification.Builder(c, "daily")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("كيف كان يومك؟ 💜")
            .setContentText("خذ دقيقة واكتب عنه")
            .setContentIntent(open).setAutoCancel(true).build())
    }
}

@Composable
fun More(deleteAll: () -> Unit) {
    val c = LocalContext.current
    val s = remember { settings(c) }
    var on by remember { mutableStateOf(s.getBoolean("on", false)) }
    var hour by remember { mutableIntStateOf(s.getInt("hour", 20)) }
    var minute by remember { mutableIntStateOf(s.getInt("minute", 0)) }
    var confirm by remember { mutableStateOf(false) }

    fun apply(value: Boolean) {
        on = value
        s.edit().putBoolean("on", value).putInt("hour", hour).putInt("minute", minute).apply()
        schedule(c)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { apply(it) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Title("المزيد")
        Panel {
            Text("🔔 التذكير اليومي")
            Switch(checked = on, onCheckedChange = {
                if (it && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else apply(it)
            })
            OutlinedButton(onClick = {
                TimePickerDialog(c, { _, h, m -> hour = h; minute = m; apply(on) }, hour, minute, true).show()
            }) { Text("الوقت: %02d:%02d".format(hour, minute)) }
        }
        Panel {
            Text("💡 نصائح")
            tips.forEach { Text(it) }
        }
        Panel {
            Text("🔒 ملاحظاتك محفوظة على هاتفك فقط. التطبيق للتأمل وليس بديلاً عن المختص.")
            TextButton(onClick = { confirm = true }) { Text("حذف كل الملاحظات") }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("حذف كل الملاحظات نهائياً؟") },
        confirmButton = { TextButton(onClick = { deleteAll(); confirm = false }) { Text("حذف") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("إلغاء") } }
    )
}
