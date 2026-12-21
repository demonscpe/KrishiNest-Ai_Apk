package com.krishinest_ai.ui.session

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

fun Context.localizedContext(languageCode: String): Context {
    val locale = Locale.forLanguageTag(languageCode)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    val configCtx = createConfigurationContext(config)
    return object : ContextWrapper(this) {
        override fun getResources(): Resources = configCtx.resources
        override fun getAssets(): AssetManager = configCtx.assets
    }
}
