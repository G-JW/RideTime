package com.gjw.ridetime.ui.theme

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.gjw.ridetime.Brand
import com.gjw.ridetime.R

@Composable
fun RideTheme(isDark: Boolean, brand: Brand = Brand.RIDETIME, content: @Composable () -> Unit) {
    val accent = colorResource(brand.accent)
    val ink = Color(0xFF151510)
    val base = if (isDark) Color(0xFF0E0F0E) else Color(0xFFF7F7F5)
    val text = if (isDark) Color(0xFFF1F1EC) else ink
    val muted = if (isDark) Color(0xFFBDBDB6) else Color(0xFF595A55)
    val surface = if (isDark) Color(0xFF1A1B19) else Color.White
    val primary = if (isDark) accent else lerp(accent, Color.Black, 0.61f)
    val colors = (if (isDark) darkColorScheme() else lightColorScheme()).copy(
        primary = primary, onPrimary = if (isDark) ink else Color.White,
        background = base, onBackground = text, surface = base, onSurface = text,
        surfaceContainer = surface, surfaceContainerHigh = surface,
        surfaceVariant = surface, onSurfaceVariant = muted,
        primaryContainer = if (brand == Brand.RIDETIME && !isDark) ink else accent,
        onPrimaryContainer = if (brand == Brand.RIDETIME && !isDark) Color.White else ink,
        secondaryContainer = lerp(surface, accent, if (isDark) .19f else .30f),
        onSecondaryContainer = primary, outlineVariant = text.copy(alpha = .14f),
        tertiaryContainer = accent, surfaceTint = primary
    )
    MaterialTheme(colorScheme = colors, content = content)
}

@Composable
fun Group(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(vertical = 6.dp), content = content)
    }
}

@Composable
fun Badge(icon: Int) {
    val bike = icon == R.drawable.mark
    Surface(shape = CircleShape, color = if (bike) MaterialTheme.colorScheme.tertiaryContainer
        else MaterialTheme.colorScheme.secondaryContainer) {
        Icon(painterResource(icon), null, Modifier.size(42.dp).padding(if (bike) 0.dp else 10.dp),
            tint = if (bike) Color.Black else MaterialTheme.colorScheme.primary)
    }
}
