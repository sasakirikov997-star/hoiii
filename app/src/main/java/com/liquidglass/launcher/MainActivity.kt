package com.liquidglass.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Ink = Color(0xFFF4F5F7)
private val Muted = Color(0xFFAEB3BC)
private val Glass = Color(0x26FFFFFF)
private val Line = Color(0x30FFFFFF)
private val BgTop = Color(0xFF383B41)
private val BgBottom = Color(0xFF090A0D)

data class LaunchApp(val label: String, val packageName: String, val icon: Drawable)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(45, 48, 54)
        window.navigationBarColor = android.graphics.Color.rgb(9, 10, 13)
        window.decorView.systemUiVisibility = 0
        setContent { LiquidLauncher() }
    }
}

@Composable
private fun LiquidLauncher() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("liquid_prefs", Context.MODE_PRIVATE) }
    var page by remember { mutableStateOf("home") }
    var showDrawer by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var clock by remember { mutableStateOf(Date()) }
    var columns by remember { mutableFloatStateOf(prefs.getInt("columns", 4).toFloat()) }
    var iconScale by remember { mutableFloatStateOf(prefs.getInt("iconScale", 54).toFloat()) }
    var glassLevel by remember { mutableFloatStateOf(prefs.getInt("glass", 28).toFloat()) }
    var compact by remember { mutableStateOf(prefs.getBoolean("compact", false)) }
    var showDate by remember { mutableStateOf(prefs.getBoolean("date", true)) }
    var showGreeting by remember { mutableStateOf(prefs.getBoolean("greeting", true)) }
    var appList by remember { mutableStateOf(loadApps(context)) }
    var selectedTab by remember { mutableStateOf("Все") }

    LaunchedEffect(Unit) {
        while (true) { clock = Date(); delay(1000) }
    }
    val time = remember(clock) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(clock) }
    val date = remember(clock) { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(clock).replaceFirstChar { it.uppercase() } }
    val filtered = appList.filter { it.label.contains(query, true) }.sortedBy { it.label.lowercase() }
    val alpha = (glassLevel / 100f).coerceIn(.08f, .62f)
    val drawerHeight = if (compact) 500.dp else 610.dp

    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(BgTop, Color(0xFF202228), BgBottom)))
    ) {
        // Soft ambient highlights create a restrained liquid-glass atmosphere.
        Box(Modifier.align(Alignment.TopEnd).size(250.dp).offset(x = 100.dp, y = 110.dp).background(Color(0x187F91A8), CircleShape))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    if (showGreeting) Text(greeting(), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(time, color = Ink, fontSize = 68.sp, lineHeight = 72.sp, fontWeight = FontWeight.ExtraLight, letterSpacing = (-2).sp)
                    if (showDate) Text(date, color = Muted, fontSize = 15.sp)
                }
                GlassIconButton(Icons.Rounded.Tune, "Настройки") { page = "settings"; showDrawer = false }
            }

            Spacer(Modifier.weight(1f))

            AnimatedContent(targetState = page, label = "main-page") { target ->
                when (target) {
                    "settings" -> SettingsPage(
                        columns, { columns = it; prefs.edit().putInt("columns", it.toInt()).apply() },
                        iconScale, { iconScale = it; prefs.edit().putInt("iconScale", it.toInt()).apply() },
                        glassLevel, { glassLevel = it; prefs.edit().putInt("glass", it.toInt()).apply() },
                        compact, { compact = it; prefs.edit().putBoolean("compact", it).apply() },
                        showDate, { showDate = it; prefs.edit().putBoolean("date", it).apply() },
                        showGreeting, { showGreeting = it; prefs.edit().putBoolean("greeting", it).apply() },
                        onBack = { page = "home" }
                    )
                    else -> {
                        Column {
                            GlassPanel(alpha = alpha, modifier = Modifier.fillMaxWidth().clickable { showDrawer = !showDrawer }) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(if (showDrawer) Icons.Rounded.Close else Icons.Rounded.GridView, null, tint = Ink)
                                    Spacer(Modifier.width(12.dp))
                                    Text(if (showDrawer) "Закрыть приложения" else "Все приложения", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                    Spacer(Modifier.weight(1f))
                                    Text("${appList.size}", color = Muted, fontSize = 13.sp)
                                    Icon(Icons.Rounded.ChevronRight, null, tint = Muted)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            if (showDrawer) {
                                GlassPanel(alpha = alpha, modifier = Modifier.fillMaxWidth().heightIn(max = drawerHeight)) {
                                    Column(Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Search, null, tint = Muted)
                                            Spacer(Modifier.width(8.dp))
                                            BasicTextField(
                                                value = query, onValueChange = { query = it },
                                                singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 15.sp),
                                                cursorBrush = SolidColor(Ink),
                                                modifier = Modifier.weight(1f),
                                                decorationBox = { inner ->
                                                    Box { if (query.isEmpty()) Text("Поиск приложений", color = Muted, fontSize = 15.sp); inner() }
                                                }
                                            )
                                            if (query.isNotEmpty()) Icon(Icons.Rounded.Close, null, tint = Muted, modifier = Modifier.clickable { query = "" })
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("Все", "А–Я").forEach { tab ->
                                                FilterChip(selected = selectedTab == tab, onClick = { selectedTab = tab }, label = { Text(tab) })
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(columns.toInt().coerceIn(3, 6)),
                                            modifier = Modifier.fillMaxWidth().heightIn(max = if (compact) 390.dp else 490.dp),
                                            verticalArrangement = Arrangement.spacedBy(15.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            items(filtered, key = { it.packageName }) { app ->
                                                AppTile(app, iconScale.dp, compact) {
                                                    context.packageManager.getLaunchIntentForPackage(app.packageName)?.let { context.startActivity(it) }
                                                }
                                            }
                                        }
                                        if (filtered.isEmpty()) Text("Ничего не найдено", color = Muted, modifier = Modifier.padding(18.dp))
                                    }
                                }
                            } else {
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Glass).border(1.dp, Line, RoundedCornerShape(26.dp)).padding(horizontal = 10.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                    val shortcuts = listOf("Телефон" to Icons.Rounded.Call, "Сообщения" to Icons.Rounded.Message, "Камера" to Icons.Rounded.CameraAlt, "Фото" to Icons.Rounded.Photo)
                                    shortcuts.forEach { (name, icon) ->
                                        Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable { launchByLabel(context, name) }.padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(icon, null, tint = Ink, modifier = Modifier.size(23.dp))
                                            Spacer(Modifier.height(4.dp))
                                            Text(name, color = Muted, fontSize = 10.sp, maxLines = 1)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                    Text("Проведи вверх по кнопке приложений", color = Color(0x66FFFFFF), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsPage(
    columns: Float, onColumns: (Float) -> Unit,
    iconScale: Float, onIconScale: (Float) -> Unit,
    glass: Float, onGlass: (Float) -> Unit,
    compact: Boolean, onCompact: (Boolean) -> Unit,
    showDate: Boolean, onShowDate: (Boolean) -> Unit,
    greeting: Boolean, onGreeting: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxWidth().heightIn(max = 620.dp).clip(RoundedCornerShape(30.dp)).background(Brush.verticalGradient(listOf(Color(0x3DFFFFFF), Color(0x16FFFFFF)))).border(1.dp, Line, RoundedCornerShape(30.dp)).padding(18.dp).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(Icons.Rounded.ArrowBack, "Назад", onBack)
            Spacer(Modifier.width(12.dp))
            Text("Настройки", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(18.dp))
        SettingsHeader("ВНЕШНИЙ ВИД")
        SettingSlider("Столбцы сетки", columns, 3f, 6f, { "${it.toInt()}" }, onColumns)
        SettingSlider("Размер иконок", iconScale, 40f, 72f, { "${it.toInt()} dp" }, onIconScale)
        SettingSlider("Прозрачность стекла", glass, 10f, 65f, { "${it.toInt()}%" }, onGlass)
        SettingsHeader("ЭКРАН")
        SettingSwitch("Компактный режим", compact, onCompact)
        SettingSwitch("Показывать дату", showDate, onShowDate)
        SettingSwitch("Приветствие", greeting, onGreeting)
        SettingsHeader("СИСТЕМА")
        Text("Приложения и запуск", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Text("Список автоматически обновляется при каждом запуске лаунчера. Для выбора лаунчера по умолчанию открой настройки Android → Приложения → Приложения по умолчанию → Главный экран.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(16.dp))
        Text("LIQUID GLASS  •  GRAY EDITION", color = Color(0xFF858B95), fontSize = 10.sp, letterSpacing = 1.4.sp)
    }
}

@Composable
private fun SettingsHeader(text: String) {
    Text(text, color = Color(0xFF9EA5AF), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
}
@Composable
private fun SettingSlider(title: String, value: Float, min: Float, max: Float, valueText: (Float) -> String, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Ink, fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            Text(valueText(value), color = Muted, fontSize = 12.sp)
        }
        Slider(value = value, onValueChange = onChange, valueRange = min..max)
    }
}
@Composable
private fun SettingSwitch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun GlassPanel(alpha: Float, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.clip(RoundedCornerShape(28.dp)).background(Color.White.copy(alpha = alpha)).border(1.dp, Color.White.copy(alpha = .14f), RoundedCornerShape(28.dp)).shadow(12.dp, RoundedCornerShape(28.dp)), content = content)
}
@Composable
private fun GlassIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Box(Modifier.size(46.dp).clip(CircleShape).background(Glass).border(1.dp, Line, CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, description, tint = Ink, modifier = Modifier.size(21.dp))
    }
}
@Composable
private fun AppTile(app: LaunchApp, iconSize: androidx.compose.ui.unit.Dp, compact: Boolean, onClick: () -> Unit) {
    val bitmap = remember(app.packageName) { drawableBitmap(app.icon) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(vertical = if (compact) 2.dp else 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(bitmap.asImageBitmap(), contentDescription = app.label, modifier = Modifier.size(iconSize).shadow(8.dp, RoundedCornerShape(18.dp)))
        Spacer(Modifier.height(6.dp))
        Text(app.label, color = Ink, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
private fun drawableBitmap(drawable: Drawable): Bitmap {
    val width = 144
    val bitmap = Bitmap.createBitmap(width, width, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, width, width)
    drawable.draw(canvas)
    return bitmap
}
private fun loadApps(context: Context): List<LaunchApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        .map { LaunchApp(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}
private fun launchByLabel(context: Context, label: String) {
    val pm = context.packageManager
    val candidates = loadApps(context)
    val app = candidates.firstOrNull { it.label.contains(label, true) }
    app?.let { pm.getLaunchIntentForPackage(it.packageName)?.let(context::startActivity) }
}
private fun greeting(): String {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when (hour) { in 5..11 -> "Доброе утро"; in 12..17 -> "Добрый день"; in 18..22 -> "Добрый вечер"; else -> "Доброй ночи" }
}
