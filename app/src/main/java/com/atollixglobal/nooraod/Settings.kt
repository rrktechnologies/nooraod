package com.atollixglobal.nooraod

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "noor_settings")

data class NoorSettings(
    val faceId: String = "bold_stack",
    val accent: Long = 0xFFFFD166,
    val brightness: Float = 0.55f,
    val timeoutSec: Int = 0, // 0 = always on
    val pixelShift: Boolean = true,
    val pocketMode: Boolean = true,
    val edgeLight: Boolean = true,
    val showNotifications: Boolean = true,
    val privacyMode: Boolean = true,
    val showBattery: Boolean = true,
    val showDate: Boolean = true,
    val showSeconds: Boolean = false,
    val use24Hour: Boolean = false,
    val customText: String = "",
    val photoUri: String = "",
    val scheduleEnabled: Boolean = false,
    val scheduleStartHour: Int = 22,
    val scheduleEndHour: Int = 7,
    val batteryGuard: Boolean = true,
    val batteryCutoff: Int = 15,
    val smartProfiles: Boolean = true,
    val language: String = "en",
    val devanagariDigits: Boolean = false,
    val autoStartOnLock: Boolean = false,
    val doubleTapLock: Boolean = true,
    val liftToPeek: Boolean = false,
    val musicControls: Boolean = true,
    val extraLargeText: Boolean = false,
    val emergencyText: String = "",
    val bedsideLandscape: Boolean = false
)

class SettingsStore(private val context: Context) {
    private object K {
        val FACE = stringPreferencesKey("face")
        val ACCENT = longPreferencesKey("accent")
        val BRIGHT = floatPreferencesKey("bright")
        val TIMEOUT = intPreferencesKey("timeout")
        val SHIFT = booleanPreferencesKey("shift")
        val POCKET = booleanPreferencesKey("pocket")
        val EDGE = booleanPreferencesKey("edge")
        val NOTIF = booleanPreferencesKey("notif")
        val PRIVACY = booleanPreferencesKey("privacy")
        val BATTERY = booleanPreferencesKey("battery")
        val DATE = booleanPreferencesKey("date")
        val SECONDS = booleanPreferencesKey("seconds")
        val H24 = booleanPreferencesKey("h24")
        val CUSTOM = stringPreferencesKey("custom")
        val PHOTO = stringPreferencesKey("photo")
        val SCHED = booleanPreferencesKey("sched")
        val SCHED_S = intPreferencesKey("sched_s")
        val SCHED_E = intPreferencesKey("sched_e")
        val GUARD = booleanPreferencesKey("guard")
        val CUTOFF = intPreferencesKey("cutoff")
        val PROFILES = booleanPreferencesKey("profiles")
        val LANG = stringPreferencesKey("lang")
        val DEVA = booleanPreferencesKey("deva")
        val AUTOLOCK = booleanPreferencesKey("autolock")
        val DTAP = booleanPreferencesKey("dtap")
        val LIFT = booleanPreferencesKey("lift")
        val MUSIC = booleanPreferencesKey("music")
        val XL = booleanPreferencesKey("xl")
        val EMERG = stringPreferencesKey("emerg")
        val BEDSIDE = booleanPreferencesKey("bedside")
    }

