package com.lifeos.safebox

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LifeOsApp() }
    }
}

@Composable
private fun LifeOsApp() {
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
                    "Задачи" -> TasksScreen(tasks) { prefs.edit().putStringSet("tasks", tasks.toSet()).apply() }
                    "Цели" -> GoalsScreen(goals) { prefs.edit().putStringSet("goals", goals.toSet()).apply() }
                    "Календарь" -> CalendarScreen(prefs)
                    else -> SafeBoxScreen(vault)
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
                    StatPill(tasks.count { it.startsWith("✓ ") }.toString(), "выполнено")
                    StatPill(goals.size.toString(), "целей")
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("Твой день", color = White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
            Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeTile("Задачи", "${tasks.count { !it.startsWith("✓ ") }} осталось", Icons.Default.CheckCircle, Modifier.weight(1f), onTasks)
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
            else tasks.take(3).forEach { task ->
                Text(task.removePrefix("✓ "), color = if (task.startsWith("✓ ")) Muted else White,
                    textDecoration = if (task.startsWith("✓ ")) TextDecoration.LineThrough else null,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 5.dp))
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

@Composable
private fun TasksScreen(tasks: SnapshotStateList<String>, persist: () -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            PageHeader("Задачи", "Планируй дела и отмечай результат", Modifier.weight(1f))
            IconButton(onClick = { adding = true }) { Icon(Icons.Default.AddCircle, "Добавить", tint = Purple, modifier = Modifier.size(30.dp)) }
        }
        if (tasks.isEmpty()) EmptyState("Пока нет задач", "Нажми + и добавь первое дело.")
        else LazyColumn(contentPadding = PaddingValues(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(tasks.toList()) { task ->
                Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(task.startsWith("✓ "), { checked ->
                            val i = tasks.indexOf(task)
                            if (i >= 0) { tasks[i] = if (checked) "✓ ${task.removePrefix("✓ ")}" else task.removePrefix("✓ "); persist() }
                        })
                        Text(task.removePrefix("✓ "), Modifier.weight(1f), color = if (task.startsWith("✓ ")) Muted else White,
                            textDecoration = if (task.startsWith("✓ ")) TextDecoration.LineThrough else null)
                        IconButton(onClick = { tasks.remove(task); persist() }) { Icon(Icons.Default.DeleteOutline, "Удалить", tint = Muted) }
                    }
                }
            }
        }
    }
    if (adding) AlertDialog(
        onDismissRequest = { adding = false },
        title = { Text("Новая задача") },
        text = { OutlinedTextField(draft, { draft = it }, label = { Text("Что нужно сделать?") }, singleLine = true) },
        confirmButton = { TextButton(onClick = { if (draft.isNotBlank()) { tasks.add(draft.trim()); persist(); draft = ""; adding = false } }) { Text("Добавить") } },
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
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val events = remember {
        mutableStateListOf<CalendarEvent>().apply {
            val raw = prefs.getString("calendar_events", null)
            if (!raw.isNullOrBlank()) {
                try {
                    val array = org.json.JSONArray(raw)
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        add(CalendarEvent(item.getString("id"), item.getString("title"), item.getString("date")))
                    }
                } catch (_: Exception) { clear() }
            }
        }
    }
    var adding by remember { mutableStateOf(false) }
    var draftTitle by remember { mutableStateOf("") }
    var draftDate by remember { mutableStateOf(today) }
    fun persistEvents() {
        val array = org.json.JSONArray()
        events.forEach { event ->
            array.put(org.json.JSONObject().put("id", event.id).put("title", event.title).put("date", event.date))
        }
        prefs.edit().putString("calendar_events", array.toString()).apply()
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            PageHeader("Календарь", "Планы и важные даты", Modifier.weight(1f))
            FilledIconButton(onClick = { draftTitle = ""; draftDate = today; adding = true },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Purple, contentColor = Color.White)) {
                Icon(Icons.Default.Add, contentDescription = "Добавить событие")
            }
        }
        if (events.isEmpty()) {
            EmptyState("Пока нет событий", "Нажми +, чтобы добавить встречу, дедлайн или напоминание.")
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(events.sortedBy { it.date }, key = { it.id }) { event ->
                    Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                        Row(Modifier.fillMaxWidth().padding(start = 15.dp, end = 7.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Event, null, tint = Purple)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(event.title, color = White, fontWeight = FontWeight.SemiBold)
                                Text(event.date, color = Muted, fontSize = 12.sp)
                            }
                            IconButton(onClick = { events.remove(event); persistEvents() }) {
                                Icon(Icons.Default.DeleteOutline, "Удалить событие", tint = Muted)
                            }
                        }
                    }
                }
            }
        }
    }
    if (adding) AlertDialog(
        onDismissRequest = { adding = false },
        title = { Text("Новое событие") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(draftTitle, { draftTitle = it }, label = { Text("Название события") }, singleLine = true)
                OutlinedTextField(draftDate, { draftDate = it.take(10) }, label = { Text("Дата (ГГГГ-ММ-ДД)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Text("Например: 2026-12-25", color = Muted, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val validDate = try {
                    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
                    format.parse(draftDate) != null && format.format(format.parse(draftDate)!!) == draftDate
                } catch (_: Exception) { false }
                if (draftTitle.isNotBlank() && validDate) {
                    events.add(CalendarEvent(UUID.randomUUID().toString(), draftTitle.trim(), draftDate))
                    persistEvents()
                    adding = false
                }
            }, enabled = draftTitle.isNotBlank() && draftDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = { adding = false }) { Text("Отмена") } },
        containerColor = CardBg
    )
}

@Composable
private fun SafeBoxScreen(vault: SecureVault) {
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
                }
            }
            Text("Данные остаются на этом устройстве. Секреты зашифрованы локально.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(22.dp))
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Хранилище открыто", color = Color(0xFF9CE4B0), fontWeight = FontWeight.SemiBold)
                    Text("${entries.size} записей", color = Muted, fontSize = 12.sp)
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
