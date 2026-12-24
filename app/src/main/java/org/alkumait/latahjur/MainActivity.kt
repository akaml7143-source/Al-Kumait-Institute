package org.alkumait.latahjur

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Petrol = Color(0xFF0D5148)
private val Gold = Color(0xFFD6B25E)
private val Cream = Color(0xFFF5F1E7)
private val Ink = Color(0xFF242B29)
private val SoftGreen = Color(0xFFE3EEE9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AppDb(applicationContext)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Petrol,
                onPrimary = Color.White,
                secondary = Gold,
                background = Cream,
                surface = Cream,
                onSurface = Ink
            )) {
                LaTahjurApp(database)
            }
        }
    }
}

@Composable
private fun LaTahjurApp(db: AppDb) {
    var role by remember { mutableStateOf("none") }
    var readerId by remember { mutableStateOf(0L) }
    var readerName by remember { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
        when (role) {
            "admin" -> AdminHome(db) { role = "none" }
            "reader" -> ReaderHome(db, readerId, readerName) { role = "none" }
            else -> LoginScreen(
                db = db,
                onAdmin = { role = "admin" },
                onReader = { id, name ->
                    readerId = id
                    readerName = name
                    role = "reader"
                }
            )
        }
    }
}

@Composable
private fun LoginScreen(
    db: AppDb,
    onAdmin: () -> Unit,
    onReader: (Long, String) -> Unit
) {
    var mode by remember { mutableStateOf("admin") }
    var name by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var adminCreated by remember { mutableStateOf(db.hasAdminPin()) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().background(Petrol, RoundedCornerShape(24.dp)).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("لا تَهجُر", color = Gold, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("إدارة الختمة القرآنية اليومية", color = Color.White, fontSize = 17.sp)
                Spacer(Modifier.height(6.dp))
                Text("معهد القرآن الكريم في الكميت – وحدة التلاوة", color = Color.White, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { mode = "admin"; message = "" }) { Text("دخول المسؤول") }
            OutlinedButton(onClick = { mode = "reader"; message = "" }) { Text("دخول القارئ") }
        }
        Spacer(Modifier.height(14.dp))
        if (mode == "admin") {
            Text(if (adminCreated) "أدخل رمز المسؤول" else "إنشاء حساب المسؤول لأول مرة", color = Ink, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.filter(Char::isDigit).take(8); message = "" },
                label = { Text("رمز PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = {
                try {
                    if (adminCreated) {
                        if (db.verifyAdminPin(pin)) onAdmin() else message = "رمز المسؤول غير صحيح"
                    } else {
                        db.setAdminPin(pin)
                        adminCreated = true
                        message = "تم إنشاء رمز المسؤول. أدخله مرة أخرى للدخول."
                        pin = ""
                    }
                } catch (e: Exception) {
                    message = e.message ?: "تعذر إكمال العملية"
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text(if (adminCreated) "دخول" else "إنشاء رمز المسؤول")
            }
        } else {
            Text("دخول حساب القارئ", color = Ink, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = name, onValueChange = { name = it; message = "" }, label = { Text("الاسم الثلاثي") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.filter(Char::isDigit).take(8); message = "" },
                label = { Text("رمز القارئ") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = {
                val reader = db.authenticateReader(name, pin)
                if (reader == null) message = "الاسم أو الرمز غير صحيح، أو أن الحساب موقوف"
                else onReader(reader.id, reader.name)
            }, modifier = Modifier.fillMaxWidth()) { Text("دخول القارئ") }
        }
        if (message.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(message, color = Petrol)
        }
        Spacer(Modifier.height(22.dp))
        Text("يعمل هذا الإصدار محلياً دون إنترنت", color = Ink.copy(alpha = 0.7f), fontSize = 12.sp)
    }
}

@Composable
private fun AdminHome(db: AppDb, onLogout: () -> Unit) {
    var tab by remember { mutableStateOf("الرئيسية") }
    var refresh by remember { mutableIntStateOf(0) }
    val readers = remember(refresh) { db.getReaders() }
    val assignments = remember(refresh) { db.getAssignments() }
    val stats = remember(refresh) { db.getStats() }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().background(Petrol).padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("لا تَهجُر", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("لوحة إدارة المعهد", color = Color.White, fontSize = 12.sp)
            }
            TextButton(onClick = onLogout) { Text("خروج", color = Color.White) }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                "الرئيسية" -> DashboardScreen(stats, assignments.size)
                "الجدول" -> ScheduleScreen(db, readers, assignments) { refresh++ }
                "القراء" -> ReadersScreen(db, readers) { refresh++ }
                "التقارير" -> ReportsScreen(stats)
                else -> SettingsScreen()
            }
        }
        NavigationBar(containerColor = Petrol) {
            val tabs = listOf("الرئيسية", "الجدول", "القراء", "التقارير", "الإعدادات")
            tabs.forEach { item ->
                NavigationBarItem(
                    selected = tab == item,
                    onClick = { tab = item },
                    icon = { Text(when (item) { "الرئيسية" -> "⌂"; "الجدول" -> "▦"; "القراء" -> "♙"; "التقارير" -> "▤"; else -> "⚙" }, color = if (tab == item) Gold else Color.White) },
                    label = { Text(item, fontSize = 10.sp, color = Color.White) }
                )
            }
        }
    }
}

