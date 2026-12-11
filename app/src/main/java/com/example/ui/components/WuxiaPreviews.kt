package com.example.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.ui.theme.WuxiaLifeTheme
import com.example.ui.theme.WuxiaTheme

@Preview(
    name = "Dark Ink",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
    backgroundColor = 0xFF0A0A0A
)
@Preview(
    name = "Light Xuan",
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
    backgroundColor = 0xFFF4EDE0
)
@Preview(
    name = "Arabic RTL",
    locale = "ar",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
    backgroundColor = 0xFF0A0A0A
)
@Preview(
    name = "Font 200%",
    fontScale = 2.0f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
    backgroundColor = 0xFF0A0A0A
)
annotation class WuxiaComponentPreviews

@Composable
fun WuxiaPreviewBox(
    modifier: Modifier = Modifier,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val config = LocalConfiguration.current
    val localeLang = config.locales[0]?.language ?: "en"
    val appLanguage = when (localeLang) {
        "ar" -> AppLanguage.ARABIC
        "zh" -> AppLanguage.CHINESE
        else -> AppLanguage.ENGLISH
    }
    val dir = if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        WuxiaLifeTheme(
            language = appLanguage,
            reducedMotion = false,
            arabicNumerals = appLanguage == AppLanguage.ARABIC,
            darkTheme = darkTheme
        ) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .background(WuxiaTheme.colors.base)
                    .padding(12.dp)
            ) {
                content()
            }
        }
    }
}
