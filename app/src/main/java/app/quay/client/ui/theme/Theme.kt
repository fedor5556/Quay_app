package app.quay.client.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColors = darkColorScheme(
    primary = QuayTeal,
    onPrimary = QuayInk,
    secondary = QuayAmber,
    background = QuayInk,
    surface = QuaySurfaceDark,
)

private val LightColors = lightColorScheme(
    primary = QuayTealDark,
    onPrimary = QuaySurfaceLight,
    secondary = QuayAmber,
    background = QuaySurfaceLight,
    surface = QuaySurfaceLight,
)

@Composable
fun QuayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Material You dynamic color, available on Android 12+.
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = QuayTypography,
        content = content,
    )
}
