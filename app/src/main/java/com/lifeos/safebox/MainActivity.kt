package com.lifeos.safebox

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.app.TimePickerDialog
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val Bg = Color(0xFF090810)
private val CardBg = Color(0xFF191523)
private val Purple = Color(0xFF9B6BFF)
private val Muted = Color(0xFFAAA5B8)
private val White = Color(0xFFF5F1FF)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LifeOsApp(this@MainActivity) }
    }
}

@Composable
private fun LifeOsApp(activity: FragmentActivity) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("lifeos_data", Context.MODE_PRIVATE) }
    val vault = remember { SecureVault(context) }
    val tasks = remember { mutableStateListOf<String>().apply { addAll(prefs.getStringSet("tasks", emptySet())?.sorted() ?: emptyList()) } }
    val goals = remember { mutableStateListOf<String>().apply { addAll(prefs.getStringSet("goals", emptySet())?.sorted() ?: emptyList()) } }
    var page by remember { mutableStateOf("Обзор") }
    MaterialTheme(colorScheme = darkColorScheme(primary = Purple, background = Bg, surface = CardBg, onBackground = White, onSurface = White)) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = CardBg) {
                    listOf("Обзор", "Задачи", "Цели", "Календарь", "SafeBox").forEach { item ->
                        val icon = when (item) {
                            "Обзор" -> Icons.Default.Home
                            "Задачи" -> Icons.Default.CheckCircle
                            "Цели" -> Icons.Default.Flag
                            "Календарь" -> Icons.Default.DateRange
                            else -> Icons.Default.Lock
                        }
                        NavigationBarItem(
                            selected = page == item, onClick = { page = item },
                            icon = { Icon(icon, contentDescription = item) },
                            label = { Text(item, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = White, selectedTextColor = Color(0xFFD4C1FF), indicatorColor = Color(0xFF49326F), unselectedIconColor = Muted, unselectedTextColor = Muted)
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (page) {
                    "Обзор" -> HomeScreen(tasks, goals, { page = "Задачи" }, { page = "Цели" })
                    "Задачи" -> TasksScreen(tasks) {
                        prefs.edit().putStringSet("tasks", tasks.toSet()).apply()
                        updateLifeOsWidgets(activity)
                    }
                    "Цели" -> GoalsScreen(goals) { prefs.edit().putStringSet("goals", goals.toSet()).apply() }
                    "Календарь" -> CalendarScreen(prefs)
                    else -> SafeBoxScreen(vault, prefs, activity)
                }
            }
        }
    }
}

