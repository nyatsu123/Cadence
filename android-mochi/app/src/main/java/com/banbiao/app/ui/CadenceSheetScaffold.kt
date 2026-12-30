package com.banbiao.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import ui.feice.mochi.basic.MochiSheetContent
import ui.feice.mochi.basic.MochiSheetHeader
import ui.feice.mochi.effect.mask.mochiScrollEdgeBlur
import ui.feice.mochi.theme.MochiTheme

/**
 * Keyboard height published by the root of the app, in pixels.
 *
 * The root consumes the IME inset so that sheet and page geometry never change
 * when the keyboard opens. The measured height is still published here so sheet
 * content can reserve scroll room and a low field can be scrolled above the keyboard.
 */
internal val LocalImeBottomPx = staticCompositionLocalOf<State<Int>> { mutableIntStateOf(0) }

/**
 * Sheet title sits directly over the body. Its translucent gradient and the
 * body's top-edge blur are always present; they do not wait for a scroll.
 */
@Composable
internal fun CadenceSheetScaffold(
    title: String,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MochiTheme.colorScheme
    val imeBottom = LocalImeBottomPx.current

    Box(Modifier.fillMaxWidth()) {
        MochiSheetContent(
            Modifier.mochiScrollEdgeBlur(68.dp) { 1.35f },
        ) {
            Spacer(Modifier.height(68.dp))
            content()
            // Reserved scroll room only: with the keyboard closed this is zero,
            // and the visible geometry is never compressed. The height is read in
            // the layout phase, so the keyboard animation costs a relayout, never
            // a recomposition of this sheet.
            Spacer(
                Modifier.layout { measurable, constraints ->
                    val height = imeBottom.value
                    if (height <= 0) {
                        layout(0, 0) {}
                    } else {
                        val placeable = measurable.measure(
                            Constraints(minHeight = height, maxHeight = height),
                        )
                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                    }
                },
            )
        }

        MochiSheetHeader(
            title = title,
            navigationIcon = navigationIcon,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to scheme.surface.copy(alpha = 0.68f),
                        0.52f to scheme.surface.copy(alpha = 0.42f),
                        1f to Color.Transparent,
                    ),
                )
                .padding(bottom = 12.dp),
            actions = actions,
        )
    }
}
