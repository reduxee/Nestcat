package com.nestcat.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.nestcat.app.R

/** 霞鹜文楷:手写感中文字体 */
val WenKai = FontFamily(
    Font(R.font.lxgw_wenkai_regular, FontWeight.Normal),
    Font(R.font.lxgw_wenkai_medium, FontWeight.Medium)
)

private val Base = Typography()

val NestcatTypography = Typography(
    displayLarge = Base.displayLarge.copy(fontFamily = WenKai),
    displayMedium = Base.displayMedium.copy(fontFamily = WenKai),
    displaySmall = Base.displaySmall.copy(fontFamily = WenKai),
    headlineLarge = Base.headlineLarge.copy(fontFamily = WenKai),
    headlineMedium = Base.headlineMedium.copy(fontFamily = WenKai),
    headlineSmall = Base.headlineSmall.copy(fontFamily = WenKai),
    titleLarge = Base.titleLarge.copy(fontFamily = WenKai),
    titleMedium = Base.titleMedium.copy(fontFamily = WenKai),
    titleSmall = Base.titleSmall.copy(fontFamily = WenKai),
    bodyLarge = Base.bodyLarge.copy(fontFamily = WenKai),
    bodyMedium = Base.bodyMedium.copy(fontFamily = WenKai),
    bodySmall = Base.bodySmall.copy(fontFamily = WenKai),
    labelLarge = Base.labelLarge.copy(fontFamily = WenKai),
    labelMedium = Base.labelMedium.copy(fontFamily = WenKai),
    labelSmall = Base.labelSmall.copy(fontFamily = WenKai)
)
