package com.atollixglobal.nooraod

import android.content.pm.ActivityInfo
import android.graphics.BitmapFactory
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import kotlin.math.roundToInt

class AodActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        setContent {
            val store = remember { SettingsStore(this) }
            val settings by store.flow.collectAsState(initial = NoorSettings())
            AodScreen(settings, onExit = { finish() })
        }
    }
}

@Composable
fun AodScreen(settings: NoorSettings, onExit: () -> Unit) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var shiftTick by remember { mutableIntStateOf(0) }
    var pocket by remember { mutableStateOf(false) }
    val battery = remember(now.minute) { batteryPercent(context) }
    val charging = remember(now.minute) { isCharging(context) }

    LaunchedEffect(settings.bedsideLandscape) {
        (context as? ComponentActivity)?.requestedOrientation =
            if (settings.bedsideLandscape) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
    LaunchedEffect(Unit) {
        while (true) { now = LocalDateTime.now(); delay(1000) }
    }
    LaunchedEffect(settings.pixelShift) {
        while (true) { delay(60_000); shiftTick++ }
    }
    // Timeout
    LaunchedEffect(settings.timeoutSec) {
        if (settings.timeoutSec > 0) { delay(settings.timeoutSec * 1000L); onExit() }
    }
    // Battery guard
    LaunchedEffect(now.minute) {
        if (!batteryOk(context, settings)) onExit()
    }
    // Pocket mode via proximity
    DisposableEffect(settings.pocketMode) {
        if (!settings.pocketMode) return@DisposableEffect onDispose { }
        val sm = context.getSystemService(SensorManager::class.java)
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                pocket = e.values.firstOrNull()?.let { it < (sensor?.maximumRange ?: 5f) } ?: false
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) { }
        }
        if (sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        onDispose { sm?.unregisterListener(listener) }
    }
    // Window brightness
    LaunchedEffect(settings.brightness) {
        (context as? ComponentActivity)?.window?.attributes =
            (context as ComponentActivity).window.attributes.apply {
                screenBrightness = settings.brightness.coerceIn(0.01f, 1f)
            }
    }

    val accent = Color(settings.accent)
    val shiftX = if (settings.pixelShift) ((shiftTick % 5) - 2) * 3 else 0
    val shiftY = if (settings.pixelShift) (((shiftTick / 5) % 5) - 2) * 3 else 0

    val edgeAnim = rememberInfiniteTransition(label = "edge")
    val edgePhase by edgeAnim.animateFloat(
        0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "phase"
    )

    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .pointerInput(settings.doubleTapLock) {
                detectTapGestures(onDoubleTap = {
                    if (settings.doubleTapLock && !LockHelper.lockNow()) onExit()
                    else if (!settings.doubleTapLock) onExit()
                })
            }
    ) {
        if (pocket) {
            // Pocket: pure black, saves battery, prevents burn-in.
            Box(Modifier.fillMaxSize().background(Color.Black))
            return@Box
        }
        // Photo background (dimmed)
        if (settings.faceId == "photo" && settings.photoUri.isNotEmpty()) {
            val bmp = remember(settings.photoUri) {
                try {
                    context.contentResolver.openInputStream(Uri.parse(settings.photoUri))?.use {
                        BitmapFactory.decodeStream(it)
                    }?.asImageBitmap()
                } catch (_: Exception) { null }
            }
            if (bmp != null) {
                Image(bmp, null, Modifier.fillMaxSize().alpha(0.35f), contentScale = ContentScale.Crop)
            }
        }
        // Edge glow
        if (settings.edgeLight || settings.faceId == "edge") {
            Canvas(Modifier.fillMaxSize()) {
                val inset = 6f
                drawRoundRect(
                    brush = Brush.sweepGradient(
                        listOf(Color.Transparent, accent.copy(alpha = 0.9f), Color.Transparent, accent.copy(alpha = 0.5f), Color.Transparent),
                        center = center
                    ),
                    topLeft = Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(48f, 48f),
                    style = Stroke(5f)
                )
                // moving glow dot
                val t = edgePhase / 360f
                val x = inset + t * (size.width - inset * 2)
                drawCircle(accent, 7f, Offset(x, inset))
            }
        }

        Column(
            Modifier.fillMaxSize()
                .offset { IntOffset(shiftX, shiftY) }
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (settings.customText.isNotBlank()) {
                Text(settings.customText, color = accent.copy(alpha = 0.9f), fontSize = 17.sp,
                    fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(18.dp))
            }
            ClockFaceView(settings.faceId, now, settings)
            Spacer(Modifier.height(20.dp))
            if (settings.showDate && settings.faceId !in listOf("serif", "calendar", "mono", "festival", "edge", "photo")) {
                Text(dateText(now, settings.language), color = Color.White.copy(alpha = 0.65f), fontSize = 17.sp)
            }
            if (settings.showBattery && battery >= 0) {
                Spacer(Modifier.height(10.dp))
                Text(
                    if (charging) "⚡ $battery%  Charging" else "🔋 $battery%",
                    color = if (battery <= 20 && !charging) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.6f),
                    fontSize = 15.sp
                )
            }
            if (settings.emergencyText.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier.background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text("🆘 ${settings.emergencyText}", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                }
            }
            if (settings.showNotifications && NotificationHub.items.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    NotificationHub.items.take(4).forEach { (title, text) ->
                        Row(
                            Modifier.padding(vertical = 3.dp)
                                .background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(50))
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Canvas(Modifier.size(8.dp)) { drawCircle(accent) }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (settings.privacyMode) title else if (text.isBlank()) title else "$title · $text",
                                color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, maxLines = 1
                            )
                        }
                    }
                    if (settings.privacyMode) {
                        Text("${NotificationHub.items.size} notification(s) · text hidden",
                            color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp)
                    }
                }
            }
        }
        Text(
            "Double-tap to exit",
            color = Color.White.copy(alpha = 0.25f), fontSize = 12.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp)
        )
    }
}
