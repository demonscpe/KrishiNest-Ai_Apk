package com.krishinest_ai.ui.session

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

fun Context.localizedContext(languageCode: String): Context {
    val locale = Locale.forLanguageTag(languageCode)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    return createConfigurationContext(config)
}
