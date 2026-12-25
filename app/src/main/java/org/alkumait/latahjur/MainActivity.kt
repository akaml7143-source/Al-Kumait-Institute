package org.alkumait.latahjur

import android.os.Bundle
import kotlin.math.hypot
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.activity.compose.BackHandler
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.text.TextPaint
import android.text.TextDirectionHeuristics
import android.text.StaticLayout
import android.text.Layout
import android.graphics.pdf.PdfDocument
import android.graphics.Typeface
import android.graphics.Paint as PdfPaint
import android.graphics.Canvas as PdfCanvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import java.util.Locale

private val Petrol = Color(0xFF287565)
private val Gold = Color(0xFFD6B25E)
private val Cream = Color(0xFF07110F)
private val Ink = Color(0xFFF1EEE4)
private val CardDark = Color(0xFF111F1B)
private val MutedText = Color(0xFFB8C0B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AppDb(applicationContext)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Petrol, onPrimary = Color.White, secondary = Gold,
                background = Cream, surface = CardDark, onSurface = Ink,
                onBackground = Ink, surfaceVariant = Color(0xFF1A2B26),
                onSurfaceVariant = MutedText
            )) { LaTahjurApp(database) }
        }
    }
}

@Composable
private fun LaTahjurApp(db: AppDb) {
    var role by remember { mutableStateOf("none") }
    var readerId by remember { mutableStateOf(0L) }
    var readerName by remember { mutableStateOf("") }
    var showWelcome by remember { mutableStateOf(true) }

    val logout: () -> Unit = {
        role = "none"
        readerId = 0L
        readerName = ""
        showWelcome = true
    }
    val openAdmin: () -> Unit = { role = "admin"; showWelcome = false }
    val openReader: (Long, String) -> Unit = { id, name ->
        readerId = id
        readerName = name
        role = "reader"
        showWelcome = false
    }

    BackHandler(enabled = role != "none" || !showWelcome) {
        role = "none"
        readerId = 0L
        readerName = ""
        showWelcome = true
    }

    Surface(Modifier.fillMaxSize(), color = Cream) {
        val isWelcome = role == "none" && showWelcome
        Box(Modifier.fillMaxSize()) {
            if (!isWelcome) {
                Image(
                    painter = painterResource(id = R.drawable.ka2),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(Color(0xB806100E), Color(0xD906100E)))
                    )
                )
            }
            when (role) {
                "admin" -> AdminHome(db, onLogout = logout)
                "reader" -> GuestHome(db, readerIdFilter = readerId, onAdmin = openAdmin, onReader = openReader, onLogout = logout)
                else -> if (showWelcome) WelcomeScreen(onEnter = { showWelcome = false })
                else GuestHome(db, onAdmin = openAdmin, onReader = openReader, onLogout = logout)
            }
        }
    }
}

@Composable
private fun InstituteBottomNavigation(selectedTab: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 9.dp)
            .clip(RoundedCornerShape(22.dp)).background(Color(0xED132D27))
            .border(1.dp, Gold.copy(alpha = 0.58f), RoundedCornerShape(22.dp)).padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        listOf("الجدول", "ختمة رمضان", "الإعدادات").forEach { item ->
            val selected = selectedTab == item
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(17.dp))
                    .background(if (selected) Gold else Color.Transparent)
                    .clickable { onSelect(item) }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(when (item) { "الجدول" -> "▦"; "ختمة رمضان" -> "☾"; else -> "⚙" },
                    color = if (selected) Petrol else Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(7.dp))
                Text(item, color = if (selected) Petrol else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GuestHome(
    db: AppDb,
    readerIdFilter: Long? = null,
    onAdmin: () -> Unit,
    onReader: (Long, String) -> Unit,
    onLogout: (() -> Unit)? = null
) {
    var tab by remember { mutableStateOf("الجدول") }
    var refresh by remember { mutableIntStateOf(0) }
    val readers = remember(refresh) { db.getReaders() }
    val assignments = remember(refresh, readerIdFilter) { db.getAssignments(readerIdFilter) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                "الجدول" -> ScheduleScreen(
                    db = db, readers = readers, assignments = assignments,
                    onChanged = { refresh++ }, canManage = false
                )
                "ختمة رمضان" -> RamadanKhatmaScreen(db = db, canManage = false)
                else -> SettingsScreen(
                    db = db, isAdmin = false,
                    onAdminLogin = onAdmin, onReaderLogin = onReader, onLogout = onLogout
                )
            }
        }
        InstituteBottomNavigation(tab) { tab = it }
    }
}