@Composable
private fun PageHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
        Text(title, color = White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun HomeScreen(tasks: SnapshotStateList<String>, goals: SnapshotStateList<String>, onTasks: () -> Unit, onGoals: () -> Unit) {
    val date = SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(Date()).replaceFirstChar { it.uppercase() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            PageHeader("Твой LifeOS", date)
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF54318B), Color(0xFF211832), CardBg))).padding(22.dp)
            ) {
                Text("Держи фокус", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Маленькие шаги каждый день превращаются в большой результат.", color = Color(0xFFE0D5F5), fontSize = 13.sp)
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatPill(tasks.size.toString(), "задач")
                    StatPill(tasks.count { taskDone(it) }.toString(), "выполнено")
                    StatPill(goals.size.toString(), "целей")
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("Твой день", color = White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
            Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeTile("Задачи", "${tasks.count { !taskDone(it) }} осталось", Icons.Default.CheckCircle, Modifier.weight(1f), onTasks)
                HomeTile("Цели", "${goals.size} активных", Icons.Default.Flag, Modifier.weight(1f), onGoals)
            }
            Text("Быстрый доступ", color = White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
            Card(Modifier.fillMaxWidth().padding(18.dp), colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, null, tint = Purple, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("SafeBox", color = White, fontWeight = FontWeight.SemiBold)
                        Text("Пароли и личные заметки под защитой", color = Muted, fontSize = 12.sp)
                    }
                }
            }
            Text("Фокус на сегодня", color = White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
            if (tasks.isEmpty()) Text("Пока чистый лист. Добавь первую задачу.", color = Muted, modifier = Modifier.padding(20.dp))
            else tasks.sortedBy { taskTime(it).ifBlank { "99:99" } }.take(3).forEach { task ->
                Column(Modifier.padding(horizontal = 22.dp, vertical = 5.dp)) {
                    Text(taskTitle(task), color = if (taskDone(task)) Muted else White,
                        textDecoration = if (taskDone(task)) TextDecoration.LineThrough else null)
                    if (taskTime(task).isNotBlank()) Text(taskTime(task), color = Purple, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun StatPill(value: String, label: String) {
    Column(Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0x337F5BC1)).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(label, color = Color(0xFFE0D5F5), fontSize = 10.sp)
    }
}

@Composable
private fun HomeTile(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, click: () -> Unit) {
    Card(modifier.clickable(onClick = click), colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp)) {
            Icon(icon, null, tint = Purple, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(12.dp))
            Text(title, color = White, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}

private const val TASK_SEPARATOR = "\u001F"
private fun taskDone(raw: String) = raw.startsWith("✓ ")
private fun taskTitle(raw: String): String = raw.removePrefix("✓ ").substringBefore(TASK_SEPARATOR)
private fun taskTime(raw: String): String = raw.removePrefix("✓ ").substringAfter(TASK_SEPARATOR, "")

@Composable
private fun TasksScreen(tasks: SnapshotStateList<String>, persist: () -> Unit) {
    val context = LocalContext.current
    var adding by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var selectedTime by remember { mutableStateOf("") }
    var showTimePicker by remember { mutableStateOf(false) }
    var pickerHour by remember { mutableIntStateOf(8) }
    var pickerMinute by remember { mutableIntStateOf(0) }
    var hourMenu by remember { mutableStateOf(false) }
    var minuteMenu by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            PageHeader("Задачи", "Планируй дела и отмечай результат", Modifier.weight(1f))
            IconButton(onClick = { draft = ""; selectedTime = ""; editingTask = null; adding = true }) { Icon(Icons.Default.AddCircle, "Добавить", tint = Purple, modifier = Modifier.size(30.dp)) }
        }
        if (tasks.isEmpty()) EmptyState("Пока нет задач", "Нажми + и добавь первое дело.")
        else LazyColumn(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(tasks.toList()) { task ->
                Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(taskDone(task), { checked ->
                            val i = tasks.indexOf(task)
                            if (i >= 0) {
                                tasks[i] = (if (checked) "✓ " else "") + taskTitle(task) + if (taskTime(task).isNotBlank()) TASK_SEPARATOR + taskTime(task) else ""
                                persist()
                            }
                        })
                        Column(Modifier.weight(1f).padding(vertical = 5.dp)) {
                            Text(taskTitle(task), color = if (taskDone(task)) Muted else White, textDecoration = if (taskDone(task)) TextDecoration.LineThrough else null)
                            Text(if (taskTime(task).isBlank()) "Время не задано" else "Время: " + taskTime(task), color = if (taskTime(task).isBlank()) Muted else Purple, fontSize = 11.sp)
                        }
                        IconButton(onClick = {
                            draft = taskTitle(task); selectedTime = taskTime(task)
                            editingTask = task; adding = true
                        }) { Icon(Icons.Default.Edit, "Изменить", tint = Muted) }
                        IconButton(onClick = { tasks.remove(task); persist() }) { Icon(Icons.Default.DeleteOutline, "Удалить", tint = Muted) }
                    }
                }
            }
        }
    }
    if (showTimePicker) AlertDialog(
        onDismissRequest = { showTimePicker = false },
        title = { Text("Выбрать время") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Выбери час и минуты", color = Muted, fontSize = 12.sp)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        OutlinedButton(onClick = { hourMenu = true }) {
                            Text(String.format(Locale.US, "%02d", pickerHour), fontSize = 25.sp)
                        }
                        DropdownMenu(expanded = hourMenu, onDismissRequest = { hourMenu = false }) {
                            (0..24).forEach { hour ->
                                DropdownMenuItem(
                                    text = { Text(String.format(Locale.US, "%02d", hour)) },
                                    onClick = {
                                        pickerHour = hour
                                        if (hour == 24) pickerMinute = 0
                                        hourMenu = false
                                    }
                                )
                            }
                        }
                    }
                    Text(":", color = White, fontSize = 27.sp, modifier = Modifier.padding(horizontal = 8.dp))
                    Box {
                        OutlinedButton(onClick = { if (pickerHour != 24) minuteMenu = true }, enabled = pickerHour != 24) {
                            Text(String.format(Locale.US, "%02d", pickerMinute), fontSize = 25.sp)
                        }
                        DropdownMenu(expanded = minuteMenu, onDismissRequest = { minuteMenu = false }) {
                            (0..59).forEach { minute ->
                                DropdownMenuItem(
                                    text = { Text(String.format(Locale.US, "%02d", minute)) },
                                    onClick = { pickerMinute = minute; minuteMenu = false }
                                )
                            }
                        }
                    }
                }
                Text(
                    if (pickerHour == 24) "24:00 означает полночь в конце суток" else "Доступны все минуты от 00 до 59",
                    color = Muted,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                selectedTime = String.format(Locale.US, "%02d:%02d", pickerHour, pickerMinute)
                showTimePicker = false
            }) { Text("Готово") }
        },
        dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Отмена") } },
        containerColor = CardBg
    )
    if (adding) AlertDialog(
        onDismissRequest = { adding = false },
        title = { Text("Новая задача") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(draft, { draft = it }, label = { Text("Что нужно сделать?") }, singleLine = true)
                OutlinedButton(onClick = {
                    val parts = selectedTime.split(":")
                    pickerHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 24) ?: 8
                    pickerMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                    if (pickerHour == 24) pickerMinute = 0
                    showTimePicker = true
                }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Schedule, null); Spacer(Modifier.width(8.dp))
                    Text(if (selectedTime.isBlank()) "Выбрать время" else "Время: " + selectedTime)
                }
                if (selectedTime.isNotBlank()) TextButton(onClick = { selectedTime = "" }) { Text("Убрать время") }
            }
        },
        confirmButton = { TextButton(onClick = {
            if (draft.isNotBlank()) {
                val updated = draft.trim() + if (selectedTime.isNotBlank()) TASK_SEPARATOR + selectedTime else ""
                val old = editingTask
                if (old != null) {
                    val index = tasks.indexOf(old)
                    if (index >= 0) tasks[index] = (if (taskDone(old)) "✓ " else "") + updated
                } else tasks.add(updated)
                persist(); draft = ""; selectedTime = ""; editingTask = null; adding = false
            }
        }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = { adding = false }) { Text("Отмена") } },
        containerColor = CardBg
    )
}