    val flow: Flow<NoorSettings> = context.dataStore.data.map { p ->
        val d = NoorSettings()
        NoorSettings(
            faceId = p[K.FACE] ?: d.faceId,
            accent = p[K.ACCENT] ?: d.accent,
            brightness = p[K.BRIGHT] ?: d.brightness,
            timeoutSec = p[K.TIMEOUT] ?: d.timeoutSec,
            pixelShift = p[K.SHIFT] ?: d.pixelShift,
            pocketMode = p[K.POCKET] ?: d.pocketMode,
            edgeLight = p[K.EDGE] ?: d.edgeLight,
            showNotifications = p[K.NOTIF] ?: d.showNotifications,
            privacyMode = p[K.PRIVACY] ?: d.privacyMode,
            showBattery = p[K.BATTERY] ?: d.showBattery,
            showDate = p[K.DATE] ?: d.showDate,
            showSeconds = p[K.SECONDS] ?: d.showSeconds,
            use24Hour = p[K.H24] ?: d.use24Hour,
            customText = p[K.CUSTOM] ?: d.customText,
            photoUri = p[K.PHOTO] ?: d.photoUri,
            scheduleEnabled = p[K.SCHED] ?: d.scheduleEnabled,
            scheduleStartHour = p[K.SCHED_S] ?: d.scheduleStartHour,
            scheduleEndHour = p[K.SCHED_E] ?: d.scheduleEndHour,
            batteryGuard = p[K.GUARD] ?: d.batteryGuard,
            batteryCutoff = p[K.CUTOFF] ?: d.batteryCutoff,
            smartProfiles = p[K.PROFILES] ?: d.smartProfiles,
            language = p[K.LANG] ?: d.language,
            devanagariDigits = p[K.DEVA] ?: d.devanagariDigits,
            autoStartOnLock = p[K.AUTOLOCK] ?: d.autoStartOnLock,
            doubleTapLock = p[K.DTAP] ?: d.doubleTapLock,
            liftToPeek = p[K.LIFT] ?: d.liftToPeek,
            musicControls = p[K.MUSIC] ?: d.musicControls,
            extraLargeText = p[K.XL] ?: d.extraLargeText,
            emergencyText = p[K.EMERG] ?: d.emergencyText,
            bedsideLandscape = p[K.BEDSIDE] ?: d.bedsideLandscape
        )
    }

    suspend fun update(transform: (NoorSettings) -> NoorSettings, current: NoorSettings) {
        val s = transform(current)
        context.dataStore.edit { p ->
            p[K.FACE] = s.faceId; p[K.ACCENT] = s.accent; p[K.BRIGHT] = s.brightness
            p[K.TIMEOUT] = s.timeoutSec; p[K.SHIFT] = s.pixelShift; p[K.POCKET] = s.pocketMode
            p[K.EDGE] = s.edgeLight; p[K.NOTIF] = s.showNotifications; p[K.PRIVACY] = s.privacyMode
            p[K.BATTERY] = s.showBattery; p[K.DATE] = s.showDate; p[K.SECONDS] = s.showSeconds
            p[K.H24] = s.use24Hour; p[K.CUSTOM] = s.customText; p[K.PHOTO] = s.photoUri
            p[K.SCHED] = s.scheduleEnabled; p[K.SCHED_S] = s.scheduleStartHour; p[K.SCHED_E] = s.scheduleEndHour
            p[K.GUARD] = s.batteryGuard; p[K.CUTOFF] = s.batteryCutoff; p[K.PROFILES] = s.smartProfiles
            p[K.LANG] = s.language; p[K.DEVA] = s.devanagariDigits; p[K.AUTOLOCK] = s.autoStartOnLock
            p[K.DTAP] = s.doubleTapLock; p[K.LIFT] = s.liftToPeek; p[K.MUSIC] = s.musicControls
            p[K.XL] = s.extraLargeText; p[K.EMERG] = s.emergencyText; p[K.BEDSIDE] = s.bedsideLandscape
        }
    }

    fun exportJson(s: NoorSettings): String =
        """{"face":"${s.faceId}","accent":${s.accent},"brightness":${s.brightness},"timeout":${s.timeoutSec},"custom":"${s.customText.replace("\"", "")}","language":"${s.language}"}"""
}

val LANGUAGES = listOf(
    "en" to "English", "hi" to "Hindi", "bn" to "Bengali", "mr" to "Marathi",
    "ta" to "Tamil", "te" to "Telugu", "gu" to "Gujarati", "pa" to "Punjabi",
    "kn" to "Kannada", "ml" to "Malayalam", "or" to "Odia", "ur" to "Urdu"
)

fun devanagari(text: String): String {
    val digits = "०१२३४५६७८९"
    return text.map { if (it.isDigit()) digits[it - '0'] else it }.joinToString("")
}