@Composable
private fun PageTitle(title: String, subtitle: String = "") {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Text(title, color = Petrol, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        if (subtitle.isNotBlank()) Text(subtitle, color = Ink.copy(alpha = 0.65f), fontSize = 12.sp)
    }
}

@Composable
private fun DashboardScreen(stats: AppStats, assignmentCount: Int) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        PageTitle("مرحباً بك", "إدارة برنامج الختمة القرآنية اليومية")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("القراء النشطون", stats.activeReaders.toString(), Modifier.weight(1f))
            StatCard("أيام التوزيع", assignmentCount.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("الصفحات المكتملة", stats.completedPages.toString(), Modifier.weight(1f))
            StatCard("إجمالي التكليفات", stats.totalPages.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(18.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Petrol), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("برنامج لكي لا يُهجر", color = Gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Text("وزّع القراءة، وتابع الإنجاز، واحفظ أثر المشاركة.", color = Color.White)
                Spacer(Modifier.height(10.dp))
                Text("الصفحات تُسجّل من 1 إلى 604", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("حالة الإنجاز", color = Ink, fontWeight = FontWeight.Bold)
        val progress = if (stats.totalPages == 0) 0f else stats.completedPages.toFloat() / stats.totalPages.toFloat()
        LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), color = Petrol)
        Text((progress * 100).toInt().toString() + "% من الصفحات المكلفة مكتملة", color = Ink.copy(alpha = 0.75f))
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(value, color = Petrol, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(title, color = Ink, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ReadersScreen(db: AppDb, readers: List<ReaderRow>, onChanged: () -> Unit) {
    var showAdd by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            PageTitle("إدارة القراء", "حساب مستقل لكل قارئ")
            Button(onClick = { showAdd = true }) { Text("إضافة قارئ") }
        }
        OutlinedTextField(value = filter, onValueChange = { filter = it }, label = { Text("البحث باسم القارئ") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(10.dp))
        val visible = readers.filter { it.name.contains(filter, ignoreCase = true) }
        if (visible.isEmpty()) Text("لا يوجد قراء مسجلون. أضف أول قارئ للبدء.", color = Ink)
        visible.forEach { reader ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(reader.name, color = Ink, fontWeight = FontWeight.Bold)
                        Text(if (reader.active) "حساب نشط" else "حساب موقوف", color = if (reader.active) Petrol else Color.Red, fontSize = 12.sp)
                        if (reader.phone.isNotBlank()) Text(reader.phone, color = Ink.copy(alpha = 0.6f), fontSize = 11.sp)
                    }
                    TextButton(onClick = { db.setReaderActive(reader.id, !reader.active); onChanged() }) {
                        Text(if (reader.active) "إيقاف" else "تفعيل", color = Petrol)
                    }
                }
            }
        }
    }
    if (showAdd) AddReaderDialog(db, onDismiss = { showAdd = false }, onSaved = { showAdd = false; onChanged() })
}