@Composable
private fun GoalsScreen(goals: SnapshotStateList<String>, persist: () -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            PageHeader("Цели", "Держи важное перед глазами", Modifier.weight(1f))
            IconButton(onClick = { adding = true }) { Icon(Icons.Default.AddCircle, "Добавить", tint = Purple, modifier = Modifier.size(30.dp)) }
        }
        if (goals.isEmpty()) EmptyState("Большие планы начинаются здесь", "Добавь цель, к которой хочешь прийти.")
        else LazyColumn(contentPadding = PaddingValues(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(goals.toList()) { goal ->
                Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(18.dp)) {
                    Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Flag, null, tint = Purple)
                        Spacer(Modifier.width(12.dp))
                        Text(goal, Modifier.weight(1f), color = White)
                        IconButton(onClick = { goals.remove(goal); persist() }) { Icon(Icons.Default.DeleteOutline, null, tint = Muted) }
                    }
                }
            }
        }
    }
    if (adding) AlertDialog(
        onDismissRequest = { adding = false },
        title = { Text("Новая цель") },
        text = { OutlinedTextField(draft, { draft = it }, label = { Text("Например: выучить английский") }) },
        confirmButton = { TextButton(onClick = { if (draft.isNotBlank()) { goals.add(draft.trim()); persist(); draft = ""; adding = false } }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = { adding = false }) { Text("Отмена") } },
        containerColor = CardBg
    )
}

private data class CalendarEvent(val id: String, val title: String, val date: String)

