package com.omnifit.app.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.platform.rememberLocalImageBitmap
import com.omnifit.shared.model.ThemeMode

@Immutable
data class OmniFitTokens(
    val mode: ThemeMode,
    val isDark: Boolean,
    val isSport: Boolean,
    val background: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val border: Color,
    val navBg: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val accentFg: Color,
    val accentSoft: Color,
    val accentSoftFg: Color,
    val ok: Color,
    val okBg: Color,
    val warn: Color,
    val warnBg: Color,
    val err: Color,
    val errBg: Color,
    val cardRadius: Dp,
    val buttonRadius: Dp,
    val inputRadius: Dp
)

private val DarkSportTokens = OmniFitTokens(
    mode = ThemeMode.DARK_SPORT,
    isDark = true,
    isSport = true,
    background = Color(0xFF08090C),
    surface = Color(0xFF12151B),
    surface2 = Color(0xFF1A1F28),
    surface3 = Color(0xFF232936),
    border = Color(0xFF262C38),
    navBg = Color(0xFF0E1117),
    text = Color(0xFFF4F7FA),
    muted = Color(0xFF8E99AD),
    accent = Color(0xFFC8FF2E),
    accentFg = Color(0xFF08090C),
    accentSoft = Color(0xFF222914),
    accentSoftFg = Color(0xFFD4FF57),
    ok = Color(0xFF38E58B),
    okBg = Color(0xFF102B1F),
    warn = Color(0xFFFFB830),
    warnBg = Color(0xFF2E220B),
    err = Color(0xFFFF5C5C),
    errBg = Color(0xFF311214),
    cardRadius = 16.dp,
    buttonRadius = 12.dp,
    inputRadius = 10.dp
)

private val M3LightTokens = OmniFitTokens(
    mode = ThemeMode.MATERIAL3_LIGHT,
    isDark = false,
    isSport = false,
    background = Color(0xFFF6F8FC),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFEBF1FA),
    surface3 = Color(0xFFDFE8F6),
    border = Color(0x1F0B57D0),
    navBg = Color(0xFFEEF3FA),
    text = Color(0xFF1A1C1E),
    muted = Color(0xFF565F6D),
    accent = Color(0xFF0B57D0),
    accentFg = Color(0xFFFFFFFF),
    accentSoft = Color(0xFFD3E3FD),
    accentSoftFg = Color(0xFF041E49),
    ok = Color(0xFF146C2E),
    okBg = Color(0xFFDDF3E4),
    warn = Color(0xFF9A5400),
    warnBg = Color(0xFFFFF0CC),
    err = Color(0xFFB3261E),
    errBg = Color(0xFFFDE7E5),
    cardRadius = 24.dp,
    buttonRadius = 999.dp,
    inputRadius = 14.dp
)

private val M3DarkTokens = OmniFitTokens(
    mode = ThemeMode.MATERIAL3_DARK,
    isDark = true,
    isSport = false,
    background = Color(0xFF111318),
    surface = Color(0xFF1B1F27),
    surface2 = Color(0xFF252B36),
    surface3 = Color(0xFF2F3746),
    border = Color(0x1FA8C7FA),
    navBg = Color(0xFF1E232D),
    text = Color(0xFFE3E7EE),
    muted = Color(0xFF9BA6B8),
    accent = Color(0xFFA8C7FA),
    accentFg = Color(0xFF062E6F),
    accentSoft = Color(0xFF004A77),
    accentSoftFg = Color(0xFFD3E3FD),
    ok = Color(0xFF78DC9B),
    okBg = Color(0xFF173524),
    warn = Color(0xFFFFD575),
    warnBg = Color(0xFF3A2C10),
    err = Color(0xFFF69B94),
    errBg = Color(0xFF3F1D1E),
    cardRadius = 24.dp,
    buttonRadius = 999.dp,
    inputRadius = 14.dp
)

val LocalOmniFitTokens = staticCompositionLocalOf { DarkSportTokens }

fun tokensFor(mode: ThemeMode): OmniFitTokens = when (mode) {
    ThemeMode.DARK_SPORT -> DarkSportTokens
    ThemeMode.MATERIAL3_LIGHT -> M3LightTokens
    ThemeMode.MATERIAL3_DARK -> M3DarkTokens
}

private fun OmniFitTokens.toColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = accent,
        onPrimary = accentFg,
        primaryContainer = accentSoft,
        onPrimaryContainer = accentSoftFg,
        background = background,
        onBackground = text,
        surface = surface,
        onSurface = text,
        surfaceVariant = surface2,
        onSurfaceVariant = muted,
        outline = border,
        error = err,
        errorContainer = errBg
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = accentFg,
        primaryContainer = accentSoft,
        onPrimaryContainer = accentSoftFg,
        background = background,
        onBackground = text,
        surface = surface,
        onSurface = text,
        surfaceVariant = surface2,
        onSurfaceVariant = muted,
        outline = border,
        error = err,
        errorContainer = errBg
    )
}

@Composable
fun OmniFitTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val tokens = tokensFor(themeMode)
    CompositionLocalProvider(LocalOmniFitTokens provides tokens) {
        MaterialTheme(
            colorScheme = tokens.toColorScheme(),
            content = content
        )
    }
}

@Composable
fun OmniFitCard(
    modifier: Modifier = Modifier,
    tonal: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val t = LocalOmniFitTokens.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(t.cardRadius),
        colors = CardDefaults.cardColors(containerColor = if (tonal) t.surface2 else t.surface),
        border = BorderStroke(1.dp, t.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun OmniFitSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    val t = LocalOmniFitTokens.current
    Text(
        text = if (t.isSport) text.uppercase() else text,
        color = t.muted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = if (t.isSport) 0.9.sp else 0.2.sp,
        modifier = modifier
    )
}

@Composable
fun OmniFitPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    soft: Boolean = false,
    enabled: Boolean = true
) {
    val t = LocalOmniFitTokens.current
    val bg = when {
        !enabled -> t.surface3
        primary -> t.accent
        soft -> t.accentSoft
        else -> t.surface2
    }
    val fg = when {
        !enabled -> t.muted
        primary -> t.accentFg
        soft -> t.accentSoftFg
        else -> t.text
    }
    val border = if (!primary && !soft) BorderStroke(1.dp, t.border) else null

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(t.buttonRadius))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(t.buttonRadius),
        color = bg,
        border = border
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = fg,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OmniFitSegmentedRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalOmniFitTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(t.buttonRadius))
            .background(t.surface2)
            .border(1.dp, t.border, RoundedCornerShape(t.buttonRadius))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(t.buttonRadius))
                    .background(if (selected) t.accent else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 9.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) t.accentFg else t.muted,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun OmniFitAvatar(
    displayName: String,
    avatarUri: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val t = LocalOmniFitTokens.current
    val bitmap = rememberLocalImageBitmap(avatarUri)
    val initials = displayName
        .trim()
        .split(' ')
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "A" }

    val baseModifier = modifier
        .size(size)
        .clip(CircleShape)
        .background(t.accentSoft)
        .border(1.5.dp, t.accent.copy(alpha = 0.55f), CircleShape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Box(modifier = baseModifier, contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Avatar di $displayName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                color = t.accentSoftFg,
                fontSize = (size.value * 0.36f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
