package com.atollixglobal.nooraod

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

data class ClockFace(val id: String, val name: String, val style: String)

val FACES = listOf(
    ClockFace("bold_stack", "Bold Stack", "Large stacked hour and minute"),
    ClockFace("minimal", "Minimal Line", "Clean thin digital"),
    ClockFace("analog_classic", "Analog Classic", "Timeless round dial"),
    ClockFace("analog_modern", "Analog Modern", "Bold markers, no numbers"),
    ClockFace("neon_ring", "Neon Ring", "Glowing progress ring"),
    ClockFace("gradient", "Sunset Gradient", "Warm gradient digits"),
    ClockFace("serif", "Serif Elegant", "Editorial serif time"),
    ClockFace("mono", "Mono Terminal", "Monospace digital"),
    ClockFace("calendar", "Calendar Card", "Date first, time below"),
    ClockFace("photo", "Photo Frame", "Your photo, dimmed"),
    ClockFace("edge", "Edge Glow", "Time with glowing border"),
    ClockFace("festival", "Festival Lights", "Celebration dots and gold"),
    ClockFace("orbit", "Orbit", "Seconds orbiting the dial"),
    ClockFace("big_date", "Big Date", "Huge day number"),
    ClockFace("dual", "Dual Time", "Local plus UTC"),
    ClockFace("word", "Word Clock", "Time in words")
)

fun hourText(now: LocalDateTime, use24: Boolean): String {
    val h = if (use24) now.hour else {
        val x = now.hour % 12; if (x == 0) 12 else x
    }
    return h.toString().padStart(2, '0')
}

fun minuteText(now: LocalDateTime): String = now.minute.toString().padStart(2, '0')

fun amPm(now: LocalDateTime, use24: Boolean): String =
    if (use24) "" else if (now.hour < 12) "AM" else "PM"

fun dateText(now: LocalDateTime, lang: String): String {
    val locale = Locale.forLanguageTag(lang)
    return now.format(DateTimeFormatter.ofPattern("EEE, d MMM", locale))
}

private fun wordHour(h: Int): String = listOf(
    "twelve","one","two","three","four","five","six","seven","eight","nine","ten","eleven"
)[h % 12]