@Composable
private fun CalendarScreen(prefs: android.content.SharedPreferences) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val monthCalendar = remember {
        java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_MONTH, 1)
        }
    }
    var displayedMonth by remember { mutableStateOf(monthCalendar.clone() as java.util.Calendar) }
    var selectedDate by remember { mutableStateOf(today) }
    var editing by remember { mutableStateOf(false) }
    var goalDraft by remember { mutableStateOf("") }
    var notesDraft by remember { mutableStateOf("") }

    val plans = remember {
        mutableStateMapOf<String, Pair<String, String>>().apply {
            try {
                val raw = prefs.getString("calendar_day_plans", null)
                if (!raw.isNullOrBlank()) {
                    val json = org.json.JSONObject(raw)
                    val keys = json.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val item = json.optJSONObject(key) ?: continue
                        put(key, item.optString("goal") to item.optString("notes"))
                    }
                }
            } catch (_: Exception) { clear() }
        }
    }
    val events = remember {
        mutableStateListOf<CalendarEvent>().apply {
            try {
                val raw = prefs.getString("calendar_events", null)
                if (!raw.isNullOrBlank()) {
                    val array = org.json.JSONArray(raw)
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        add(CalendarEvent(item.getString("id"), item.getString("title"), item.getString("date")))
                    }
                }
            } catch (_: Exception) { clear() }
        }
    }

    val year = displayedMonth.get(java.util.Calendar.YEAR)
    val month = displayedMonth.get(java.util.Calendar.MONTH)
    val monthTitle = SimpleDateFormat("LLLL yyyy", Locale("ru")).format(displayedMonth.time)
        .replaceFirstChar { it.uppercase() }
    val firstDay = displayedMonth.get(java.util.Calendar.DAY_OF_WEEK)
    val offset = (firstDay + 5) % 7
    val daysInMonth = displayedMonth.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
    val dayNumbers = (1..42).map { index ->
        val day = index - offset
        if (day in 1..daysInMonth) day else 0
    }
    val selectedPlan = plans[selectedDate] ?: ("" to "")
    val selectedEvents = events.filter { it.date == selectedDate }
    val selectedLabel = try {
        SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDate)!!
        ).replaceFirstChar { it.uppercase() }
    } catch (_: Exception) { selectedDate }

    fun persistPlans() {
        val json = org.json.JSONObject()
        plans.forEach { (date, value) ->
            json.put(date, org.json.JSONObject().put("goal", value.first).put("notes", value.second))
        }
        prefs.edit().putString("calendar_day_plans", json.toString()).apply()
    }
    fun shiftMonth(amount: Int) {
        val next = displayedMonth.clone() as java.util.Calendar
        next.add(java.util.Calendar.MONTH, amount)
        next.set(java.util.Calendar.DAY_OF_MONTH, 1)
        displayedMonth = next
    }
    fun openEditor() {
        val current = plans[selectedDate] ?: ("" to "")
        goalDraft = current.first
        notesDraft = current.second
        editing = true
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PageHeader("Календарь", "Выбирай день и задавай ему направление")
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(Modifier.padding(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { shiftMonth(-1) }) {
                            Icon(Icons.Default.ChevronLeft, "Предыдущий месяц", tint = Purple)
                        }
                        Text(
                            monthTitle,
                            modifier = Modifier.weight(1f),
                            color = White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        IconButton(onClick = { shiftMonth(1) }) {
                            Icon(Icons.Default.ChevronRight, "Следующий месяц", tint = Purple)
                        }
                    }
                    Row(Modifier.fillMaxWidth()) {
                        listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { label ->
                            Text(
                                label,
                                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                                color = Muted,
                                fontSize = 11.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    dayNumbers.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth()) {
                            week.forEach { day ->
                                val dateKey = if (day == 0) "" else String.format(
                                    Locale.US, "%04d-%02d-%02d", year, month + 1, day
                                )
                                val isSelected = dateKey.isNotEmpty() && dateKey == selectedDate
                                val isToday = dateKey.isNotEmpty() && dateKey == today
                                val hasContent = dateKey.isNotEmpty() &&
                                    ((plans[dateKey]?.first?.isNotBlank() == true) ||
                                     events.any { it.date == dateKey })
                                Box(
                                    modifier = Modifier.weight(1f).padding(2.dp).height(43.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(
                                            when {
                                                isSelected -> Purple
                                                isToday -> Color(0xFF382653)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .clickable(enabled = day != 0) { selectedDate = dateKey },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (day != 0) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                day.toString(),
                                                color = if (isSelected) Color.White else White,
                                                fontSize = 14.sp,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                            )
                                            if (hasContent) {
                                                Box(
                                                    Modifier.padding(top = 2.dp).size(4.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(if (isSelected) Color.White else Purple)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(7.dp).clip(RoundedCornerShape(8.dp)).background(Purple))
                        Spacer(Modifier.width(6.dp))
                        Text("Есть планы", color = Muted, fontSize = 10.sp)
                        Spacer(Modifier.width(16.dp))
                        Box(Modifier.size(7.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF382653)))
                        Spacer(Modifier.width(6.dp))
                        Text("Сегодня", color = Muted, fontSize = 10.sp)
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(selectedLabel, color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("Твой план на этот день", color = Muted, fontSize = 12.sp)
                    }
                    TextButton(onClick = { openEditor() }) {
                        Icon(Icons.Default.Edit, null, tint = Purple, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (selectedPlan.first.isBlank() && selectedPlan.second.isBlank()) "Заполнить" else "Изменить")
                    }
                }
                Spacer(Modifier.height(9.dp))
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { openEditor() },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF211A30)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(17.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Flag, null, tint = Purple)
                            Spacer(Modifier.width(8.dp))
                            Text("ГЛАВНАЯ ЦЕЛЬ ДНЯ", color = Color(0xFFC9B5F5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            selectedPlan.first.ifBlank { "Какой один важный результат ты хочешь получить сегодня?" },
                            color = if (selectedPlan.first.isBlank()) Muted else White,
                            fontSize = 16.sp,
                            fontWeight = if (selectedPlan.first.isBlank()) FontWeight.Normal else FontWeight.SemiBold
                        )
                        if (selectedPlan.second.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = Color(0xFF40334F))
                            Spacer(Modifier.height(10.dp))
                            Text("Заметки", color = Muted, fontSize = 11.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(selectedPlan.second, color = White, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("События", color = White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(7.dp))
                if (selectedEvents.isEmpty()) {
                    Text("На этот день пока нет событий.", color = Muted, fontSize = 12.sp)
                } else {
                    selectedEvents.forEach { event ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp),
                            colors = CardDefaults.cardColors(containerColor = CardBg),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 13.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Event, null, tint = Purple)
                                Spacer(Modifier.width(9.dp))
                                Text(event.title, Modifier.weight(1f), color = White, fontSize = 13.sp)
                                IconButton(onClick = {
                                    events.remove(event)
                                    val array = org.json.JSONArray()
                                    events.forEach { e ->
                                        array.put(org.json.JSONObject().put("id", e.id).put("title", e.title).put("date", e.date))
                                    }
                                    prefs.edit().putString("calendar_events", array.toString()).apply()
                                }) {
                                    Icon(Icons.Default.DeleteOutline, "Удалить", tint = Muted)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val current = selectedDate
                        val newEvent = CalendarEvent(UUID.randomUUID().toString(), "Новое событие", current)
                        events.add(newEvent)
                        val array = org.json.JSONArray()
                        events.forEach { e ->
                            array.put(org.json.JSONObject().put("id", e.id).put("title", e.title).put("date", e.date))
                        }
                        prefs.edit().putString("calendar_events", array.toString()).apply()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(7.dp))
                    Text("Добавить событие на этот день")
                }
            }
        }
    }

    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("План на $selectedLabel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = goalDraft,
                        onValueChange = { goalDraft = it },
                        label = { Text("Самая важная цель дня") },
                        placeholder = { Text("Что обязательно хочешь сделать?") },
                        minLines = 2
                    )
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        label = { Text("Заметки и другие планы") },
                        placeholder = { Text("Время, идеи, напоминания...") },
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (goalDraft.isBlank() && notesDraft.isBlank()) plans.remove(selectedDate)
                    else plans[selectedDate] = goalDraft.trim() to notesDraft.trim()
                    persistPlans()
                    editing = false
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) { Text("Отмена") }
            },
            containerColor = CardBg
        )
    }
}
private fun launchBiometric(activity: FragmentActivity, onSuccess: () -> Unit, onFailure: (String) -> Unit) {
    val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { onSuccess() }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) { onFailure(errString.toString()) }
            override fun onAuthenticationFailed() { onFailure("Отпечаток не распознан") }
        })
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Открыть SafeBox")
        .setSubtitle("Подтверди личность отпечатком пальца")
        .setNegativeButtonText("Отмена")
        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        .build()
    prompt.authenticate(info)
}

