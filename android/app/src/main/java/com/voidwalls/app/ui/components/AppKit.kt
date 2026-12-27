package com.voidwalls.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voidwalls.app.engine.Fx
import com.voidwalls.app.engine.TransferProgressState
import com.voidwalls.app.ui.theme.LocalVoidColorway
import java.util.Locale

/** Sound + haptics for any composable. No-op in previews. */
val LocalFeedback = staticCompositionLocalOf<(Fx) -> Unit> { {} }

/** Glass panel colours shared by every floating surface. */
object Glass {
    val Fill = Color(0xE00C0D15)
    val FillStrong = Color(0xF20A0B12)
    val Stroke = Color(0x1FFFFFFF)
    val Highlight = Color(0x14FFFFFF)
}

fun Modifier.glass(shape: Shape, strong: Boolean = false): Modifier = this
    .clip(shape)
    .background(if (strong) Glass.FillStrong else Glass.Fill)
    .background(Brush.verticalGradient(listOf(Glass.Highlight, Color.Transparent)))
    .border(0.75.dp, Glass.Stroke, shape)

/**
 * The app-wide press behaviour: spring squash on touch, sound + haptic on release,
 * optional long-press. Replaces the Material ripple, which reads as "web".
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.pressable(
    fx: Fx? = Fx.TAP,
    pressedScale: Float = 0.94f,
    enabled: Boolean = true,
    role: Role = Role.Button,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val feedback = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .combinedClickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = role,
            onLongClick = onLongClick?.let { lc ->
                {
                    feedback(Fx.PEEK)
                    lc()
                }
            },
            onClick = {
                fx?.let(feedback)
                onClick()
            },
        )
}

/** Circular glass icon button, 44dp touch target. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    active: Boolean = false,
    size: Dp = 44.dp,
    fx: Fx? = Fx.TAP,
    badge: Boolean = false,
    onClick: () -> Unit,
) {
    val accent = LocalVoidColorway.current.accent
    Box(
        modifier = modifier
            .size(size)
            .pressable(fx = fx, pressedScale = 0.88f, onClick = onClick)
            .glass(CircleShape)
            .then(if (active) Modifier.background(accent.copy(alpha = 0.18f)) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) accent else tint,
            modifier = Modifier.size(size * 0.45f),
        )
        if (badge) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = size * 0.2f, end = size * 0.2f)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
        }
    }
}

/** Pill chip used for filters, formats and sizes. */
@Composable
fun VoidChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .pressable(fx = Fx.TAP, pressedScale = 0.92f, onClick = onClick)
            .clip(shape)
            .background(if (selected) accent else Color(0xFF12131C))
            .border(0.75.dp, if (selected) accent else Glass.Stroke, shape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                letterSpacing = 0.1.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = if (selected) Color.Black else Color.White.copy(alpha = 0.78f),
            maxLines = 1,
        )
    }
}

/**
 * The VOID//WALLS mark, drawn live so it follows the active colourway:
 * a black void drifting across a glowing disc, leaving a crescent, plus one spark.
 */
@Composable
fun VoidLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    accent: Color = LocalVoidColorway.current.accent,
    voidColor: Color = Color.Black,
    reveal: Float = 1f,
) {
    val second = lerp(accent, Color(0xFF7C5CFF), 0.55f)
    val third = Color(0xFFFF2BD6)
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension / 48f // 48-unit design grid (disc r=24 in the 108 icon)
        val c = Offset(this.size.width / 2, this.size.height / 2)
        // Soft halo
        drawCircle(
            brush = Brush.radialGradient(
                listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                center = c + Offset(2f * s, 2f * s),
                radius = 30f * s,
            ),
            radius = 30f * s,
            center = c + Offset(2f * s, 2f * s),
        )
        // Disc
        drawCircle(
            brush = Brush.linearGradient(
                listOf(third, second, accent),
                start = c + Offset(-20f * s, 20f * s),
                end = c + Offset(22f * s, -16f * s),
            ),
            radius = 20f * s,
            center = c,
        )
        // Void (drifts from concentric to offset as reveal goes 0 → 1)
        val shift = 2.6f * s * reveal
        drawCircle(
            color = voidColor,
            radius = 16.4f * s,
            center = c + Offset(-shift, -shift),
        )
        // Spark
        val sp = c + Offset(16.8f * s, -18f * s)
        val r = 4.6f * s * reveal
        if (r > 0.1f) {
            val k = r * 0.16f
            val path = Path().apply {
                moveTo(sp.x, sp.y - r)
                quadraticTo(sp.x + k, sp.y - k, sp.x + r, sp.y)
                quadraticTo(sp.x + k, sp.y + k, sp.x, sp.y + r)
                quadraticTo(sp.x - k, sp.y + k, sp.x - r, sp.y)
                quadraticTo(sp.x - k, sp.y - k, sp.x, sp.y - r)
                close()
            }
            drawPath(path, Color.White)
        }
    }
}