@Composable
private fun WelcomeScreen(onEnter: () -> Unit) {
    var trackWidthPx by remember { mutableIntStateOf(0) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    val thumbWidthPx = with(LocalDensity.current) { 36.dp.toPx() }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.ma),
            contentDescription = "الصفحة الرئيسية لمعهد القرآن الكريم في الكميت",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.08f), Color(0xFF062C28).copy(alpha = 0.38f), Color(0xFF062C28).copy(alpha = 0.94f))
                )
            )
        )
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(horizontal = 22.dp).padding(bottom = 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier.fillMaxWidth(0.78f).height(42.dp)
                        .clip(RoundedCornerShape(40.dp))
                        .background(Color.White.copy(alpha = 0.17f))
                        .border(1.dp, Gold.copy(alpha = 0.9f), RoundedCornerShape(40.dp))
                        .onSizeChanged { trackWidthPx = it.width },
                    contentAlignment = Alignment.Center
                ) {
                    Text("اسحب للدخول", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier.align(Alignment.CenterStart)
                            .offset {
                                val maxOffset = (trackWidthPx - thumbWidthPx).coerceAtLeast(0f)
                                IntOffset(x = (dragProgress * maxOffset).roundToInt(), y = 0)
                            }
                            .size(36.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Gold)
                            .pointerInput(trackWidthPx) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        val range = (trackWidthPx - thumbWidthPx).coerceAtLeast(1f)
                                        dragProgress = (dragProgress + dragAmount / range).coerceIn(0f, 1f)
                                    },
                                    onDragEnd = {
                                        if (dragProgress >= 0.62f) onEnter() else dragProgress = 0f
                                    },
                                    onDragCancel = { dragProgress = 0f }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("➜", color = Petrol, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginScreen(
    db: AppDb,
    onAdmin: () -> Unit,
    onReader: (Long, String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    var mode by remember { mutableStateOf("admin") }
    var readerAction by remember { mutableStateOf("login") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var adminCreated by remember { mutableStateOf(db.hasAdminPin()) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (onBack != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                TextButton(onClick = onBack) { Text("العودة إلى الإعدادات", color = Gold) }
            }
        }
        Box(
            modifier = Modifier.fillMaxWidth().background(Petrol, RoundedCornerShape(24.dp)).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("معهد القرآن الكريم في الكميت", color = Gold, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("تسجيل الدخول", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text("تسجيل الدخول وإدارة الختمة القرآنية", color = Color.White, fontSize = 15.sp)
                Spacer(Modifier.height(6.dp))
                Text("وحدة التلاوة", color = Color.White, fontSize = 12.sp)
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { readerAction = "login"; message = "" }) { Text("دخول") }
                OutlinedButton(onClick = { readerAction = "register"; message = "" }) { Text("تسجيل حساب جديد") }
            }
            Spacer(Modifier.height(12.dp))
            if (readerAction == "register") {
                Text("إنشاء حساب قارئ", color = Ink, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.filter { ch ->
                            ch.isWhitespace() || ch in '\u0621'..'\u064A' || ch in '\u064B'..'\u065F' || ch == '\u0670' || ch == '\u0640'
                        }.take(100)
                        message = ""
                    },
                    label = { Text("الاسم الثلاثي بالعربية فقط") },
                    placeholder = { Text("محمد حسين علي") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
            } else {
                Text("دخول حساب القارئ", color = Ink, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
            }
            OutlinedTextField(
                value = email,
                onValueChange = { email = it.trimStart(); message = "" },
                label = { Text("البريد الإلكتروني") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.filter(Char::isDigit).take(8); message = "" },
                label = { Text("رمز الدخول (4–8 أرقام)") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = {
                try {
                    if (readerAction == "register") {
                        db.registerReader(email, name, pin)
                    }
                    val reader = db.authenticateReader(email, pin)
                    if (reader == null) {
                        message = "البريد أو الرمز غير صحيح، أو أن الحساب موقوف"
                    } else {
                        onReader(reader.id, reader.name)
                    }
                } catch (e: Exception) {
                    message = e.message ?: "تعذر إكمال العملية"
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text(if (readerAction == "register") "إنشاء الحساب والدخول" else "دخول القارئ")
            }
            if (readerAction == "register") {
                Spacer(Modifier.height(6.dp))
                Text("يُحفظ الحساب على هذا الجهاز، ويُستخدم البريد لتسجيل الدخول.", color = Ink.copy(alpha = 0.65f), fontSize = 11.sp)
            }
        }
        if (message.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(message, color = Petrol)
        }
        Spacer(Modifier.height(22.dp))
        Text("البيانات محلية على الجهاز وتعمل دون إنترنت", color = Ink.copy(alpha = 0.7f), fontSize = 12.sp)
    }
}

@Composable
private fun AdminHome(db: AppDb, onLogout: () -> Unit) {
    var tab by remember { mutableStateOf("الجدول") }
    var refresh by remember { mutableIntStateOf(0) }
    val readers = remember(refresh) { db.getReaders() }
    val assignments = remember(refresh) { db.getAssignments() }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(Petrol).padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("معهد القرآن الكريم في الكميت", color = Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("وحدة التلاوة", color = Color.White, fontSize = 12.sp)
            }
            TextButton(onClick = onLogout) { Text("تسجيل الخروج", color = Color.White) }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                "الجدول" -> ScheduleScreen(
                    db = db, readers = readers, assignments = assignments,
                    onChanged = { refresh++ }, canManage = true
                )
                "ختمة رمضان" -> RamadanKhatmaScreen(db = db, canManage = true)
                else -> SettingsScreen(
                    db = db, isAdmin = true,
                    onAdminLogin = {}, onReaderLogin = { _, _ -> }, onLogout = onLogout
                )
            }
        }
        InstituteBottomNavigation(tab) { tab = it }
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
private fun ReadersScreen(
    db: AppDb,
    readers: List<ReaderRow>,
    onChanged: () -> Unit,
    onClose: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("إدارة القراء", color = Gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onClose) { Text("إغلاق", color = Color.White) }
                Button(onClick = { showAdd = true }) { Text("إضافة قارئ") }
            }
        }
        OutlinedTextField(
            value = filter,
            onValueChange = { filter = it },
            label = { Text("البحث باسم القارئ") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        val visible = readers.filter { it.name.contains(filter, ignoreCase = true) }
        if (visible.isEmpty()) Text("لا يوجد قراء مسجلون. أضف أول قارئ للبدء.", color = Ink)
        visible.forEach { reader ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(reader.name, color = Ink, fontWeight = FontWeight.Bold)
                        Text(
                            if (reader.active) "حساب نشط" else "حساب موقوف",
                            color = if (reader.active) Gold else Color.Red,
                            fontSize = 12.sp
                        )
                        if (reader.email.isNotBlank()) Text(reader.email, color = Ink.copy(alpha = 0.6f), fontSize = 11.sp)
                        if (reader.phone.isNotBlank()) Text(reader.phone, color = Ink.copy(alpha = 0.6f), fontSize = 11.sp)
                    }
                    TextButton(onClick = { db.setReaderActive(reader.id, !reader.active); onChanged() }) {
                        Text(if (reader.active) "إيقاف" else "تفعيل", color = Gold)
                    }
                }
            }
        }
    }
    if (showAdd) {
        AddReaderDialog(db, onDismiss = { showAdd = false }, onSaved = { showAdd = false; onChanged() })
    }
}

@Composable
private fun AddReaderDialog(db: AppDb, onDismiss: () -> Unit, onSaved: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة قارئ") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it.filter { ch -> ch.isWhitespace() || ch in '\u0621'..'\u064A' || ch in '\u064B'..'\u065F' || ch == '\u0670' || ch == '\u0640' } }, label = { Text("الاسم الثلاثي بالعربية فقط") }, placeholder = { Text("محمد حسين علي") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it.trimStart() }, label = { Text("البريد الإلكتروني") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف (اختياري)") }, singleLine = true)
                OutlinedTextField(value = pin, onValueChange = { pin = it.filter(Char::isDigit).take(8) }, label = { Text("رمز دخول القارئ") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), singleLine = true)
                if (error.isNotBlank()) Text(error, color = Color.Red, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                try {
                    db.addReader(email, name, phone, pin)
                    onSaved()
                } catch (e: Exception) { error = e.message ?: "تعذر حفظ القارئ" }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}


private fun toArabicNumerals(value: String): String {
    return buildString(value.length) {
        value.forEach { ch ->
            append(
                when (ch) {
                    in '0'..'9' -> ('٠'.code + (ch.code - '0'.code)).toChar()
                    in '۰'..'۹' -> ('٠'.code + (ch.code - '۰'.code)).toChar()
                    else -> ch
                }
            )
        }
    }
}

private fun toWesternNumerals(value: String): String {
    return buildString(value.length) {
        value.forEach { ch ->
            append(
                when (ch) {
                    in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                    in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                    else -> ch
                }
            )
        }
    }
}

@Composable
private fun RamadanTableHeaderCell(title: String, width: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.width(width).height(34.dp)
            .background(Color(0xFFE9E7DF))
            .border(0.7.dp, Color(0xFF77766F))
            .padding(horizontal = 1.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            title,
            color = Color(0xFF252720),
            fontSize = 7.5.sp,
            lineHeight = 8.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun RamadanFixedCell(
    value: String,
    width: androidx.compose.ui.unit.Dp,
    green: Boolean = false
) {
    Box(
        Modifier.width(width).height(70.dp)
            .background(if (green) Color(0xFFB8D99A) else Color(0xFFFAF9F5))
            .border(0.7.dp, Color(0xFF77766F))
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            value,
            color = Color(0xFF252720),
            fontSize = 9.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun RamadanEntryField(
    value: String,
    hint: String,
    enabled: Boolean,
    numbers: Boolean,
    onValueChange: (String) -> Unit
) {
    var text by remember(value) { mutableStateOf(value) }
    Box(
        Modifier.fillMaxWidth().height(30.dp)
            .background(Color.White, RoundedCornerShape(3.dp))
            .border(0.6.dp, Color(0xFF88877F), RoundedCornerShape(3.dp))
            .padding(horizontal = 2.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        if (enabled) {
            BasicTextField(
                value = text,
                onValueChange = { raw ->
                    val normalized = if (numbers) {
                        toArabicNumerals(raw.filter {
                            it.isDigit() || it == '،' || it == ',' || it == ' ' || it == '-'
                        })
                    } else toArabicNumerals(raw)
                    text = normalized
                    onValueChange(normalized)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = true,
                singleLine = numbers,
                maxLines = if (numbers) 1 else 2,
                textStyle = TextStyle(
                    color = Color(0xFF242521),
                    fontSize = if (numbers) 8.sp else 7.5.sp,
                    lineHeight = 8.5.sp,
                    textAlign = TextAlign.Center
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (numbers) KeyboardType.Number else KeyboardType.Text
                ),
                decorationBox = { innerTextField ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (text.isBlank()) {
                            Text(
                                hint,
                                color = Color(0xFF96958D),
                                fontSize = 7.sp,
                                lineHeight = 8.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                        innerTextField()
                    }
                }
            )
        } else {
            Text(
                text = text.ifBlank { hint },
                color = if (text.isBlank()) Color(0xFF96958D) else Color(0xFF242521),
                fontSize = 7.5.sp,
                lineHeight = 8.5.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RamadanKhatmaScreen(db: AppDb, canManage: Boolean) {
    val rows = remember { db.getRamadanDays() }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CardDark),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("الختمة القرآنية المركزية", color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text("التابعة لمعهد القرآن الكريم في الكميت،", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text("ختمة شهر رمضان المبارك", color = Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
        if (canManage) {
            Text(
                "تُحفظ الأسماء وأرقام الصفحات تلقائياً.",
                color = Ink,
                fontSize = 9.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val tableWidth = maxWidth
            val serialWidth = tableWidth * 0.075f
            val weekdayWidth = tableWidth * 0.12f
            val dateWidth = tableWidth * 0.13f
            val readerWidth = tableWidth * 0.16875f

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    Modifier.fillMaxWidth()
                        .background(Color(0xFFF7F6F0))
                        .border(1.dp, Color(0xFF55564F))
                ) {
                    Row(Modifier.fillMaxWidth()) {
                        RamadanTableHeaderCell("م", serialWidth)
                        RamadanTableHeaderCell("اليوم", weekdayWidth)
                        RamadanTableHeaderCell("رمضان", dateWidth)
                        RamadanTableHeaderCell("القارئ\nالأول", readerWidth)
                        RamadanTableHeaderCell("القارئ\nالثاني", readerWidth)
                        RamadanTableHeaderCell("القارئ\nالثالث", readerWidth)
                        RamadanTableHeaderCell("القارئ\nالرابع", readerWidth)
                    }
                    rows.forEach { row ->
                        Row(Modifier.fillMaxWidth()) {
                            RamadanFixedCell(toArabicNumerals(row.dayNumber.toString()), serialWidth, green = true)
                            Box(
                                Modifier.width(weekdayWidth).height(70.dp)
                                    .background(Color(0xFFFAF9F5))
                                    .border(0.7.dp, Color(0xFF77766F))
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                RamadanEntryField(
                                    value = row.weekday,
                                    hint = "اليوم",
                                    enabled = canManage,
                                    numbers = false
                                ) { db.updateRamadanField(row.dayNumber, "weekday", it) }
                            }
                            RamadanFixedCell(toArabicNumerals(row.dayNumber.toString()), dateWidth)
                            Column(
                                Modifier.width(readerWidth).height(70.dp)
                                    .border(0.7.dp, Color(0xFF77766F))
                                    .padding(2.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                RamadanEntryField(row.reader1Name, "الاسم", canManage, false) {
                                    db.updateRamadanField(row.dayNumber, "reader1_name", it)
                                }
                                RamadanEntryField(row.reader1Pages, "الصفحات", canManage, true) {
                                    db.updateRamadanField(row.dayNumber, "reader1_pages", it)
                                }
                            }
                            Column(
                                Modifier.width(readerWidth).height(70.dp)
                                    .border(0.7.dp, Color(0xFF77766F))
                                    .padding(2.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                RamadanEntryField(row.reader2Name, "الاسم", canManage, false) {
                                    db.updateRamadanField(row.dayNumber, "reader2_name", it)
                                }
                                RamadanEntryField(row.reader2Pages, "الصفحات", canManage, true) {
                                    db.updateRamadanField(row.dayNumber, "reader2_pages", it)
                                }
                            }
                            Column(
                                Modifier.width(readerWidth).height(70.dp)
                                    .border(0.7.dp, Color(0xFF77766F))
                                    .padding(2.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                RamadanEntryField(row.reader3Name, "الاسم", canManage, false) {
                                    db.updateRamadanField(row.dayNumber, "reader3_name", it)
                                }
                                RamadanEntryField(row.reader3Pages, "الصفحات", canManage, true) {
                                    db.updateRamadanField(row.dayNumber, "reader3_pages", it)
                                }
                            }
                            Column(
                                Modifier.width(readerWidth).height(70.dp)
                                    .border(0.7.dp, Color(0xFF77766F))
                                    .padding(2.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                RamadanEntryField(row.reader4Name, "الاسم", canManage, false) {
                                    db.updateRamadanField(row.dayNumber, "reader4_name", it)
                                }
                                RamadanEntryField(row.reader4Pages, "الصفحات", canManage, true) {
                                    db.updateRamadanField(row.dayNumber, "reader4_pages", it)
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(
            "الساعة...... حضوركم يشرفنا 🤍",
            color = Gold,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            textAlign = TextAlign.Center
        )
    }
}

private fun formattedScheduleDate(value: String): String {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(value)
        if (parsed == null) value else SimpleDateFormat("yyyy/MM/dd", Locale("ar")).format(parsed)
    } catch (_: Exception) { value }
}

private fun arabicWeekday(value: String): String {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(value)
        if (parsed == null) "" else SimpleDateFormat("EEEE", Locale("ar")).format(parsed)
    } catch (_: Exception) { "" }
}

@Composable
private fun ScheduleTableCell(
    value: String,
    width: androidx.compose.ui.unit.Dp,
    header: Boolean = false,
    highlighted: Boolean = false,
    compact: Boolean = false,
    sizeScale: Float = 1f
) {
    val paper = Color(0xFFFAF9F5)
    val paperHeader = Color(0xFFE9E7DF)
    val paperDone = Color(0xFFEAF0E9)
    Box(
        modifier = Modifier.width(width).height((if (header) 29.dp else 25.dp) * sizeScale)
            .background(if (header) paperHeader else if (highlighted) paperDone else paper)
            .border(0.7.dp, Color(0xFF77766F))
            .padding(horizontal = 1.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = toArabicNumerals(value),
            color = Color(0xFF242521),
            fontSize = (when {
                header && compact -> 7.sp
                header -> 9.sp
                compact -> 7.5.sp
                else -> 9.sp
            }) * sizeScale,
            fontWeight = if (header || highlighted) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            lineHeight = (if (compact) 8.sp else 10.sp) * sizeScale,
            maxLines = if (header) 2 else 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class MonthScheduleRow(
    val date: String,
    val assignment: AssignmentRow?
)

private fun drawPdfText(
    canvas: PdfCanvas,
    text: String,
    left: Int,
    top: Int,
    width: Int,
    height: Int,
    textSize: Float,
    color: Int = android.graphics.Color.BLACK,
    alignment: Layout.Alignment = Layout.Alignment.ALIGN_CENTER,
    bold: Boolean = false
) {
    if (text.isBlank()) return
    val paint = TextPaint(PdfPaint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = textSize
        typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, (width - 6).coerceAtLeast(1))
        .setAlignment(alignment)
        .setTextDirection(TextDirectionHeuristics.RTL)
        .setIncludePad(false)
        .setMaxLines(2)
        .build()
    canvas.save()
    canvas.translate(left + 3f, top + ((height - layout.height).coerceAtLeast(0) / 2f))
    layout.draw(canvas)
    canvas.restore()
}

private fun createMonthlySchedulePdf(
    monthTitle: String,
    rows: List<MonthScheduleRow>
): PdfDocument {
    val document = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val margin = 20
    val columnWidths = intArrayOf(78, 65, 48, 135, 48, 181)
    val headers = listOf("التاريخ", "اليوم", "الصفحة", "القارئ الأول", "الصفحة", "القارئ الثاني")
    val pages = rows.chunked(20).ifEmpty { listOf(emptyList()) }

    pages.forEachIndexed { pageIndex, pageRows ->
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(android.graphics.Color.WHITE)

        drawPdfText(canvas, "الختمة القرآنية اليومية", margin, 22, pageWidth - margin * 2, 34, 19f, bold = true)
        drawPdfText(canvas, "معهد القرآن الكريم في الكميت - وحدة التلاوة", margin, 57, pageWidth - margin * 2, 26, 13f, bold = true)
        drawPdfText(canvas, monthTitle, margin, 83, pageWidth - margin * 2, 22, 12f, bold = true)
        drawPdfText(
            canvas,
            "صفحة ${pageIndex + 1} من ${pages.size}",
            margin,
            812,
            pageWidth - margin * 2,
            18,
            9f,
            color = android.graphics.Color.DKGRAY
        )

        var y = 112
        var right = pageWidth - margin
        headers.forEachIndexed { index, header ->
            val width = columnWidths[index]
            val left = right - width
            val fill = PdfPaint(PdfPaint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(232, 230, 222)
                style = PdfPaint.Style.FILL
            }
            val border = PdfPaint(PdfPaint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(105, 105, 98)
                style = PdfPaint.Style.STROKE
                strokeWidth = 0.8f
            }
            canvas.drawRect(left.toFloat(), y.toFloat(), right.toFloat(), (y + 28).toFloat(), fill)
            canvas.drawRect(left.toFloat(), y.toFloat(), right.toFloat(), (y + 28).toFloat(), border)
            drawPdfText(canvas, header, left, y, width, 28, 9f, bold = true)
            right = left
        }
        y += 28

        pageRows.forEachIndexed { rowIndex, row ->
            val a = row.assignment
            val values = listOf(
                formattedScheduleDate(row.date),
                arabicWeekday(row.date),
                a?.pageOne?.toString() ?: "",
                a?.readerOneName ?: "",
                a?.pageTwo?.toString() ?: "",
                a?.readerTwoName ?: ""
            )
            val fill = PdfPaint(PdfPaint.ANTI_ALIAS_FLAG).apply {
                color = if (rowIndex % 2 == 0) android.graphics.Color.rgb(250, 249, 245)
                    else android.graphics.Color.rgb(242, 241, 235)
                style = PdfPaint.Style.FILL
            }
            val border = PdfPaint(PdfPaint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(125, 124, 116)
                style = PdfPaint.Style.STROKE
                strokeWidth = 0.6f
            }
            right = pageWidth - margin
            values.forEachIndexed { index, value ->
                val width = columnWidths[index]
                val left = right - width
                canvas.drawRect(left.toFloat(), y.toFloat(), right.toFloat(), (y + 31).toFloat(), fill)
                canvas.drawRect(left.toFloat(), y.toFloat(), right.toFloat(), (y + 31).toFloat(), border)
                drawPdfText(canvas, value, left, y, width, 31, if (index == 3 || index == 5) 8.5f else 9f)
                right = left
            }
            y += 31
        }
        document.finishPage(page)
    }
    return document
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScheduleScreen(
    db: AppDb,
    readers: List<ReaderRow>,
    assignments: List<AssignmentRow>,
    onChanged: () -> Unit,
    canManage: Boolean = true
) {
    var showAdd by remember { mutableStateOf(false) }
    var showAuto by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<AssignmentRow?>(null) }
    var addingDate by remember { mutableStateOf<String?>(null) }
    var tableZoom by remember { mutableFloatStateOf(1f) }
    var reportMessage by remember { mutableStateOf("") }
    val context = LocalContext.current
    val activeReaders = readers.filter { it.active }

    // The displayed month starts from the device's current local calendar.
    val deviceCalendar = remember { Calendar.getInstance() }
    var selectedYear by remember { mutableIntStateOf(deviceCalendar.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(deviceCalendar.get(Calendar.MONTH)) }

    val monthDates = remember(selectedYear, selectedMonth) {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.YEAR, selectedYear)
        calendar.set(Calendar.MONTH, selectedMonth)
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        val lastDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        (1..lastDay).map { day ->
            calendar.set(Calendar.DAY_OF_MONTH, day)
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
        }
    }
    val monthTitle = remember(selectedYear, selectedMonth) {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.YEAR, selectedYear)
        calendar.set(Calendar.MONTH, selectedMonth)
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        SimpleDateFormat("MMMM yyyy", Locale("ar")).format(calendar.time)
    }
    val assignmentsByDate = remember(assignments, monthDates) {
        assignments.filter { it.date in monthDates }.groupBy { it.date }
    }
    val monthRows = remember(monthDates, assignmentsByDate) {
        monthDates.flatMap { date ->
            val dayAssignments = assignmentsByDate[date]
            if (dayAssignments.isNullOrEmpty()) {
                listOf(MonthScheduleRow(date, null))
            } else {
                dayAssignments.map { MonthScheduleRow(date, it) }
            }
        }
    }
    val visible = monthRows

    fun changeMonth(delta: Int) {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.YEAR, selectedYear)
        calendar.set(Calendar.MONTH, selectedMonth)
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.add(Calendar.MONTH, delta)
        selectedYear = calendar.get(Calendar.YEAR)
        selectedMonth = calendar.get(Calendar.MONTH)
    }

    val reportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val pdf = createMonthlySchedulePdf(monthTitle, monthRows)
            try {
                val stream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("تعذر فتح مكان حفظ التقرير")
                stream.use { pdf.writeTo(it) }
                reportMessage = "تم حفظ تقرير $monthTitle بصيغة PDF"
            } catch (e: Exception) {
                reportMessage = e.message ?: "تعذر إنشاء التقرير"
            } finally {
                pdf.close()
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = {
                val fileName = "Schedule_${selectedYear}_${(selectedMonth + 1).toString().padStart(2, '0')}.pdf"
                reportLauncher.launch(fileName)
            }) {
                Text("تصدير PDF", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (reportMessage.isNotBlank()) {
            Text(reportMessage, color = Gold, fontSize = 10.sp)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent()
                            val pointers = event.changes.filter { it.pressed }
                            if (pointers.size >= 2) {
                                val first = pointers[0]
                                val second = pointers[1]
                                val prevX = first.previousPosition.x - second.previousPosition.x
                                val prevY = first.previousPosition.y - second.previousPosition.y
                                val nowX = first.position.x - second.position.x
                                val nowY = first.position.y - second.position.y
                                val prevDistance = hypot(prevX.toDouble(), prevY.toDouble()).toFloat()
                                val nowDistance = hypot(nowX.toDouble(), nowY.toDouble()).toFloat()
                                if (prevDistance > 1f && nowDistance > 1f) {
                                    val factor = nowDistance / prevDistance
                                    if (factor.isFinite()) tableZoom = (tableZoom * factor).coerceIn(0.65f, 2.0f)
                                }
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
            ) {
                val availableWidth = maxWidth
                val tableWidth = availableWidth * tableZoom
                val compact = availableWidth < 420.dp

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Column(
                        modifier = Modifier.width(tableWidth)
                            .background(Color(0xFFF7F6F0))
                            .border(1.2.dp, Color(0xFF55564F))
                            .padding(5.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .background(Color(0xFFF1F0EA))
                                .border(1.dp, Color(0xFF666760))
                                .padding(6.dp)
                                .border(0.7.dp, Color(0xFF8A8981))
                                .padding(horizontal = 5.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "الختمة القرآنية اليومية (برنامج لكي لا تهجر)",
                                color = Color(0xFF282923),
                                fontSize = if (compact) 13.sp * tableZoom else 16.sp * tableZoom,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp * tableZoom
                            )
                            Text(
                                "معهد القرآن الكريم في الكميت - وحدة التلاوة",
                                color = Color(0xFF282923),
                                fontSize = if (compact) 11.sp * tableZoom else 14.sp * tableZoom,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().height(28.dp * tableZoom),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { changeMonth(-1) }, modifier = Modifier.weight(1f)) {
                                Text("السابق", color = Color(0xFF35362F), fontSize = 9.sp * tableZoom, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                monthTitle,
                                modifier = Modifier.weight(1.6f),
                                color = Color(0xFF282923),
                                fontSize = 9.sp * tableZoom,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                            TextButton(onClick = { changeMonth(1) }, modifier = Modifier.weight(1f)) {
                                Text("التالي", color = Color(0xFF35362F), fontSize = 9.sp * tableZoom, fontWeight = FontWeight.Bold)
                            }
                        }

                        val dateWidth = tableWidth * 0.17f
                        val weekdayWidth = tableWidth * 0.12f
                        val pageWidth = tableWidth * 0.09f
                        val readerWidth = tableWidth * 0.265f
                        Row(Modifier.fillMaxWidth()) {
                            ScheduleTableCell("التاريخ", dateWidth, header = true, compact = compact, sizeScale = tableZoom)
                            ScheduleTableCell("اليوم", weekdayWidth, header = true, compact = compact, sizeScale = tableZoom)
                            ScheduleTableCell("الصفحة", pageWidth, header = true, compact = compact, sizeScale = tableZoom)
                            ScheduleTableCell("القارئ الأول", readerWidth, header = true, compact = compact, sizeScale = tableZoom)
                            ScheduleTableCell("الصفحة", pageWidth, header = true, compact = compact, sizeScale = tableZoom)
                            ScheduleTableCell("القارئ الثاني", readerWidth, header = true, compact = compact, sizeScale = tableZoom)
                        }

                        if (visible.isEmpty()) {
                            Text(
                                "لا توجد تكليفات مسجلة في هذا الشهر.",
                                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                color = Color(0xFF383932),
                                fontSize = 11.sp * tableZoom,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            visible.forEachIndexed { index, row ->
                                val a = row.assignment
                                Row(
                                    modifier = Modifier.clickable(enabled = canManage) {
                                        if (a != null) editing = a else { addingDate = row.date; showAdd = true }
                                    }
                                ) {
                                    ScheduleTableCell(
                                        formattedScheduleDate(row.date), dateWidth,
                                        highlighted = index % 2 == 0, compact = compact, sizeScale = tableZoom
                                    )
                                    ScheduleTableCell(
                                        arabicWeekday(row.date), weekdayWidth,
                                        highlighted = index % 2 == 0, compact = compact, sizeScale = tableZoom
                                    )
                                    ScheduleTableCell(
                                        a?.pageOne?.toString() ?: "", pageWidth,
                                        highlighted = a?.doneOne == true, compact = compact, sizeScale = tableZoom
                                    )
                                    ScheduleTableCell(
                                        a?.let { it.readerOneName + if (it.doneOne) " ✓" else "" } ?: "",
                                        readerWidth, highlighted = a?.doneOne == true, compact = compact, sizeScale = tableZoom
                                    )
                                    ScheduleTableCell(
                                        a?.pageTwo?.toString() ?: "", pageWidth,
                                        highlighted = a?.doneTwo == true, compact = compact, sizeScale = tableZoom
                                    )
                                    ScheduleTableCell(
                                        a?.let { it.readerTwoName + if (it.doneTwo) " ✓" else "" } ?: "",
                                        readerWidth, highlighted = a?.doneTwo == true, compact = compact, sizeScale = tableZoom
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (canManage) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showAdd = true }, enabled = activeReaders.size >= 2, modifier = Modifier.weight(1f)) {
                    Text("تكليف يدوي")
                }
                OutlinedButton(onClick = { showAuto = true }, enabled = activeReaders.size >= 2, modifier = Modifier.weight(1f)) {
                    Text("توزيع تلقائي")
                }
            }
            if (activeReaders.size < 2) {
                Text("أضف قارئين نشطين على الأقل لإنشاء جدول الختمة.", color = Ink, fontSize = 12.sp)
            }
            if (visible.any { it.assignment != null }) {
                Text("اضغط على أي صف يحتوي تكليفاً لتعديل ذلك اليوم.", color = MutedText, fontSize = 10.sp)
            }
        }
    }

    if (canManage && showAdd) {
        AddAssignmentDialog(db, activeReaders, initialDate = addingDate, onDismiss = { showAdd = false; addingDate = null }, onSaved = { showAdd = false; addingDate = null; onChanged() })
    }
    if (canManage && showAuto) {
        AutoDistributionDialog(db, activeReaders, onDismiss = { showAuto = false }, onSaved = { showAuto = false; onChanged() })
    }
    if (canManage) {
        editing?.let { assignment ->
            AddAssignmentDialog(db, activeReaders, initial = assignment, onDismiss = { editing = null }, onSaved = { editing = null; onChanged() })
        }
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
                OutlinedTextField(value = startPage, onValueChange = { startPage = toWesternNumerals(it).filter(Char::isDigit).take(3) }, label = { Text("من الصفحة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = endPage, onValueChange = { endPage = toWesternNumerals(it).filter(Char::isDigit).take(3) }, label = { Text("إلى الصفحة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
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
    initialDate: String? = null,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    var date by remember { mutableStateOf(initial?.date ?: initialDate ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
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
                OutlinedTextField(value = pageOne, onValueChange = { pageOne = toWesternNumerals(it).filter(Char::isDigit).take(3) }, label = { Text("رقم الصفحة الأولى") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                ReaderSelector("القارئ الأول", readers, firstId) { firstId = it }
                OutlinedTextField(value = pageTwo, onValueChange = { pageTwo = toWesternNumerals(it).filter(Char::isDigit).take(3) }, label = { Text("رقم الصفحة الثانية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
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
private fun SettingsScreen(
    db: AppDb,
    isAdmin: Boolean,
    onAdminLogin: () -> Unit,
    onReaderLogin: (Long, String) -> Unit,
    onLogout: (() -> Unit)? = null
) {
    var showLogin by remember { mutableStateOf(false) }
    var showReaders by remember { mutableStateOf(false) }
    var readersRefresh by remember { mutableIntStateOf(0) }
    val readers = remember(readersRefresh) { db.getReaders() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        PageTitle("الإعدادات", "إعدادات المعهد والحماية")
        Card(colors = CardDefaults.cardColors(containerColor = CardDark), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("معهد القرآن الكريم في الكميت", color = Gold, fontWeight = FontWeight.Bold)
                Text("وحدة التلاوة – متابعة الختمة القرآنية اليومية", color = Ink)
                Spacer(Modifier.height(12.dp))
                Text("حالة البيانات: محلية وتعمل دون إنترنت", color = Gold)
                Text("المزامنة السحابية: غير مفعّلة بعد", color = Color(0xFFE0B45C))
                Text(
                    "البيانات محفوظة على هذا الجهاز. لا تحذف التطبيق أو تمسح بياناته إذا أردت الاحتفاظ بالسجل.",
                    color = Ink.copy(alpha = 0.75f), fontSize = 12.sp
                )
                if (isAdmin) {
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { showReaders = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("إدارة القراء")
                    }
                } else {
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { showLogin = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("تسجيل الدخول")
                    }
                }
                if (onLogout != null) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                        Text("تسجيل الخروج")
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("الإصدار 0.1.0", color = Ink.copy(alpha = 0.65f), fontSize = 12.sp)
    }

    if (showLogin) {
        Dialog(onDismissRequest = { showLogin = false }) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).heightIn(max = 680.dp),
                shape = RoundedCornerShape(22.dp), color = CardDark
            ) {
                LoginScreen(
                    db = db, onAdmin = onAdminLogin, onReader = onReaderLogin,
                    onBack = { showLogin = false }
                )
            }
        }
    }

    if (showReaders) {
        Dialog(onDismissRequest = { showReaders = false }) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).heightIn(max = 650.dp),
                shape = RoundedCornerShape(22.dp), color = CardDark
            ) {
                ReadersScreen(
                    db = db, readers = readers,
                    onChanged = { readersRefresh++ },
                    onClose = { showReaders = false }
                )
            }
        }
    }
}
