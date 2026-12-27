package com.liquidglass.launcher

import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LaunchApp(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val pm = packageManager
            val apps = remember {
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
                    .map { LaunchApp(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
                    .distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
            }
            var showApps by remember { mutableStateOf(false) }
            val time = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
            val date = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()) }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF35383D), Color(0xFF17191D), Color(0xFF090A0C)))).padding(22.dp)) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(time, color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Light)
                        Text(date.replaceFirstChar { it.uppercase() }, color = Color(0xFFBFC3C9), fontSize = 15.sp)
                    }
                    Column {
                        Surface(color = Color(0x35FFFFFF), shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth().clickable { showApps = !showApps }) {
                            Text(if (showApps) "Закрыть список приложений" else "Все приложения  ·  ${apps.size}", color = Color.White, modifier = Modifier.padding(18.dp), fontSize = 15.sp)
                        }
                        Spacer(Modifier.height(14.dp))
                        if (showApps) {
                            LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.heightIn(max = 430.dp), verticalArrangement = Arrangement.spacedBy(18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(apps) { app ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable {
                                        val launch = pm.getLaunchIntentForPackage(app.packageName)
                                        if (launch != null) startActivity(launch)
                                    }.padding(4.dp)) {
                                        Text("◉", color = Color(0xFFE0E2E6), fontSize = 30.sp)
                                        Spacer(Modifier.height(6.dp))
                                        Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 1)
                                    }
                                }
                            }
                        } else {
                            Row(Modifier.fillMaxWidth().background(Color(0x26FFFFFF), RoundedCornerShape(28.dp)).padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                                listOf("Телефон", "Сообщения", "Камера", "Фото").forEach { Text(it, color = Color(0xFFE2E4E8), fontSize = 12.sp) }
                            }
                        }
                    }
                }
            }
        }
    }
}