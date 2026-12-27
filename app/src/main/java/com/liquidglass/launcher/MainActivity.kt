package com.liquidglass.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val White = Color(0xFFF4F5F7)
private val Secondary = Color(0xFFADB2BC)
private val BorderGlass = Color(0x30FFFFFF)
private val Top = Color(0xFF34373D)
private val Bottom = Color(0xFF090A0D)

data class LaunchApp(val label: String, val packageName: String, val icon: Drawable)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(52, 55, 61)
        window.navigationBarColor = android.graphics.Color.rgb(9, 10, 13)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        setContent { LiquidGlassApp() }
    }
}

@Composable
private fun LiquidGlassApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("liquid_prefs", Context.MODE_PRIVATE) }
    var screen by remember { mutableStateOf("home") }
    var search by remember { mutableStateOf("") }
    var clock by remember { mutableStateOf(Date()) }
    var columns by remember { mutableFloatStateOf(prefs.getInt("columns", 4).toFloat()) }
    var iconSize by remember { mutableFloatStateOf(prefs.getInt("iconSize", 52).toFloat()) }
    var glass by remember { mutableFloatStateOf(prefs.getInt("glass", 25).toFloat()) }
    var showDate by remember { mutableStateOf(prefs.getBoolean("date", true)) }
    var showGreeting by remember { mutableStateOf(prefs.getBoolean("greeting", true)) }
    var compact by remember { mutableStateOf(prefs.getBoolean("compact", false)) }
    var refreshKey by remember { mutableIntStateOf(0) }

    val apps by produceState(initialValue = emptyList<LaunchApp>(), refreshKey) {
        value = withContext(Dispatchers.IO) { loadApps(context) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            clock = Date()
            val now = Calendar.getInstance()
            val wait = (60 - now.get(Calendar.SECOND)) * 1000L
            delay(wait.coerceAtLeast(1000L))
        }
    }

    val time = remember(clock) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(clock) }
    val date = remember(clock) {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(clock)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }
    val alpha = (glass / 100f).coerceIn(.08f, .55f)
    val filteredApps = remember(apps, search) {
        apps.filter { it.label.contains(search, ignoreCase = true) }
    }
    val favorites = remember(apps) { apps.take(8) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bottom, surface = Color(0xFF24272D), onSurface = White,
        primary = Color(0xFFD8DCE3), onPrimary = Color(0xFF202329)
    )) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Top, Color(0xFF202329), Bottom)))) {
            // Fixed, low-cost gradient background: no real-time blur or per-frame effects.
            Box(Modifier.align(Alignment.TopEnd).offset(x = 90.dp, y = 110.dp).size(230.dp)
                .background(Color(0x187F91A8), CircleShape))
            AnimatedContent(
                targetState = screen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "launcher-screen"
            ) { target ->
                when (target) {
                    "apps" -> AppDrawer(
                        apps = filteredApps, query = search, onQuery = { search = it },
                        columns = columns.toInt(), iconSize = iconSize, compact = compact,
                        alpha = alpha, onBack = { screen = "home" },
                        onLaunch = { launchApp(context, it) }
                    )
                    "settings" -> SettingsScreen(
                        columns = columns, onColumns = {
                            columns = it; prefs.edit().putInt("columns", it.toInt()).apply()
                        },
                        iconSize = iconSize, onIconSize = {
                            iconSize = it; prefs.edit().putInt("iconSize", it.toInt()).apply()
                        },
                        glass = glass, onGlass = {
                            glass = it; prefs.edit().putInt("glass", it.toInt()).apply()
                        },
                        showDate = showDate, onShowDate = {
                            showDate = it; prefs.edit().putBoolean("date", it).apply()
                        },
                        showGreeting = showGreeting, onShowGreeting = {
                            showGreeting = it; prefs.edit().putBoolean("greeting", it).apply()
                        },
                        compact = compact, onCompact = {
                            compact = it; prefs.edit().putBoolean("compact", it).apply()
                        },
                        onRefresh = { refreshKey++ }, onBack = { screen = "home" }, alpha = alpha
                    )
                    else -> HomeScreen(
                        time = time, date = date, showDate = showDate,
                        greeting = if (showGreeting) greeting() else null,
                        apps = favorites, iconSize = iconSize, compact = compact,
                        alpha = alpha, onOpenApps = { screen = "apps" },
                        onOpenSettings = { screen = "settings" },
                        onLaunch = { launchApp(context, it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    time: String, date: String, showDate: Boolean, greeting: String?,
    apps: List<LaunchApp>, iconSize: Float, compact: Boolean, alpha: Float,
    onOpenApps: () -> Unit, onOpenSettings: () -> Unit, onLaunch: (LaunchApp) -> Unit
) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                if (greeting != null) Text(greeting, color = Secondary, fontSize = 14.sp)
                Text(time, color = White, fontSize = 70.sp, lineHeight = 76.sp,
                    fontWeight = FontWeight.ExtraLight, letterSpacing = (-2).sp)
                if (showDate) Text(date, color = Secondary, fontSize = 15.sp)
            }
            GlassButton(icon = { Icon(Icons.Rounded.Tune, null, tint = White) }, label = "Настройки", onClick = onOpenSettings)
        }
        Spacer(Modifier.height(26.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Избранное", color = White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("Все приложения  ›", color = Secondary, fontSize = 12.sp,
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpenApps).padding(8.dp))
        }
        Spacer(Modifier.height(12.dp))
        GlassSurface(alpha, Modifier.fillMaxWidth().weight(1f)) {
            if (apps.isEmpty()) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Rounded.Apps, null, tint = Secondary, modifier = Modifier.size(36.dp))
                    Text("Приложения не найдены", color = Secondary, fontSize = 13.sp)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 18.dp)
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        AppIcon(app, iconSize.dp, compact, onClick = { onLaunch(app) })
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        GlassSurface(alpha, Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                val dock = listOf(
                    "Телефон" to Icons.Rounded.Call,
                    "Сообщения" to Icons.Rounded.Message,
                    "Камера" to Icons.Rounded.CameraAlt,
                    "Фото" to Icons.Rounded.Photo
                )
                dock.forEach { (name, icon) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .clickable { launchByLabelPlaceholder(name, apps, onLaunch) }
                        .padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(icon, null, tint = White, modifier = Modifier.size(23.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(name, color = Secondary, fontSize = 10.sp, maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("LIQUID GLASS  •  GRAY EDITION", color = Color(0x667F8792),
            fontSize = 9.sp, letterSpacing = 1.8.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

private fun launchByLabelPlaceholder(label: String, apps: List<LaunchApp>, onLaunch: (LaunchApp) -> Unit) {
    val terms = when (label) {
        "Телефон" -> listOf("телефон", "phone", "dialer")
        "Сообщения" -> listOf("сообщения", "messages", "messaging")
        "Камера" -> listOf("камера", "camera")
        else -> listOf("фото", "галерея", "photos", "gallery")
    }
    apps.firstOrNull { app -> terms.any { app.label.contains(it, true) } }?.let(onLaunch)
}

@Composable
private fun AppDrawer(
    apps: List<LaunchApp>, query: String, onQuery: (String) -> Unit,
    columns: Int, iconSize: Float, compact: Boolean, alpha: Float,
    onBack: () -> Unit, onLaunch: (LaunchApp) -> Unit
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassButton(icon = { Icon(Icons.Rounded.ArrowBack, null, tint = White) }, label = "Назад", onClick = onBack)
            Spacer(Modifier.width(14.dp))
            Text("Приложения", color = White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("${apps.size}", color = Secondary, fontSize = 13.sp)
        }
        Spacer(Modifier.height(16.dp))
        GlassSurface(alpha, Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, null, tint = Secondary)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Поиск приложений", color = Secondary, fontSize = 15.sp)
                    BasicTextField(value = query, onValueChange = onQuery, singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = White, fontSize = 15.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(White))
                }
                if (query.isNotEmpty()) Icon(Icons.Rounded.Close, null, tint = Secondary,
                    modifier = Modifier.clickable { onQuery("") })
            }
        }
        Spacer(Modifier.height(12.dp))
        if (apps.isEmpty()) {
            Text("Ничего не найдено", color = Secondary, modifier = Modifier.padding(18.dp))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns.coerceIn(3, 6)),
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = alpha * .45f))
                    .border(1.dp, BorderGlass, RoundedCornerShape(28.dp)).padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    AppIcon(app, iconSize.dp, compact, onClick = { onLaunch(app) })
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    columns: Float, onColumns: (Float) -> Unit,
    iconSize: Float, onIconSize: (Float) -> Unit,
    glass: Float, onGlass: (Float) -> Unit,
    showDate: Boolean, onShowDate: (Boolean) -> Unit,
    showGreeting: Boolean, onShowGreeting: (Boolean) -> Unit,
    compact: Boolean, onCompact: (Boolean) -> Unit,
    onRefresh: () -> Unit, onBack: () -> Unit, alpha: Float
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
        .padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassButton(icon = { Icon(Icons.Rounded.ArrowBack, null, tint = White) }, label = "Назад", onClick = onBack)
            Spacer(Modifier.width(14.dp))
            Text("Настройки", color = White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(16.dp))
        GlassSurface(alpha, Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
                Text("ВНЕШНИЙ ВИД", color = Secondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                SliderSetting("Столбцы приложений", columns, 3f, 6f, "${columns.toInt()}", onColumns)
                SliderSetting("Размер иконок", iconSize, 40f, 72f, "${iconSize.toInt()} dp", onIconSize)
                SliderSetting("Прозрачность стекла", glass, 10f, 55f, "${glass.toInt()}%", onGlass)
                HorizontalDivider(color = BorderGlass, modifier = Modifier.padding(vertical = 12.dp))
                Text("ГЛАВНЫЙ ЭКРАН", color = Secondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                SwitchSetting("Показывать дату", showDate, onShowDate)
                SwitchSetting("Приветствие", showGreeting, onShowGreeting)
                SwitchSetting("Компактный режим", compact, onCompact)
                HorizontalDivider(color = BorderGlass, modifier = Modifier.padding(vertical = 12.dp))
                Text("ПРИЛОЖЕНИЯ", color = Secondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onRefresh).padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Refresh, null, tint = White)
                    Spacer(Modifier.width(12.dp))
                    Text("Обновить список приложений", color = White, fontSize = 14.sp)
                }
                Text("Выбрать лаунчер по умолчанию: Настройки Android → Приложения → Приложения по умолчанию → Главный экран.",
                    color = Secondary, fontSize = 12.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(18.dp))
                Text("LIQUID GLASS  •  VERSION 0.3", color = Color(0x667F8792), fontSize = 10.sp, letterSpacing = 1.4.sp)
            }
        }
    }
}