@Composable
private fun SafeBoxScreen(vault: SecureVault, prefs: android.content.SharedPreferences, activity: FragmentActivity) {
    val context = LocalContext.current
    var unlocked by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<VaultEntry?>(null) }
    val entries = remember { mutableStateListOf<VaultEntry>() }
    val hasPin = vault.hasPin()
    val biometricAvailable = remember { BiometricManager.from(context).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS }
    var biometricEnabled by remember { mutableStateOf(prefs.getBoolean("safebox_biometric_enabled", false)) }
    Column(Modifier.fillMaxSize()) {
        PageHeader("SafeBox", "Твоё приватное хранилище")
        if (!unlocked) {
            Card(Modifier.fillMaxWidth().padding(horizontal = 18.dp), colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Lock, null, tint = Purple, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(14.dp))
                    Text(if (hasPin) "Хранилище заблокировано" else "Создай PIN-код", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(if (hasPin) "Введи PIN, чтобы открыть SafeBox." else "Задай PIN из 4–12 цифр.", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(pin, { value -> if (value.length <= 12 && value.all(Char::isDigit)) pin = value },
                        label = { Text("PIN-код") }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                    if (error.isNotBlank()) Text(error, color = Color(0xFFFF8B9A), fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = {
                        try {
                            if (hasPin) {
                                if (vault.verifyPin(pin)) { entries.clear(); entries.addAll(vault.entries()); unlocked = true; error = "" } else error = "Неверный PIN-код"
                            } else { vault.setPin(pin); unlocked = true; error = "" }
                            pin = ""
                        } catch (e: Exception) { error = e.message ?: "Не удалось сохранить PIN" }
                    }, enabled = pin.length >= 4, colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                        Text(if (hasPin) "Открыть SafeBox" else "Создать хранилище")
                    }
                    if (hasPin && biometricEnabled && biometricAvailable) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = {
                            launchBiometric(activity, { entries.clear(); entries.addAll(vault.entries()); unlocked = true; error = "" }, { error = it })
                        }) {
                            Icon(Icons.Default.Fingerprint, null)
                            Spacer(Modifier.width(7.dp))
                            Text("Открыть отпечатком")
                        }
                    }
                }
            }
            Text("Данные остаются на этом устройстве. Секреты зашифрованы локально.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(22.dp))
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Хранилище открыто", color = Color(0xFF9CE4B0), fontWeight = FontWeight.SemiBold)
                    Text("${entries.size} записей", color = Muted, fontSize = 12.sp)
                }
                if (biometricAvailable && !biometricEnabled) {
                    IconButton(onClick = {
                        launchBiometric(activity, { prefs.edit().putBoolean("safebox_biometric_enabled", true).apply(); biometricEnabled = true }, { error = it })
                    }) { Icon(Icons.Default.Fingerprint, "Включить отпечаток", tint = Purple) }
                }
                IconButton(onClick = { unlocked = false; entries.clear() }) { Icon(Icons.Default.Lock, "Заблокировать", tint = Purple) }
                IconButton(onClick = { adding = true }) { Icon(Icons.Default.AddCircle, "Добавить", tint = Purple, modifier = Modifier.size(29.dp)) }
            }
            if (entries.isEmpty()) EmptyState("Пока здесь пусто", "Добавь первый пароль или секретную заметку.")
            else LazyColumn(contentPadding = PaddingValues(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(entries.toList(), key = { it.id }) { entry ->
                    Card(Modifier.fillMaxWidth().clickable { selected = entry }, colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(17.dp)) {
                        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Key, null, tint = Purple)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(entry.title, color = White, fontWeight = FontWeight.SemiBold)
                                Text(entry.username.ifBlank { "Секретная запись" }, color = Muted, fontSize = 12.sp)
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = Muted)
                        }
                    }
                }
            }
        }
    }
    if (adding) AlertDialog(
        onDismissRequest = { adding = false },
        title = { Text("Новая запись") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Название") }, singleLine = true)
                OutlinedTextField(username, { username = it }, label = { Text("Логин (необязательно)") }, singleLine = true)
                OutlinedTextField(secret, { secret = it }, label = { Text("Пароль или секрет") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                TextButton(onClick = { secret = makePassword() }) { Text("Сгенерировать пароль") }
            }
        },
        confirmButton = { TextButton(onClick = {
            if (title.isNotBlank() && secret.isNotBlank()) {
                entries.add(VaultEntry(UUID.randomUUID().toString(), title.trim(), username.trim(), secret))
                vault.save(entries.toList()); title = ""; username = ""; secret = ""; adding = false
            }
        }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = { adding = false }) { Text("Отмена") } },
        containerColor = CardBg
    )
    selected?.let { entry ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(entry.title) },
            text = { Column {
                if (entry.username.isNotBlank()) Text("Логин: ${entry.username}", color = Muted)
                Spacer(Modifier.height(8.dp))
                Text("Секрет: ${entry.secret}", color = White)
            } },
            confirmButton = { TextButton(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(entry.title, entry.secret))
                selected = null
            }) { Text("Копировать") } },
            dismissButton = { TextButton(onClick = {
                entries.remove(entry); vault.save(entries.toList()); selected = null
            }) { Text("Удалить") } },
            containerColor = CardBg
        )
    }
}

private fun makePassword(): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#%&*"
    val random = SecureRandom()
    return buildString { repeat(18) { append(chars[random.nextInt(chars.length)]) } }
}

@Composable
private fun EmptyState(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.Inbox, null, tint = Purple, modifier = Modifier.size(42.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, color = White, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, color = Muted, fontSize = 12.sp)
    }
}
