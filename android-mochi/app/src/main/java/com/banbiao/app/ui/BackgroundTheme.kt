package com.banbiao.app.ui

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.banbiao.app.data.CadenceBackground
import ui.feice.mochi.theme.MochiColorScheme

/** Applies the brightness slider to a colour without turning it into a flat grey. */
internal fun CadenceBackground.shade(color: Color, dark: Boolean): Color {
    val amount = brightness.coerceIn(-0.35f, 0.35f)
    if (amount == 0f) return color
    val target = if (amount > 0f) Color.White else Color.Black
    return lerp(color, target, kotlin.math.abs(amount) * if (dark) 0.55f else 0.45f)
}

internal fun CadenceBackground.paper(dark: Boolean): Color {
    val base = Color(color)
    val tinted = if (dark) lerp(base, Color(0xFF171315), 0.58f) else base
    return shade(tinted, dark)
}

/** Tints the grouped background and the containers cards sit on, leaving text contrast intact. */
internal fun cadenceColors(dark: Boolean, background: CadenceBackground): MochiColorScheme {
    val base = cadenceColors(dark)
    if (!background.enabled) return base
    val paper = background.paper(dark)
    val onPaper = if (paper.luminance() < 0.42f) Color(0xFFF4ECEE) else base.onBackground
    return base.copy(
        background = paper,
        onBackground = onPaper,
        surface = lerp(base.surface, paper, if (dark) 0.34f else 0.18f),
        surfaceContainerLowest = background.shade(
            lerp(base.surfaceContainerLowest, paper, if (dark) 0.28f else 0.20f),
            dark,
        ),
        surfaceContainerLow = background.shade(
            lerp(base.surfaceContainerLow, paper, if (dark) 0.34f else 0.26f),
            dark,
        ),
        surfaceContainer = background.shade(
            lerp(base.surfaceContainer, paper, if (dark) 0.42f else 0.38f),
            dark,
        ),
        surfaceContainerHigh = background.shade(
            lerp(base.surfaceContainerHigh, paper, if (dark) 0.46f else 0.42f),
            dark,
        ),
        surfaceContainerHighest = background.shade(
            lerp(base.surfaceContainerHighest, paper, if (dark) 0.50f else 0.46f),
            dark,
        ),
    )
}

internal fun CadenceBackground.brush(dark: Boolean): Brush {
    val paper = paper(dark)
    val top = if (dark) lerp(paper, Color.Black, 0.18f) else lerp(paper, Color.White, 0.20f)
    val bottom = if (dark) lerp(paper, Color.Black, 0.36f) else lerp(paper, Color(0xFFB98E97), 0.22f)
    return Brush.verticalGradient(listOf(top, paper, bottom))
}