@Composable
private fun SliderSetting(title: String, value: Float, min: Float, max: Float, valueLabel: String, onValue: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = White, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Text(valueLabel, color = Secondary, fontSize = 12.sp)
        }
        Slider(value = value, onValueChange = onValue, valueRange = min..max)
    }
}
@Composable
private fun SwitchSetting(title: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}
@Composable
private fun GlassSurface(alpha: Float, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.clip(RoundedCornerShape(28.dp))
        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = alpha), Color.White.copy(alpha = alpha * .48f))))
        .border(1.dp, BorderGlass, RoundedCornerShape(28.dp)), content = content)
}
@Composable
private fun GlassButton(icon: @Composable () -> Unit, label: String, onClick: () -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = .10f))
        .border(1.dp, BorderGlass, RoundedCornerShape(18.dp)).clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        icon()
        Text(label, color = White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
@Composable
private fun AppIcon(app: LaunchApp, size: androidx.compose.ui.unit.Dp, compact: Boolean, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)
        .padding(vertical = if (compact) 2.dp else 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        AndroidView(
            factory = { ctx ->
                ImageView(ctx).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    val source = app.icon.constantState?.newDrawable(ctx.resources)?.mutate() ?: app.icon
                    setImageDrawable(source)
                    contentDescription = app.label
                }
            },
            modifier = Modifier.size(size)
        )
        Spacer(Modifier.height(6.dp))
        Text(app.label, color = White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
private fun loadApps(context: Context): List<LaunchApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        .mapNotNull { info ->
            runCatching {
                LaunchApp(info.loadLabel(pm).toString(), info.activityInfo.packageName, info.loadIcon(pm))
            }.getOrNull()
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase(Locale.getDefault()) }
}
private fun launchApp(context: Context, app: LaunchApp) {
    runCatching { context.packageManager.getLaunchIntentForPackage(app.packageName) }
        .getOrNull()?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { context.startActivity(it) }
}
private fun greeting(): String {
    return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Доброе утро"
        in 12..17 -> "Добрый день"
        in 18..22 -> "Добрый вечер"
        else -> "Доброй ночи"
    }
}
