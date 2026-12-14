package com.nuvio.tv.ui.screens.player

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text

/** How much of the video an overlay darkens. */
internal enum class PlayerOverlayScrim {
    /** Whole screen, for overlays that need to be read on their own. */
    FULL,

    /** A soft gradient behind bottom content; the upper part of the picture stays clear. */
    BOTTOM,

    /** Nothing: the content brings its own panel, such as [PlayerFloatingPanel]. */
    NONE
}

/**
 * Lets an open panel step back out of a sub-view before Back closes the whole overlay. The player
 * handles Back itself, ahead of any nested BackHandler, so it has to ask.
 */
internal class PlayerPanelBack {
    var onBack: (() -> Boolean)? = null
}

/** Translucent card floating above the end of the control bar, so the picture stays visible. */
@Composable
internal fun BoxScope.PlayerFloatingPanel(
    width: Dp,
    height: Dp? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 36.dp, bottom = 112.dp)
            .width(width)
            .then(if (height != null) Modifier.height(height) else Modifier.heightIn(max = PlayerPanelMaxHeight))
            .clip(shape)
            .background(PlayerPanelColor)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        content = content
    )
}

internal val PlayerPanelMaxHeight = 320.dp
private val PlayerPanelColor = Color(0xFF1B1920).copy(alpha = 0.86f)

/** Capitals title over a hairline; [showBack] marks a sub-view. */
@Composable
internal fun PlayerPanelHeader(title: String, showBack: Boolean = false) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 8.dp)
        ) {
            if (showBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.padding(end = 4.dp).size(16.dp)
                )
            }
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        PlayerPanelDivider()
    }
}

@Composable
internal fun PlayerPanelDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.12f))
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun playerPanelCardColors(selected: Boolean) = CardDefaults.colors(
    containerColor = if (selected) Color.White.copy(alpha = 0.10f) else Color.Transparent,
    focusedContainerColor = Color.White.copy(alpha = 0.20f)
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun playerPanelCardBorder(selected: Boolean = false) = CardDefaults.border(
    border = Border(
        border = BorderStroke(1.dp, if (selected) Color.White.copy(alpha = 0.18f) else Color.Transparent),
        shape = RoundedCornerShape(8.dp)
    ),
    focusedBorder = Border(
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.9f)),
        shape = RoundedCornerShape(8.dp)
    )
)

/** One menu line: a title, an optional dim second line, and a mark or chevron at the end. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun PlayerPanelRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: String? = null,
    showChevron: Boolean = true
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = playerPanelCardColors(selected = false),
        shape = CardDefaults.shape(RoundedCornerShape(8.dp)),
        border = playerPanelCardBorder(),
        scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.padding(end = 8.dp).size(16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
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
                        // Behind the pause screen's text, in the lower start corner.
                        val startShade = Brush.horizontalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent),
                            startX = if (rtl) size.width else 0f,
                            endX = if (rtl) size.width * 0.35f else size.width * 0.65f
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

                                PlayerOverlayScrim.BOTTOM -> {
                                    drawRect(brush = startShade)
                                    drawRect(brush = bottomGradient)
                                }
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
