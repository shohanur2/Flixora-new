package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val BlackOpsOneFamily = FontFamily(
    Font(R.font.black_ops_one_regular, FontWeight.Normal)
)

val RobotoSlabFamily = FontFamily(
    Font(R.font.roboto_slab_variable, FontWeight.Normal),
    Font(R.font.roboto_slab_variable, FontWeight.Medium),
    Font(R.font.roboto_slab_variable, FontWeight.Bold)
)

val OpenSansFamily = FontFamily(
    Font(R.font.open_sans_variable, FontWeight.Normal),
    Font(R.font.open_sans_variable, FontWeight.Medium),
    Font(R.font.open_sans_variable, FontWeight.SemiBold),
    Font(R.font.open_sans_variable, FontWeight.Bold)
)

val RobotoFamily = FontFamily(
    Font(R.font.roboto_variable, FontWeight.Normal),
    Font(R.font.roboto_variable, FontWeight.Medium),
    Font(R.font.roboto_variable, FontWeight.Bold)
)

val FlixoraTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = BlackOpsOneFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = 2.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = RobotoSlabFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = RobotoSlabFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = OpenSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = OpenSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = OpenSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = OpenSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = RobotoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = RobotoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    ),
    labelSmall = TextStyle(
        fontFamily = RobotoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp
    )
)