@Composable
private fun AddReaderDialog(db: AppDb, onDismiss: () -> Unit, onSaved: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة قارئ") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم الثلاثي") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف (اختياري)") }, singleLine = true)
                OutlinedTextField(value = pin, onValueChange = { pin = it.filter(Char::isDigit).take(8) }, label = { Text("رمز دخول القارئ") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), singleLine = true)
                if (error.isNotBlank()) Text(error, color = Color.Red, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                try {
                    db.addReader(name, phone, pin)
                    onSaved()
                } catch (e: Exception) { error = e.message ?: "تعذر حفظ القارئ" }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun ScheduleScreen(db: AppDb, readers: List<ReaderRow>, assignments: List<AssignmentRow>, onChanged: () -> Unit) {
    var showAdd by remember { mutableStateOf(false) }
    var showAuto by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<AssignmentRow?>(null) }
    var search by remember { mutableStateOf("") }
    val activeReaders = readers.filter { it.active }
    val visible = assignments.filter {
        search.isBlank() ||
            it.date.contains(search, ignoreCase = true) ||
            it.pageOne.toString().contains(search) ||
            it.pageTwo.toString().contains(search) ||
            it.readerOneName.contains(search, ignoreCase = true) ||
            it.readerTwoName.contains(search, ignoreCase = true)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        PageTitle("جدول الختمة", "التكليفات اليومية حسب التاريخ والصفحة")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { showAdd = true }, enabled = activeReaders.size >= 2, modifier = Modifier.weight(1f)) { Text("تكليف يدوي") }
            OutlinedButton(onClick = { showAuto = true }, enabled = activeReaders.size >= 2, modifier = Modifier.weight(1f)) { Text("توزيع تلقائي") }
        }
        if (activeReaders.size < 2) {
            Text("أضف قارئين نشطين على الأقل لإنشاء التكليفات.", color = Ink)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("بحث بالتاريخ أو الصفحة أو اسم القارئ") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        if (visible.isEmpty()) {
            Text(if (assignments.isEmpty()) "لا توجد تكليفات بعد. أضف تكليفاً يدوياً أو استخدم التوزيع التلقائي." else "لا توجد نتائج مطابقة للبحث.", color = Ink)
        } else {
            visible.forEach { a ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(a.date, color = Petrol, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { editing = a }) { Text("تعديل") }
                        }
                        AssignmentLine("الصفحة " + a.pageOne, a.readerOneName, a.doneOne)
                        AssignmentLine("الصفحة " + a.pageTwo, a.readerTwoName, a.doneTwo)
                    }
                }
            }
        }
    }
    if (showAdd) AddAssignmentDialog(db, activeReaders, onDismiss = { showAdd = false }, onSaved = { showAdd = false; onChanged() })
    if (showAuto) AutoDistributionDialog(db, activeReaders, onDismiss = { showAuto = false }, onSaved = { showAuto = false; onChanged() })
    editing?.let { assignment ->
        AddAssignmentDialog(db, activeReaders, initial = assignment, onDismiss = { editing = null }, onSaved = { editing = null; onChanged() })
    }
}

@Composable
private fun AutoDistributionDialog(
    db: AppDb,
    readers: List<ReaderRow>,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    var startDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    var startPage by remember { mutableStateOf("1") }
    var endPage by remember { mutableStateOf("604") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("التوزيع التلقائي للصفحات") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("يوزّع التطبيق صفحتين يومياً على قارئين مختلفين، ويدوّر الأسماء لتحقيق توزيع متوازن.")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("تاريخ البداية YYYY-MM-DD") }, singleLine = true)
                OutlinedTextField(value = startPage, onValueChange = { startPage = it.filter(Char::isDigit).take(3) }, label = { Text("من الصفحة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = endPage, onValueChange = { endPage = it.filter(Char::isDigit).take(3) }, label = { Text("إلى الصفحة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                Text("القراء النشطون: " + readers.size, color = Petrol, fontSize = 12.sp)
                if (error.isNotBlank()) Text(error, color = Color.Red, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                try {
                    db.addAutoAssignments(startDate, startPage.toInt(), endPage.toInt(), readers)
                    onSaved()
                } catch (e: Exception) { error = e.message ?: "تعذر إنشاء التوزيع" }
            }) { Text("إنشاء الجدول") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun AssignmentLine(page: String, reader: String, done: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(page, color = Ink, fontWeight = FontWeight.Medium)
        Text(reader, color = Ink)
        Text(if (done) "مكتملة ✓" else "لم تُنجز", color = if (done) Petrol else Ink.copy(alpha = 0.55f), fontSize = 11.sp)
    }
}

@Composable
private fun ReaderSelector(label: String, readers: List<ReaderRow>, selectedId: Long, onSelected: (Long) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = readers.firstOrNull { it.id == selectedId }?.name ?: "اختر القارئ"
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(label + ": " + selectedName, color = Petrol)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            readers.forEach { reader ->
                DropdownMenuItem(text = { Text(reader.name) }, onClick = { onSelected(reader.id); expanded = false })
            }
        }
    }
}