@Composable
fun ClockFaceView(
    faceId: String,
    now: LocalDateTime,
    settings: NoorSettings,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = Color(settings.accent)
    val scale = if (compact) 0.45f else if (settings.extraLargeText) 1.25f else 1f
    fun maybeDeva(s: String) = if (settings.devanagariDigits) devanagari(s) else s
    val hh = maybeDeva(hourText(now, settings.use24Hour))
    val mm = maybeDeva(minuteText(now))
    val sec = maybeDeva(now.second.toString().padStart(2, '0'))

    Box(modifier, contentAlignment = Alignment.Center) {
        when (faceId) {
            "analog_classic", "analog_modern", "orbit" -> {
                Canvas(Modifier.size((260 * scale).dp)) {
                    val c = center; val r = size.minDimension / 2f
                    drawCircle(Color.White.copy(alpha = 0.12f), r, c, style = Stroke(2f))
                    for (i in 0 until 60) {
                        val a = Math.toRadians((i * 6 - 90).toDouble())
                        val major = i % 5 == 0
                        val inner = r * if (major) 0.82f else 0.90f
                        drawLine(
                            if (major) accent else Color.White.copy(alpha = 0.45f),
                            Offset(c.x + (inner * cos(a)).toFloat(), c.y + (inner * sin(a)).toFloat()),
                            Offset(c.x + (r * 0.96f * cos(a)).toFloat(), c.y + (r * 0.96f * sin(a)).toFloat()),
                            strokeWidth = if (major) 5f else 2f, cap = StrokeCap.Round
                        )
                    }
                    fun hand(angleDeg: Double, len: Float, color: Color, width: Float) {
                        val a = Math.toRadians(angleDeg - 90)
                        drawLine(color, c, Offset(c.x + (len * cos(a)).toFloat(), c.y + (len * sin(a)).toFloat()), width, StrokeCap.Round)
                    }
                    hand((now.hour % 12) * 30.0 + now.minute * 0.5, r * 0.52f, Color.White, 10f)
                    hand(now.minute * 6.0 + now.second * 0.1, r * 0.76f, Color.White, 7f)
                    if (faceId == "orbit" || settings.showSeconds) {
                        val a = Math.toRadians(now.second * 6.0 - 90)
                        drawCircle(accent, 10f, Offset(c.x + (r * 0.96f * cos(a)).toFloat(), c.y + (r * 0.96f * sin(a)).toFloat()))
                        hand(now.second * 6.0, r * 0.84f, accent, 3f)
                    }
                    drawCircle(accent, 8f, c)
                }
                if (faceId == "analog_modern") {
                    Text("$hh:$mm", color = Color.White.copy(alpha = 0.85f), fontSize = (18 * scale).sp,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
                }
            }
            "neon_ring" -> {
                Canvas(Modifier.size((280 * scale).dp)) {
                    val r = size.minDimension / 2f - 14f
                    drawCircle(Color.White.copy(alpha = 0.10f), r, center, style = Stroke(10f))
                    drawArc(accent, -90f, (now.minute * 60 + now.second) / 3600f * 360f, false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                        style = Stroke(10f, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$hh:$mm", color = Color.White, fontSize = (64 * scale).sp, fontWeight = FontWeight.Light)
                    Text(amPm(now, settings.use24Hour), color = accent, fontSize = (16 * scale).sp, letterSpacing = 4.sp)
                }
            }
            "minimal" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(hh, color = Color.White, fontSize = (92 * scale).sp, fontWeight = FontWeight.ExtraLight)
                    Text(":", color = accent, fontSize = (72 * scale).sp, fontWeight = FontWeight.ExtraLight)
                    Text(mm, color = Color.White.copy(alpha = 0.75f), fontSize = (92 * scale).sp, fontWeight = FontWeight.ExtraLight)
                }
                Box(Modifier.width((120 * scale).dp).height(2.dp)) {
                    Canvas(Modifier.fillMaxSize()) { drawRect(accent) }
                }
            }
            "gradient" -> Text(
                "$hh:$mm", fontSize = (96 * scale).sp, fontWeight = FontWeight.Bold,
                style = androidx.compose.ui.text.TextStyle(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFFF9A5A), Color(0xFFFFD166), Color(0xFF7DE2FC)))
                )
            )
            "serif" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$hh : $mm", color = Color(0xFFF5EFE0), fontSize = (76 * scale).sp,
                    fontFamily = FontFamily.Serif, fontWeight = FontWeight.Light)
                Text(dateText(now, settings.language).uppercase(), color = accent,
                    fontSize = (14 * scale).sp, letterSpacing = 5.sp, fontFamily = FontFamily.Serif)
            }
            "mono" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$hh:$mm${if (settings.showSeconds) ":$sec" else ""}", color = Color(0xFF8CF5A6),
                    fontSize = (68 * scale).sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Text("> ${dateText(now, settings.language)}", color = Color(0xFF8CF5A6).copy(alpha = 0.7f),
                    fontSize = (15 * scale).sp, fontFamily = FontFamily.Monospace)
            }
            "calendar" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(maybeDeva(now.dayOfMonth.toString()), color = accent, fontSize = (110 * scale).sp, fontWeight = FontWeight.Bold)
                Text(dateText(now, settings.language).uppercase(), color = Color.White, fontSize = (18 * scale).sp, letterSpacing = 3.sp)
                Text("$hh:$mm ${amPm(now, settings.use24Hour)}", color = Color.White.copy(alpha = 0.8f), fontSize = (34 * scale).sp, fontWeight = FontWeight.Light)
            }
            "big_date" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(now.format(DateTimeFormatter.ofPattern("EEEE", Locale.forLanguageTag(settings.language))),
                    color = Color.White.copy(alpha = 0.7f), fontSize = (20 * scale).sp, letterSpacing = 2.sp)
                Text("$hh:$mm", color = Color.White, fontSize = (104 * scale).sp, fontWeight = FontWeight.Black)
            }
            "dual" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$hh:$mm", color = Color.White, fontSize = (84 * scale).sp, fontWeight = FontWeight.Light)
                val utc = java.time.ZonedDateTime.now(java.time.ZoneOffset.UTC)
                Text("UTC ${utc.hour.toString().padStart(2,'0')}:${utc.minute.toString().padStart(2,'0')}",
                    color = accent, fontSize = (20 * scale).sp, letterSpacing = 2.sp)
            }
            "word" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("It's", color = Color.White.copy(alpha = 0.6f), fontSize = (22 * scale).sp)
                Text(wordHour(now.hour), color = Color.White, fontSize = (64 * scale).sp, fontWeight = FontWeight.Bold)
                Text(maybeDeva(now.minute.toString().padStart(2, '0')), color = accent, fontSize = (64 * scale).sp, fontWeight = FontWeight.Light)
            }
            "festival" -> {
                Canvas(Modifier.fillMaxSize()) {
                    val cols = listOf(Color(0xFFFFD166), Color(0xFFFF6B9D), Color(0xFF7DE2FC), Color(0xFF8CF5A6))
                    for (i in 0 until 28) {
                        val x = (i * 137 % 100) / 100f * size.width
                        val y = (i * 89 % 100) / 100f * size.height
                        drawCircle(cols[i % 4].copy(alpha = 0.55f), 4f + (i % 3) * 2f, Offset(x, y))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$hh:$mm", color = Color(0xFFFFD166), fontSize = (88 * scale).sp, fontWeight = FontWeight.Bold)
                    Text("✦ ${dateText(now, settings.language)} ✦", color = Color.White, fontSize = (16 * scale).sp)
                }
            }
            "edge", "photo" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$hh:$mm", color = Color.White, fontSize = (96 * scale).sp, fontWeight = FontWeight.Light,
                    textAlign = TextAlign.Center)
                Text(dateText(now, settings.language), color = accent, fontSize = (17 * scale).sp, letterSpacing = 2.sp)
            }
            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) { // bold_stack
                Text(hh, color = Color.White, fontSize = (118 * scale).sp, fontWeight = FontWeight.Black, lineHeight = (108 * scale).sp)
                Text(mm, color = accent, fontSize = (118 * scale).sp, fontWeight = FontWeight.Black, lineHeight = (108 * scale).sp)
                if (amPm(now, settings.use24Hour).isNotEmpty())
                    Text(amPm(now, settings.use24Hour), color = Color.White.copy(alpha = 0.65f),
                        fontSize = (16 * scale).sp, letterSpacing = 6.sp)
            }
        }
    }
}