/** Native sheet header: grabber, large title, plain-language subtitle, round close. */
@Composable
fun SheetHeader(
    title: String,
    subtitle: String?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 2.dp, bottom = 12.dp)
                .size(width = 38.dp, height = 4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f)),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, letterSpacing = (-0.6).sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = Color.White.copy(alpha = 0.5f),
                        maxLines = 2,
                    )
                }
            }
            actions()
            GlassIconButton(
                icon = Icons.Default.Close,
                contentDescription = "Close",
                size = 40.dp,
                fx = null,
                onClick = onClose,
            )
        }
    }
}

/** LDSG-inspired linear progress strip with byte telemetry + smooth bar animation. */
@Composable
fun VoidProgressIndicator(
    progress: TransferProgressState,
    modifier: Modifier = Modifier,
) {
    val accent = LocalVoidColorway.current.accent
    val pct = progress.percent
    val mbText = when {
        progress.totalBytes > 0L -> String.format(
            Locale.US,
            "%.1f / %.1f MB · %d%%",
            progress.receivedBytes / 1_048_576f,
            progress.totalBytes / 1_048_576f,
            ((pct ?: 0f) * 100f).toInt().coerceIn(0, 100),
        )
        progress.receivedBytes > 0L -> String.format(
            Locale.US,
            "%.1f MB",
            progress.receivedBytes / 1_048_576f,
        )
        else -> "WORKING"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(14.dp), strong = true)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = progress.stage,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = mbText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
            )
        }
        if (pct != null) {
            val animated by animateFloatAsState(
                targetValue = pct.coerceIn(0f, 1f),
                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
                label = "transferProgress",
            )
            LinearProgressIndicator(
                progress = { animated },
                color = accent,
                trackColor = Color.White.copy(alpha = 0.12f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
            )
        } else {
            LinearProgressIndicator(
                color = accent,
                trackColor = Color.White.copy(alpha = 0.12f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
            )
        }
    }
}

/** Collapsible LDSG Bottom Control Sheet with drag grabber and persistent actions slot. */
@Composable
fun VoidBottomControlSheet(
    sheetTitle: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    progress: TransferProgressState? = null,
    footerActions: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val accent = LocalVoidColorway.current.accent
    val feedback = LocalFeedback.current
    val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(sheetShape)
            .background(Glass.FillStrong)
            .border(0.75.dp, Glass.Stroke, sheetShape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { dy ->
                        if (dy > 14f && expanded) {
                            feedback(Fx.DETENT)
                            onExpandedChange(false)
                        } else if (dy < -14f && !expanded) {
                            feedback(Fx.DETENT)
                            onExpandedChange(true)
                        }
                    },
                )
                .clickable {
                    feedback(Fx.TAP)
                    onExpandedChange(!expanded)
                }
                .padding(bottom = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.28f)),
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sheetTitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                    color = accent,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (expanded) "HIDE CONTROLS" else "SHOW CONTROLS",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = Color.White.copy(alpha = 0.6f),
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                        contentDescription = if (expanded) "Collapse controls" else "Expand controls",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(),
            exit = shrinkVertically(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        }

        if (progress != null) {
            VoidProgressIndicator(progress = progress)
        }

        footerActions()
    }
}


