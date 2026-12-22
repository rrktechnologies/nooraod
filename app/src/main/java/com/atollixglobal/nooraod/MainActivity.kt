package com.atollixglobal.nooraod

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime

private val Bg = Color(0xFF0B0B10)
private val Card = Color(0xFF17171F)
private val Gold = Color(0xFFFFD166)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Gold, background = Bg, surface = Card)) {
                NoorApp()
            }
        }
    }
}

@Composable
fun NoorApp() {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val settings by store.flow.collectAsState(initial = NoorSettings())
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); delay(1000) } }

    fun update(transform: (NoorSettings) -> NoorSettings) {
        scope.launch { store.update(transform, settings) }
    }

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            NavigationBar(containerColor = Card) {
                listOf("Home", "Faces", "Settings", "More").forEachIndexed { i, label ->
                    NavigationBarItem(
                        selected = tab == i, onClick = { tab = i },
                        icon = { Text(listOf("◉", "◐", "⚙", "✦")[i], fontSize = 18.sp) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(18.dp))
            Text("Noor AOD", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
            Text("Always-on clock by Atollix Global · English", color = Color.White.copy(alpha = 0.55f), fontSize = 14.sp)
            Spacer(Modifier.height(18.dp))

            when (tab) {
                0 -> HomeTab(settings, now, ::update)
                1 -> FacesTab(settings, now, ::update)
                2 -> SettingsTab(settings, ::update)
                else -> MoreTab(settings, ::update)
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Card, RoundedCornerShape(22.dp)).padding(18.dp)
    ) {
        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        content()
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ToggleRow(label: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Color.White, fontSize = 16.sp)
            if (sub.isNotEmpty()) Text(sub, color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun HomeTab(settings: NoorSettings, now: LocalDateTime, update: ((NoorSettings) -> NoorSettings) -> Unit) {
    val context = LocalContext.current
    // Live preview phone frame
    Box(
        Modifier.fillMaxWidth().height(430.dp)
            .background(Color.Black, RoundedCornerShape(36.dp))
            .border(2.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(36.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (settings.customText.isNotBlank())
                Text(settings.customText, color = Color(settings.accent), fontSize = 15.sp)
            ClockFaceView(settings.faceId, now, settings)
            Spacer(Modifier.height(12.dp))
            Text(dateText(now, settings.language), color = Color.White.copy(alpha = 0.6f), fontSize = 15.sp)
            val pct = batteryPercent(context)
            if (settings.showBattery && pct >= 0)
                Text(if (isCharging(context)) "⚡ $pct% Charging" else "🔋 $pct%",
                    color = Color.White.copy(alpha = 0.55f), fontSize = 14.sp)
        }
    }
    Spacer(Modifier.height(16.dp))
    Button(
        onClick = { context.startActivity(Intent(context, AodActivity::class.java)) },
        modifier = Modifier.fillMaxWidth().height(58.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black)
    ) { Text("▶  Start Always-On Display", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
    Spacer(Modifier.height(10.dp))
    OutlinedButton(
        onClick = {
            val intent = Intent(context, AodService::class.java)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
        },
        modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(18.dp)
    ) { Text("Enable background service (auto-start on lock)") }
    Spacer(Modifier.height(16.dp))

    SectionCard("Accent colour") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(0xFFFFD166L, 0xFF7DE2FCL, 0xFFFF6B9DL, 0xFF8CF5A6L, 0xFFB388FFL, 0xFFFFFFFFL, 0xFFFF9A5AL)
                .forEach { c ->
                    Box(
                        Modifier.size(42.dp).clip(CircleShape).background(Color(c))
                            .border(if (settings.accent == c) 3.dp else 0.dp, Color.White, CircleShape)
                            .clickable { update { it.copy(accent = c) } }
                    )
                }
        }
    }

    SectionCard("Permissions") {
        PermissionRow("Draw over other apps", Settings.canDrawOverlays(context)) {
            context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
        }
        val notifEnabled = remember {
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?.contains(context.packageName) == true
        }
        PermissionRow("Notification access", notifEnabled) {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        PermissionRow("Accessibility (double-tap lock)", LockHelper.service != null) {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        PermissionRow("Battery optimisation off", true) {
            try {
                context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}")))
            } catch (_: Exception) {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
        Text(
            "Noor AOD never reads your screen. Accessibility is used only to turn the screen off on double-tap. No internet permission — everything stays on your phone.",
            color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp
        )
    }

    SectionCard("Honest battery note") {
        Text(
            "This is a software always-on display: the screen stays on showing a mostly black clock. " +
                "On AMOLED screens black pixels use very little power; on LCD screens battery use is higher. " +
                "Pixel-shift, pocket mode and the battery guard help protect your screen and battery.",
            color = Color.White.copy(alpha = 0.65f), fontSize = 14.sp
        )
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (granted) "✓" else "○", color = if (granted) Color(0xFF8CF5A6) else Gold, fontSize = 18.sp)
        Spacer(Modifier.width(10.dp))
        Text(label, color = Color.White, modifier = Modifier.weight(1f))
        TextButton(onClick = onClick) { Text(if (granted) "Open" else "Allow") }
    }
}

@Composable
private fun FacesTab(settings: NoorSettings, now: LocalDateTime, update: ((NoorSettings) -> NoorSettings) -> Unit) {
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { }
            update { it.copy(photoUri = uri.toString(), faceId = "photo") }
        }
    }
    Text("${FACES.size} original clock designs", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    Text("Inspired by premium phone clocks, designed originally for Noor AOD.",
        color = Color.White.copy(alpha = 0.55f), fontSize = 14.sp)
    Spacer(Modifier.height(14.dp))
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.height(720.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(FACES) { face ->
            val selected = settings.faceId == face.id
            Column(
                Modifier.background(Color.Black, RoundedCornerShape(24.dp))
                    .border(if (selected) 2.dp else 1.dp,
                        if (selected) Gold else Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                    .clickable { update { it.copy(faceId = face.id) } }
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.height(150.dp), contentAlignment = Alignment.Center) {
                    ClockFaceView(face.id, now, settings, compact = true)
                }
                Text(face.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(face.style, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                if (selected) Text("✓ Selected", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    OutlinedButton(
        onClick = { photoPicker.launch(arrayOf("image/*")) },
        modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)
    ) { Text("🖼  Choose photo for Photo Frame face") }
}

@Composable
private fun SettingsTab(settings: NoorSettings, update: ((NoorSettings) -> NoorSettings) -> Unit) {
    SectionCard("Display") {
        Text("Brightness ${(settings.brightness * 100).toInt()}%", color = Color.White)
        Slider(settings.brightness, { v -> update { it.copy(brightness = v) } }, valueRange = 0.05f..1f)
        Text("Timeout", color = Color.White, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "Always", 30 to "30s", 60 to "1m", 300 to "5m", 900 to "15m").forEach { (sec, label) ->
                FilterChip(
                    selected = settings.timeoutSec == sec,
                    onClick = { update { it.copy(timeoutSec = sec) } },
                    label = { Text(label) }
                )
            }
        }
        ToggleRow("24-hour clock", "", settings.use24Hour) { v -> update { it.copy(use24Hour = v) } }
        ToggleRow("Show seconds", "", settings.showSeconds) { v -> update { it.copy(showSeconds = v) } }
        ToggleRow("Show date", "", settings.showDate) { v -> update { it.copy(showDate = v) } }
        ToggleRow("Show battery", "With charging state", settings.showBattery) { v -> update { it.copy(showBattery = v) } }
        ToggleRow("Extra-large text", "Accessibility", settings.extraLargeText) { v -> update { it.copy(extraLargeText = v) } }
        ToggleRow("Bedside landscape", "Desk clock mode", settings.bedsideLandscape) { v -> update { it.copy(bedsideLandscape = v) } }
    }
    SectionCard("Protection & battery") {
        ToggleRow("Pixel shift", "Moves clock slightly to prevent burn-in", settings.pixelShift) { v -> update { it.copy(pixelShift = v) } }
        ToggleRow("Pocket mode", "Black screen when covered / in pocket", settings.pocketMode) { v -> update { it.copy(pocketMode = v) } }
        ToggleRow("Battery guard", "Turn off below ${settings.batteryCutoff}% when not charging", settings.batteryGuard) { v -> update { it.copy(batteryGuard = v) } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(10, 15, 20, 30).forEach { pct ->
                FilterChip(selected = settings.batteryCutoff == pct,
                    onClick = { update { it.copy(batteryCutoff = pct) } }, label = { Text("$pct%") })
            }
        }
        ToggleRow("Schedule", "Only ${settings.scheduleStartHour}:00 – ${settings.scheduleEndHour}:00", settings.scheduleEnabled) { v -> update { it.copy(scheduleEnabled = v) } }
        ToggleRow("Smart profiles", "Night dimming + charging glance", settings.smartProfiles) { v -> update { it.copy(smartProfiles = v) } }
    }
    SectionCard("Notifications & edge light") {
        ToggleRow("Show notifications", "Needs notification access", settings.showNotifications) { v -> update { it.copy(showNotifications = v) } }
        ToggleRow("Privacy mode", "Hide message text, show app name only", settings.privacyMode) { v -> update { it.copy(privacyMode = v) } }
        ToggleRow("Edge glow light", "Animated border light", settings.edgeLight) { v -> update { it.copy(edgeLight = v) } }
        ToggleRow("Music glance", "Media info when playing", settings.musicControls) { v -> update { it.copy(musicControls = v) } }
    }
    SectionCard("Behaviour") {
        ToggleRow("Auto-start on lock", "Needs background service enabled", settings.autoStartOnLock) { v -> update { it.copy(autoStartOnLock = v) } }
        ToggleRow("Double-tap to lock / exit", "Uses accessibility lock helper", settings.doubleTapLock) { v -> update { it.copy(doubleTapLock = v) } }
        ToggleRow("Lift to peek", "Wake glance when you lift the phone", settings.liftToPeek) { v -> update { it.copy(liftToPeek = v) } }
    }
}

@Composable
private fun MoreTab(settings: NoorSettings, update: ((NoorSettings) -> NoorSettings) -> Unit) {
    val context = LocalContext.current
    var custom by remember(settings.customText) { mutableStateOf(settings.customText) }
    var emergency by remember(settings.emergencyText) { mutableStateOf(settings.emergencyText) }

    SectionCard("Your words") {
        OutlinedTextField(custom, { custom = it }, label = { Text("Custom text line") },
            placeholder = { Text("e.g. Stay focused ✦ Ravi") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(onClick = { update { it.copy(customText = custom) } }, modifier = Modifier.fillMaxWidth()) {
            Text("Save custom text")
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(emergency, { emergency = it }, label = { Text("Emergency info card") },
            placeholder = { Text("e.g. Blood group B+ · Call home") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(onClick = { update { it.copy(emergencyText = emergency) } }, modifier = Modifier.fillMaxWidth()) {
            Text("Save emergency card")
        }
    }

    SectionCard("Language") {
        Text("App language: English (default). Date language:", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        LANGUAGES.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (code, name) ->
                    FilterChip(selected = settings.language == code,
                        onClick = { update { it.copy(language = code) } }, label = { Text(name) })
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        ToggleRow("Devanagari digits", "१२३ instead of 123", settings.devanagariDigits) { v -> update { it.copy(devanagariDigits = v) } }
    }

    SectionCard("Backup & about") {
        val store = remember { SettingsStore(context) }
        OutlinedButton(
            onClick = {
                val json = store.exportJson(settings)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"; putExtra(Intent.EXTRA_TEXT, json)
                    putExtra(Intent.EXTRA_SUBJECT, "Noor AOD theme backup")
                }
                context.startActivity(Intent.createChooser(send, "Export theme"))
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Export theme backup (JSON)") }
        Spacer(Modifier.height(10.dp))
        Text(
            "Noor AOD v1.0.0 by Atollix Global\n" +
                "• ${FACES.size} original clock faces\n" +
                "• No ads, no analytics, no internet permission\n" +
                "• Quick Settings tile + Dream screensaver included\n" +
                "• Support: support@atollixglobal.com",
            color = Color.White.copy(alpha = 0.65f), fontSize = 14.sp
        )
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://atollixglobal.com")))
        }) { Text("atollixglobal.com") }
    }
}
