package org.alkumait.latahjur

import android.os.Bundle
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
private val SoftGreen = Color(0xFF172B25)
private val CardDark = Color(0xFF111F1B)
private val MutedText = Color(0xFFB8C0B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AppDb(applicationContext)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Petrol,
                onPrimary = Color.White,
                secondary = Gold,
                background = Cream,
                surface = CardDark,
                onSurface = Ink,
                onBackground = Ink,
                surfaceVariant = Color(0xFF1A2B26),
                onSurfaceVariant = MutedText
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
    var showWelcome by remember { mutableStateOf(true) }

    Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
        val isWelcome = role == "none" && showWelcome
        Box(modifier = Modifier.fillMaxSize()) {
            if (!isWelcome) {
                Image(
                    painter = painterResource(id = R.drawable.ka2),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(Color(0xB806100E), Color(0xD906100E))
                        )
                    )
                )
            }
            when (role) {
                "admin" -> AdminHome(db) { role = "none" }
                "reader" -> ReaderHome(db, readerId, readerName) { role = "none" }
                else -> if (showWelcome) {
                    WelcomeScreen(onEnter = { showWelcome = false })
                } else {
                    GuestHome(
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
    }
}

@Composable
private fun GuestHome(
    db: AppDb,
    onAdmin: () -> Unit,
    onReader: (Long, String) -> Unit
) {
    var tab by remember { mutableStateOf("الجدول") }
    var showLogin by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    val readers = remember(refresh) { db.getReaders() }
    val assignments = remember(refresh) { db.getAssignments() }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (showLogin) {
                LoginScreen(
                    db = db,
                    onAdmin = onAdmin,
                    onReader = onReader,
                    onBack = { showLogin = false }
                )
            } else {
                when (tab) {
                    "الجدول" -> ScheduleScreen(
                        db = db,
                        readers = readers,
                        assignments = assignments,
                        onChanged = { refresh++ },
                        canManage = false
                    )
                    else -> SettingsScreen(onLogin = { showLogin = true })
                }
            }
        }
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            NavigationBar(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Color(0xB91A302A))
                    .border(1.dp, Gold.copy(alpha = 0.48f), RoundedCornerShape(28.dp)),
                containerColor = Color.Transparent,
                contentColor = Color.White,
                tonalElevation = 0.dp
            ) {
                listOf("الجدول", "الإعدادات").forEach { item ->
                    NavigationBarItem(
                        selected = tab == item && !showLogin,
                        onClick = { showLogin = false; tab = item },
                        icon = {
                            Text(
                                if (item == "الجدول") "▦" else "⚙",
                                color = if (tab == item && !showLogin) Gold else Color.White
                            )
                        },
                        label = { Text(item, fontSize = 10.sp, color = Color.White) },
                        colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                            selectedIconColor = Gold,
                            selectedTextColor = Gold,
                            indicatorColor = Color.White.copy(alpha = 0.12f),
                            unselectedIconColor = Color.White,
                            unselectedTextColor = Color.White
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeScreen(onEnter: () -> Unit) {
    var trackWidthPx by remember { mutableIntStateOf(0) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    val thumbWidthPx = with(LocalDensity.current) { 44.dp.toPx() }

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
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("معهد القرآن الكريم في الكميت", color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text("معهد القرآن الكريم في الكميت", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("وحدة التلاوة · برنامج الختمة القرآنية", color = Color.White.copy(alpha = 0.86f), fontSize = 12.sp)
            Spacer(Modifier.height(22.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(50.dp)
                        .clip(RoundedCornerShape(40.dp))
                        .background(Color.White.copy(alpha = 0.17f))
                        .border(1.dp, Gold.copy(alpha = 0.9f), RoundedCornerShape(40.dp))
                        .onSizeChanged { trackWidthPx = it.width },
                    contentAlignment = Alignment.Center
                ) {
                    Text("اسحب للدخول", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier.align(Alignment.CenterStart)
                            .offset {
                                val maxOffset = (trackWidthPx - thumbWidthPx).coerceAtLeast(0f)
                                IntOffset(x = (dragProgress * maxOffset).roundToInt(), y = 0)
                            }
                            .size(44.dp)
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
                        Text("➜", color = Petrol, fontSize = 23.sp, fontWeight = FontWeight.Bold)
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
                Text("معهد القرآن الكريم في الكميت", color = Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("لوحة إدارة المعهد", color = Color.White, fontSize = 12.sp)
            }
            TextButton(onClick = onLogout) { Text("خروج", color = Color.White) }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                "الرئيسية" -> DashboardScreen(stats, assignments.size, onOpenSchedule = { tab = "الجدول" }, onOpenReaders = { tab = "القراء" }, onOpenReports = { tab = "التقارير" })
                "الجدول" -> ScheduleScreen(db, readers, assignments, onChanged = { refresh++ })
                "القراء" -> ReadersScreen(db, readers) { refresh++ }
                "التقارير" -> ReportsScreen(stats)
                else -> SettingsScreen(onLogout = onLogout)
            }
        }
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            NavigationBar(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Color(0xB91A302A))
                    .border(1.dp, Gold.copy(alpha = 0.48f), RoundedCornerShape(28.dp)),
                containerColor = Color.Transparent,
                contentColor = Color.White,
                tonalElevation = 0.dp
            ) {
                val tabs = listOf("الرئيسية", "الجدول", "القراء", "التقارير", "الإعدادات")
                tabs.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Text(when (item) { "الرئيسية" -> "⌂"; "الجدول" -> "▦"; "القراء" -> "♙"; "التقارير" -> "▤"; else -> "⚙" }, color = if (tab == item) Gold else Color.White) },
                        label = { Text(item, fontSize = 10.sp, color = Color.White) },
                        colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                            selectedIconColor = Gold,
                            selectedTextColor = Gold,
                            indicatorColor = Color.White.copy(alpha = 0.12f),
                            unselectedIconColor = Color.White,
                            unselectedTextColor = Color.White
                        )
                    )
                }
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
private fun DashboardScreen(
    stats: AppStats,
    assignmentCount: Int,
    onOpenSchedule: () -> Unit,
    onOpenReaders: () -> Unit,
    onOpenReports: () -> Unit
) {
    val targetProgress = if (stats.totalPages == 0) 0f
        else (stats.completedPages.toFloat() / stats.totalPages.toFloat()).coerceIn(0f, 1f)
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "dashboard-progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("أهلاً بك في المعهد", color = Ink.copy(alpha = 0.62f), fontSize = 13.sp)
                Text("لوحة المتابعة", color = Petrol, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Petrol),
                contentAlignment = Alignment.Center
            ) {
                Text("ق", color = Gold, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
        }

        MagicHeroCard(
            progress = progress,
            completed = stats.completedPages,
            total = stats.totalPages,
            onOpenSchedule = onOpenSchedule
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ملخص الختمة", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("تحديث مباشر من الجهاز", color = Ink.copy(alpha = 0.5f), fontSize = 10.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MagicMetricCard("القراء النشطون", stats.activeReaders, "مشارك", Modifier.weight(1f), onOpenReaders)
                MagicMetricCard("أيام التوزيع", assignmentCount, "جدول يومي", Modifier.weight(1f), onOpenSchedule)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MagicMetricCard("الصفحات المكتملة", stats.completedPages, "قراءة مؤكدة", Modifier.weight(1f), onOpenReports)
                MagicMetricCard("الصفحات المكلفة", stats.totalPages, "ضمن الجدول", Modifier.weight(1f), onOpenSchedule)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("الوصول السريع", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MagicQuickAction("جدول الختمة", "توزيع ومتابعة", "▦", Modifier.weight(1f), onOpenSchedule)
                MagicQuickAction("القراء", "إدارة المشاركين", "♙", Modifier.weight(1f), onOpenReaders)
                MagicQuickAction("التقارير", "نسب الإنجاز", "▤", Modifier.weight(1f), onOpenReports)
            }
        }

        Text(
            "معهد القرآن الكريم في الكميت · وحدة التلاوة",
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            color = Ink.copy(alpha = 0.55f),
            fontSize = 11.sp
        )
    }
}

/** Magic UI-inspired native Compose hero: animated grid + travelling border beam + shimmer CTA. */
@Composable
private fun MagicHeroCard(
    progress: Float,
    completed: Int,
    total: Int,
    onOpenSchedule: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "hero-beam")
    val beamPosition by transition.animateFloat(
        initialValue = -0.25f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "beam-position"
    )
    val shimmerPosition by transition.animateFloat(
        initialValue = -0.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer-position"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF073B35), Petrol, Color(0xFF176E61))))
    ) {
        Canvas(Modifier.matchParentSize()) {
            val gap = 34.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(Gold.copy(alpha = 0.075f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                x += gap
            }
            var y = 0f
            while (y < size.height) {
                drawLine(Gold.copy(alpha = 0.055f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                y += gap
            }
        }

        Canvas(Modifier.matchParentSize().padding(1.dp)) {
            drawRoundRect(
                brush = Brush.sweepGradient(
                    colors = listOf(Color.Transparent, Gold.copy(alpha = 0.9f), Color.White.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * beamPosition.coerceIn(0f, 1f), size.height * 0.5f)
                ),
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("بَرنامجُ لِكَيْ لا يُهْجَر", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text("لوحة المعهد", color = Color.White, fontSize = 10.sp)
                }
            }

            Text(
                "كل صفحةٍ تُقرّبنا\nمن إتمام الختمة",
                color = Color.White,
                fontSize = 25.sp,
                lineHeight = 33.sp,
                fontWeight = FontWeight.Bold
            )
            Text("تابع تكليفات القرّاء وإنجاز الصفحات من مكان واحد.", color = Color.White.copy(alpha = 0.76f), fontSize = 12.sp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("الإنجاز المسجل", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                    Text("\$completed من \$total صفحة", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Text("\${(progress * 100).toInt()}%", color = Gold, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(30.dp)).background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(progress).height(9.dp).clip(RoundedCornerShape(30.dp))
                        .background(Brush.horizontalGradient(listOf(Gold, Color(0xFFF4DFA4))))
                )
            }

            Button(
                onClick = onOpenSchedule,
                modifier = Modifier.fillMaxWidth().border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(Gold.copy(alpha = 0.25f), Color.White.copy(alpha = 0.35f + 0.65f * ((shimmerPosition + 0.8f) / 2.6f).coerceIn(0f, 1f)), Gold.copy(alpha = 0.35f))
                    ),
                    RoundedCornerShape(16.dp)
                ),
                shape = RoundedCornerShape(16.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color(0xFF173E37))
            ) {
                Text("فتح جدول الختمة  →", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Magic UI NumberTicker-inspired stat tile with a calm animated count. */
@Composable
private fun MagicMetricCard(
    title: String,
    value: Int,
    caption: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val animatedValue by animateIntAsState(
        targetValue = value,
        animationSpec = tween(850, easing = FastOutSlowInEasing),
        label = "metric-\$title"
    )
    Card(
        modifier = modifier.clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick)
            .border(1.dp, Brush.linearGradient(listOf(Color.White, Color(0xFFE5D7B8))), RoundedCornerShape(22.dp)),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = Ink.copy(alpha = 0.72f), fontSize = 11.sp)
            Text(animatedValue.toString(), color = Petrol, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text(caption, color = Gold.copy(alpha = 0.95f), fontSize = 10.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun MagicQuickAction(
    title: String,
    subtitle: String,
    symbol: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = SoftGreen),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(symbol, color = Petrol, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text(title, color = Petrol, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Ink.copy(alpha = 0.65f), fontSize = 9.sp)
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = CardDark), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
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
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = CardDark)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(reader.name, color = Ink, fontWeight = FontWeight.Bold)
                        Text(if (reader.active) "حساب نشط" else "حساب موقوف", color = if (reader.active) Petrol else Color.Red, fontSize = 12.sp)
                        if (reader.email.isNotBlank()) Text(reader.email, color = Ink.copy(alpha = 0.6f), fontSize = 11.sp)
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
    compact: Boolean = false
) {
    val paper = Color(0xFFFAF9F5)
    val paperHeader = Color(0xFFE9E7DF)
    val paperDone = Color(0xFFEAF0E9)
    Box(
        modifier = Modifier.width(width).height(if (header) 29.dp else 25.dp)
            .background(if (header) paperHeader else if (highlighted) paperDone else paper)
            .border(0.7.dp, Color(0xFF77766F))
            .padding(horizontal = 1.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value,
            color = Color(0xFF242521),
            fontSize = when {
                header && compact -> 7.sp
                header -> 9.sp
                compact -> 7.5.sp
                else -> 9.sp
            },
            fontWeight = if (header || highlighted) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            lineHeight = if (compact) 8.sp else 10.sp,
            maxLines = if (header) 2 else 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class MonthScheduleRow(
    val date: String,
    val assignment: AssignmentRow?
)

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
    var search by remember { mutableStateOf("") }

    // The displayed month starts from the device's current local calendar.
    val deviceCalendar = remember { Calendar.getInstance() }
    var selectedYear by remember { mutableIntStateOf(deviceCalendar.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(deviceCalendar.get(Calendar.MONTH)) }

    val activeReaders = readers.filter { it.active }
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
    val visible = monthRows.filter { row ->
        val a = row.assignment
        search.isBlank() ||
            row.date.contains(search, ignoreCase = true) ||
            formattedScheduleDate(row.date).contains(search) ||
            arabicWeekday(row.date).contains(search, ignoreCase = true) ||
            (a != null && (
                a.pageOne.toString().contains(search) ||
                a.pageTwo.toString().contains(search) ||
                a.readerOneName.contains(search, ignoreCase = true) ||
                a.readerTwoName.contains(search, ignoreCase = true)
            ))
    }

    fun changeMonth(delta: Int) {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.YEAR, selectedYear)
        calendar.set(Calendar.MONTH, selectedMonth)
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.add(Calendar.MONTH, delta)
        selectedYear = calendar.get(Calendar.YEAR)
        selectedMonth = calendar.get(Calendar.MONTH)
        search = ""
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val tableWidth = maxWidth
                val compact = tableWidth < 420.dp
                // Keep the same six-column order while proportionally fitting the device width.
                val dateWidth = tableWidth * 0.17f
                val weekdayWidth = tableWidth * 0.12f
                val pageWidth = tableWidth * 0.09f
                val readerWidth = tableWidth * 0.265f

                Column(
                    modifier = Modifier.fillMaxWidth()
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
                            fontSize = if (compact) 13.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )
                        Text(
                            "معهد القرآن الكريم في الكميت - وحدة التلاوة",
                            color = Color(0xFF282923),
                            fontSize = if (compact) 11.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().height(30.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { changeMonth(1) }) {
                            Text("‹", color = Color(0xFF35362F), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            monthTitle,
                            color = Color(0xFF282923),
                            fontSize = if (compact) 10.sp else 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        TextButton(onClick = { changeMonth(-1) }) {
                            Text("›", color = Color(0xFF35362F), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(Modifier.fillMaxWidth()) {
                        ScheduleTableCell("التاريخ", dateWidth, header = true, compact = compact)
                        ScheduleTableCell("اليوم", weekdayWidth, header = true, compact = compact)
                        ScheduleTableCell("الصفحة", pageWidth, header = true, compact = compact)
                        ScheduleTableCell("القارئ الأول", readerWidth, header = true, compact = compact)
                        ScheduleTableCell("الصفحة", pageWidth, header = true, compact = compact)
                        ScheduleTableCell("القارئ الثاني", readerWidth, header = true, compact = compact)
                    }

                    if (visible.isEmpty()) {
                        Text(
                            "لا توجد نتائج مطابقة للبحث في هذا الشهر.",
                            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            color = Color(0xFF383932),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        visible.forEachIndexed { index, row ->
                            val a = row.assignment
                            Row(
                                modifier = Modifier.clickable(enabled = canManage && a != null) {
                                    if (a != null) editing = a
                                }
                            ) {
                                ScheduleTableCell(
                                    formattedScheduleDate(row.date), dateWidth,
                                    highlighted = index % 2 == 0, compact = compact
                                )
                                ScheduleTableCell(
                                    arabicWeekday(row.date), weekdayWidth,
                                    highlighted = index % 2 == 0, compact = compact
                                )
                                ScheduleTableCell(
                                    a?.pageOne?.toString() ?: "", pageWidth,
                                    highlighted = a?.doneOne == true, compact = compact
                                )
                                ScheduleTableCell(
                                    a?.let { it.readerOneName + if (it.doneOne) " ✓" else "" } ?: "",
                                    readerWidth, highlighted = a?.doneOne == true, compact = compact
                                )
                                ScheduleTableCell(
                                    a?.pageTwo?.toString() ?: "", pageWidth,
                                    highlighted = a?.doneTwo == true, compact = compact
                                )
                                ScheduleTableCell(
                                    a?.let { it.readerTwoName + if (it.doneTwo) " ✓" else "" } ?: "",
                                    readerWidth, highlighted = a?.doneTwo == true, compact = compact
                                )
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("بحث بالتاريخ أو اليوم أو الصفحة أو القارئ") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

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
        AddAssignmentDialog(db, activeReaders, onDismiss = { showAdd = false }, onSaved = { showAdd = false; onChanged() })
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
private fun SettingsScreen(
    onLogin: (() -> Unit)? = null,
    onLogout: (() -> Unit)? = null
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        PageTitle("الإعدادات", "إعدادات المعهد والحماية")
        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("معهد القرآن الكريم في الكميت", color = Gold, fontWeight = FontWeight.Bold)
                Text("وحدة التلاوة – متابعة الختمة القرآنية اليومية", color = Ink)
                Spacer(Modifier.height(12.dp))
                Text("حالة البيانات: محلية وتعمل دون إنترنت", color = Gold)
                Text("المزامنة السحابية: غير مفعّلة بعد", color = Color(0xFFE0B45C))
                Text(
                    "لتفعيل دخول القارئ من هاتف مستقل ومزامنة البيانات، يلزم ربط مشروع Firebase الرسمي للمعهد.",
                    color = Ink.copy(alpha = 0.75f),
                    fontSize = 12.sp
                )
                if (onLogin != null) {
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onLogin, modifier = Modifier.fillMaxWidth()) {
                        Text("تسجيل الدخول")
                    }
                }
                if (onLogout != null) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                        Text("تسجيل الخروج")
                    }
                }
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
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = CardDark)) {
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
        Text("معهد القرآن الكريم في الكميت – وحدة التلاوة", modifier = Modifier.fillMaxWidth().background(Petrol).padding(12.dp), color = Color.White, fontSize = 11.sp)
    }
}
