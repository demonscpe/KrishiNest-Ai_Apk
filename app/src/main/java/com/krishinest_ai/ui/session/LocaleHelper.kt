package com.krishinest_ai.ui.session

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import java.util.Locale

data class LanguageOption(
    val code: String,
    val nativeLabel: String,
    val englishLabel: String,
    val shortLabel: String = nativeLabel,
)

/**
 * All 23 languages supported by the KrishiNest AI backend (`preferred_language`) and web app.
 */
val SUPPORTED_LANGUAGES: List<LanguageOption> = listOf(
    LanguageOption("en", "English", "English", "EN"),
    LanguageOption("hi", "हिन्दी", "Hindi"),
    LanguageOption("te", "తెలుగు", "Telugu"),
    LanguageOption("ta", "தமிழ்", "Tamil"),
    LanguageOption("kn", "ಕನ್ನಡ", "Kannada"),
    LanguageOption("ml", "മലയാളം", "Malayalam"),
    LanguageOption("mr", "मराठी", "Marathi"),
    LanguageOption("bn", "বাংলা", "Bengali"),
    LanguageOption("gu", "ગુજરાતી", "Gujarati"),
    LanguageOption("pa", "ਪੰਜਾਬੀ", "Punjabi"),
    LanguageOption("sa", "संस्कृतम्", "Sanskrit"),
    LanguageOption("ur", "اردو", "Urdu"),
    LanguageOption("or", "ଓଡ଼ିଆ", "Odia"),
    LanguageOption("as", "অসমীয়া", "Assamese"),
    LanguageOption("ne", "नेपाली", "Nepali"),
    LanguageOption("es", "Español", "Spanish"),
    LanguageOption("fr", "Français", "French"),
    LanguageOption("de", "Deutsch", "German"),
    LanguageOption("it", "Italiano", "Italian"),
    LanguageOption("ru", "Русский", "Russian"),
    LanguageOption("ja", "日本語", "Japanese"),
    LanguageOption("ko", "한국어", "Korean"),
    LanguageOption("zh-CN", "中文（简体）", "Chinese (Simplified)", "中文"),
)

val SUPPORTED_LANGUAGE_CODES: Set<String> = SUPPORTED_LANGUAGES.map { it.code }.toSet()

/**
 * Reply languages accepted directly by the deployed assistant & speech endpoints.
 */
val ASSISTANT_LANGUAGE_CODES: Set<String> = setOf("en", "te", "hi", "ta", "kn")

fun languageOptionFor(code: String): LanguageOption =
    SUPPORTED_LANGUAGES.firstOrNull { it.code == code } ?: SUPPORTED_LANGUAGES.first()

fun toAssistantLanguage(code: String): String =
    if (code in ASSISTANT_LANGUAGE_CODES) code else "en"

fun isRtlLanguage(code: String): Boolean = code.trim().lowercase().startsWith("ur")

fun Context.localizedContext(languageCode: String): Context {
    val safeCode = if (languageCode in SUPPORTED_LANGUAGE_CODES) languageCode else "en"
    val locale = Locale.forLanguageTag(safeCode)
    Locale.setDefault(locale)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    config.setLocales(LocaleList(locale))
    config.setLayoutDirection(locale)
    val configCtx = createConfigurationContext(config)
    return object : ContextWrapper(this) {
        override fun getResources(): Resources = configCtx.resources
        override fun getAssets(): AssetManager = configCtx.assets
    }
}
