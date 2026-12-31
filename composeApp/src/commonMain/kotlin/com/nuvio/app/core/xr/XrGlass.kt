package com.nuvio.app.core.xr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.app.core.ui.nuvio

/**
 * The glass look for panels that float in the user's room.
 *
 * Android XR has no backdrop blur: an app can't sample passthrough, the environment or the video
 * behind a panel. Clear glass would therefore put white text straight on whatever is behind it, such
 * as a sunlit window. This tint stays see-through but keeps white text readable on pure white, and
 * the depth comes from a lit rim and a sheen instead of blur.
 */
@Immutable
object XrGlass {
    /** Tint at the top edge, where light would fall through. */
    val TintTop = Color(0xFF262A36).copy(alpha = 0.83f)
    val TintBottom = Color(0xFF10121A).copy(alpha = 0.84f)

    /** For lists and forms, which hold more text and stay open for longer. */
    val DenseTintTop = Color(0xFF20232E).copy(alpha = 0.90f)
    val DenseTintBottom = Color(0xFF12141C).copy(alpha = 0.95f)

    /** The light on the upper part of the glass. */
    val Sheen = Color.White.copy(alpha = 0.06f)

    val ContentColor = Color(0xFFF4F6FA)
    val SecondaryContentColor = Color(0xFFDADFEA)

    val RimTop = Color.White.copy(alpha = 0.42f)
    val RimBottom = Color.White.copy(alpha = 0.08f)

    val ButtonIdle = Color.White.copy(alpha = 0.10f)
    val ButtonHover = Color.White.copy(alpha = 0.24f)
    val ButtonPressed = Color.White.copy(alpha = 0.34f)

    val PanelRadius = 36.dp
    val MinTarget = 60.dp
    val TargetGap = 8.dp
}

@Composable
fun XrGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(XrGlass.PanelRadius),
    dense: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val tint = if (dense) {
        listOf(XrGlass.DenseTintTop, XrGlass.DenseTintBottom)
    } else {
        listOf(XrGlass.TintTop, XrGlass.TintBottom)
    }
    CompositionLocalProvider(LocalContentColor provides XrGlass.ContentColor) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(Brush.verticalGradient(tint))
                .background(
                    Brush.verticalGradient(
                        0f to XrGlass.Sheen,
                        0.5f to Color.Transparent,
                        1f to Color.Transparent,
                    ),
                )
                .border(
                    BorderStroke(1.5.dp, Brush.verticalGradient(listOf(XrGlass.RimTop, XrGlass.RimBottom))),
                    shape,
                ),
            content = content,
        )
    }
}

/**
 * A round control. The system draws its own highlight for eye tracking and hides hover from the app,
 * so [XrGlass.ButtonHover] only shows for hand rays, controllers and mice.
 */
@Composable
fun XrGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = XrGlass.MinTarget,
    iconSize: Dp = 30.dp,
    selected: Boolean = false,
    prominent: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = xrGlassControlColors(selected = selected, prominent = prominent)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .xrGlassControl(CircleShape, colors, interaction)
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(color = colors.content),
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(iconSize))
    }
}

/** A pill with a label, for choices and for controls whose icon alone would be a guess. */
@Composable
fun XrGlassChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    contentDescription: String? = null,
    selected: Boolean = false,
) {
    val colors = xrGlassControlColors(selected = selected, prominent = false)
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(XrGlass.MinTarget / 2)
    Row(
        modifier = modifier
            .heightIn(min = XrGlass.MinTarget)
            .widthIn(min = 72.dp)
            .xrGlassControl(shape, colors, interaction)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.content),
                role = Role.Button,
                onClick = onClick,
            )
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(26.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 22.sp),
            fontWeight = FontWeight.SemiBold,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** An icon with its name underneath, for controls that are used too rarely to be recognised. */
@Composable
fun XrGlassTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val colors = xrGlassControlColors(selected = selected, prominent = false)
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .width(112.dp)
            .height(100.dp)
            .xrGlassControl(RoundedCornerShape(24.dp), colors, interaction)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.content),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(30.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, lineHeight = 18.sp),
            fontWeight = FontWeight.Medium,
            color = colors.content,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class XrGlassControlColors(val container: Color, val content: Color)

@Composable
private fun xrGlassControlColors(selected: Boolean, prominent: Boolean): XrGlassControlColors {
    val colors = MaterialTheme.nuvio.colors
    return if (selected || prominent) {
        XrGlassControlColors(container = colors.accent, content = colors.onAccent)
    } else {
        XrGlassControlColors(container = XrGlass.ButtonIdle, content = XrGlass.ContentColor)
    }
}

@Composable
private fun Modifier.xrGlassControl(
    shape: Shape,
    colors: XrGlassControlColors,
    interaction: MutableInteractionSource,
): Modifier {
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val overlay = when {
        pressed -> XrGlass.ButtonPressed
        hovered || focused -> XrGlass.ButtonHover
        else -> Color.Transparent
    }
    return clip(shape)
        .background(colors.container)
        .background(overlay)
        .then(
            if (hovered || focused) Modifier.border(2.dp, Color.White.copy(alpha = 0.75f), shape) else Modifier,
        )
}

/** A row of a list that is on glass itself or on artwork. It lights up under a hand ray, a controller or a mouse. */
@Composable
internal fun Modifier.xrGlassCard(shape: Shape, interaction: MutableInteractionSource, outlined: Boolean = false): Modifier {
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val lit = hovered || focused
    val rim = when {
        outlined -> SolidColor(MaterialTheme.nuvio.colors.accent)
        lit -> SolidColor(Color.White.copy(alpha = 0.75f))
        else -> Brush.verticalGradient(listOf(XrGlass.RimTop, XrGlass.RimBottom))
    }
    return background(Brush.verticalGradient(listOf(XrGlass.TintTop, XrGlass.TintBottom)))
        .background(if (lit) XrGlass.ButtonIdle else Color.Transparent)
        .border(1.5.dp, rim, shape)
}