@Composable
private fun AddAssignmentDialog(
    db: AppDb,
    readers: List<ReaderRow>,
    initial: AssignmentRow? = null,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    var date by remember { mutableStateOf(initial?.date ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    var pageOne by remember { mutableStateOf(initial?.pageOne?.toString() ?: "") }
    var pageTwo by remember { mutableStateOf(initial?.pageTwo?.toString() ?: "") }
    var firstId by remember { mutableStateOf(initial?.readerOneId ?: readers.firstOrNull()?.id ?: 0L) }
    var secondId by remember { mutableStateOf(initial?.readerTwoId ?: readers.getOrNull(1)?.id ?: 0L) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إنشاء تكليف يومي" else "تعديل التكليف") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("التاريخ YYYY-MM-DD") }, singleLine = true)
                OutlinedTextField(value = pageOne, onValueChange = { pageOne = it.filter(Char::isDigit).take(3) }, label = { Text("رقم الصفحة الأولى") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                ReaderSelector("القارئ الأول", readers, firstId) { firstId = it }
                OutlinedTextField(value = pageTwo, onValueChange = { pageTwo = it.filter(Char::isDigit).take(3) }, label = { Text("رقم الصفحة الثانية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                ReaderSelector("القارئ الثاني", readers, secondId) { secondId = it }
                if (error.isNotBlank()) Text(error, color = Color.Red, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                try {
                    if (initial == null) {
                        db.addAssignment(date, pageOne.toInt(), firstId, pageTwo.toInt(), secondId)
                    } else {
                        db.updateAssignment(initial.id, date, pageOne.toInt(), firstId, pageTwo.toInt(), secondId)
                    }
                    onSaved()
                } catch (e: Exception) { error = e.message ?: "تحقق من البيانات" }
            }) { Text(if (initial == null) "اعتماد التكليف" else "حفظ التعديل") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun ReportsScreen(stats: AppStats) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        PageTitle("التقارير والإحصائيات", "ملخص الأداء المسجل على هذا الجهاز")
        StatCard("القراء النشطون", stats.activeReaders.toString(), Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        StatCard("أيام التوزيع", stats.assignments.toString(), Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        StatCard("الصفحات المكلفة", stats.totalPages.toString(), Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        StatCard("الصفحات المكتملة", stats.completedPages.toString(), Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))
        Text("تصدير PDF وExcel والنسخ الاحتياطي المجدول ضمن مراحل الاستكمال التالية.", color = Ink.copy(alpha = 0.75f))
    }
}

@Composable
private fun SettingsScreen() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        PageTitle("الإعدادات", "إعدادات المعهد والحماية")
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("معهد القرآن الكريم في الكميت", color = Petrol, fontWeight = FontWeight.Bold)
                Text("وحدة التلاوة – برنامج لكي لا يُهجر", color = Ink)
                Spacer(Modifier.height(12.dp))
                Text("حالة البيانات: محلية وتعمل دون إنترنت", color = Petrol)
                Text("المزامنة السحابية: غير مفعّلة بعد", color = Color(0xFF8B5A12))
                Text("لتفعيل دخول القارئ من هاتف مستقل ومزامنة البيانات، يلزم ربط مشروع Firebase الرسمي للمعهد.", color = Ink.copy(alpha = 0.75f), fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("الإصدار 0.1.0 – نسخة تأسيسية", color = Ink.copy(alpha = 0.65f), fontSize = 12.sp)
    }
}

@Composable
private fun ReaderHome(db: AppDb, readerId: Long, readerName: String, onLogout: () -> Unit) {
    var refresh by remember { mutableIntStateOf(0) }
    val assignments = remember(refresh) { db.getAssignments(readerId) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(Petrol).padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("تكليفاتي", color = Gold, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                Text(readerName, color = Color.White)
            }
            TextButton(onClick = onLogout) { Text("خروج", color = Color.White) }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            PageTitle("القراءات المخصصة لك", "افتح التكليف ثم أكد إتمام القراءة بعد الانتهاء")
            val mine = assignments.flatMap { a ->
                buildList {
                    if (a.readerOneId == readerId) add(Triple(a, 1, a.doneOne))
                    if (a.readerTwoId == readerId) add(Triple(a, 2, a.doneTwo))
                }
            }
            if (mine.isEmpty()) Text("لا توجد تكليفات مسجلة لك حالياً.", color = Ink)
            mine.forEach { (a, slot, done) ->
                val page = if (slot == 1) a.pageOne else a.pageTwo
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(a.date, color = Petrol, fontWeight = FontWeight.Bold)
                        Text("الصفحة المخصصة: " + page, color = Ink, fontSize = 20.sp)
                        Spacer(Modifier.height(8.dp))
                        if (done) {
                            Text("تم تأكيد إتمام القراءة ✓", color = Petrol, fontWeight = FontWeight.Bold)
                        } else {
                            Button(onClick = { db.markDone(a.id, slot); refresh++ }, modifier = Modifier.fillMaxWidth()) {
                                Text("تأكيد إتمام القراءة")
                            }
                        }
                    }
                }
            }
        }
        Text("لا تَهجُر – معهد القرآن الكريم في الكميت", modifier = Modifier.fillMaxWidth().background(Petrol).padding(12.dp), color = Color.White, fontSize = 11.sp)
    }
}
