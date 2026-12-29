package com.zaknis.courthub.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Bawaan = Typography()

/** Judul dan angka besar: tebal, rapat, dan lebar tiap digitnya sama. */
private fun TextStyle.judul(jarak: Double) = copy(
    fontWeight = FontWeight.Bold,
    letterSpacing = jarak.sp,
    fontFeatureSettings = "tnum",
)

val Typography = Typography(
    displaySmall = Bawaan.displaySmall.judul(-0.8),
    headlineLarge = Bawaan.headlineLarge.judul(-0.8),
    headlineMedium = Bawaan.headlineMedium.judul(-0.6),
    headlineSmall = Bawaan.headlineSmall.judul(-0.4),
    titleLarge = Bawaan.titleLarge.judul(-0.3),
    titleMedium = Bawaan.titleMedium.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
    ),
    titleSmall = Bawaan.titleSmall.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
    ),
    bodyLarge = Bawaan.bodyLarge.copy(letterSpacing = 0.1.sp),
    bodyMedium = Bawaan.bodyMedium.copy(letterSpacing = 0.1.sp),
    bodySmall = Bawaan.bodySmall.copy(letterSpacing = 0.2.sp),
    labelLarge = Bawaan.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = Bawaan.labelMedium.copy(letterSpacing = 0.1.sp),
)
