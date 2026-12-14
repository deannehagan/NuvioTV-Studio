package com.nuvio.tv.ui.screens.player

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput

/** How much of the video an overlay darkens. */
internal enum class PlayerOverlayScrim {
    /** Whole screen, for overlays that need to be read on their own. */
    FULL,

    /** A soft gradient behind bottom content; the upper part of the picture stays clear. */
    BOTTOM,

    /** Nothing: the content brings its own panel, such as [PlayerSideDrawer]. */
    NONE
}

/** Translucent panel on the end edge, so the picture stays visible beside it. */
@Composable
internal fun BoxScope.PlayerSideDrawer(
    width: Dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .width(width)
            .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(horizontal = 20.dp, vertical = 24.dp),
        content = content
    )
}

@Composable
internal fun PlayerOverlayScaffold(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    captureKeys: Boolean = true,
    dismissOnCenter: Boolean = false,
    dismissOnBackgroundClick: Boolean = false,
    overlayTint: Color = Color.Black.copy(alpha = 0.34f),
    scrim: PlayerOverlayScrim = PlayerOverlayScrim.FULL,
    contentPadding: PaddingValues = PaddingValues(),
    topEndContent: (@Composable () -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(250)),
        exit = fadeOut(animationSpec = tween(200)),
        modifier = modifier
    ) {
        val focusRequester = remember { FocusRequester() }

        LaunchedEffect(visible, captureKeys) {
            if (visible && captureKeys) {
                runCatching { focusRequester.requestFocus() }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (dismissOnBackgroundClick) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(onTap = { onDismiss() })
                        }
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (captureKeys) {
                        Modifier
                            .focusRequester(focusRequester)
                            .onKeyEvent { event ->
                                if (event.nativeKeyEvent.action != KeyEvent.ACTION_DOWN) {
                                    return@onKeyEvent false
                                }
                                when (event.nativeKeyEvent.keyCode) {
                                    KeyEvent.KEYCODE_BACK,
                                    KeyEvent.KEYCODE_ESCAPE -> {
                                        onDismiss()
                                        true
                                    }

                                    KeyEvent.KEYCODE_DPAD_CENTER,
                                    KeyEvent.KEYCODE_ENTER,
                                    KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                        if (dismissOnCenter) {
                                            onDismiss()
                                            true
                                        } else {
                                            false
                                        }
                                    }

                                    else -> false
                                }
                            }
                            .focusable()
                    } else {
                        Modifier
                    }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        // The scrim is darkest behind the content, which sits at the start edge:
                        // the left in LTR, the right in RTL (drawing is not mirrored automatically).
                        val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                        val horizontalGradient = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.88f),
                                Color.Transparent
                            ),
                            startX = if (rtl) size.width else 0f,
                            endX = if (rtl) 0f else size.width
                        )
                        val verticalGradient = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Black.copy(alpha = 0.6f),
                                0.3f to Color.Black.copy(alpha = 0.4f),
                                0.6f to Color.Black.copy(alpha = 0.2f),
                                1f to Color.Transparent
                            )
                        )
                        val bottomGradient = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Transparent,
                                0.35f to Color.Transparent,
                                0.65f to Color.Black.copy(alpha = 0.5f),
                                1f to Color.Black.copy(alpha = 0.85f)
                            )
                        )
                        onDrawBehind {
                            when (scrim) {
                                PlayerOverlayScrim.FULL -> {
                                    drawRect(brush = horizontalGradient)
                                    if (overlayTint.alpha > 0f) {
                                        drawRect(color = overlayTint)
                                    }
                                    drawRect(brush = verticalGradient)
                                }

                                PlayerOverlayScrim.BOTTOM -> drawRect(brush = bottomGradient)
                                PlayerOverlayScrim.NONE -> Unit
                            }
                        }
                    }
                    .padding(contentPadding)
            ) {
                if (topEndContent != null) {
                    Box(modifier = Modifier.align(Alignment.TopEnd)) {
                        topEndContent()
                    }
                }
                content()
            }
        }
    }
}
