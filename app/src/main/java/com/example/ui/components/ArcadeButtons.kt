package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LalezarFamily

enum class ArcadeButtonPalette(
    val topColor: Color,
    val bottomColor: Color,
    val lipColor: Color,
    val borderColor: Color,
    val contentColor: Color = Color.White
) {
    PURPLE(
        topColor = Color(0xFFA855F7),
        bottomColor = Color(0xFF7C3AED),
        lipColor = Color(0xFF4C1D95),
        borderColor = Color(0xFFD8B4FE)
    ),
    EMERALD(
        topColor = Color(0xFF34D399),
        bottomColor = Color(0xFF059669),
        lipColor = Color(0xFF065F46),
        borderColor = Color(0xFFA7F3D0)
    ),
    GOLD(
        topColor = Color(0xFFFDE047),
        bottomColor = Color(0xFFF59E0B),
        lipColor = Color(0xFFB45309),
        borderColor = Color(0xFFFEF08A),
        contentColor = Color(0xFF3B1D00)
    ),
    CYAN(
        topColor = Color(0xFF38BDF8),
        bottomColor = Color(0xFF0284C7),
        lipColor = Color(0xFF075985),
        borderColor = Color(0xFFBAE6FD)
    ),
    PINK(
        topColor = Color(0xFFF472B6),
        bottomColor = Color(0xFFDB2777),
        lipColor = Color(0xFF831843),
        borderColor = Color(0xFFFBCFE8)
    ),
    CORAL(
        topColor = Color(0xFFFB923C),
        bottomColor = Color(0xFFEA580C),
        lipColor = Color(0xFF9A3412),
        borderColor = Color(0xFFFED7AA)
    ),
    CRIMSON(
        topColor = Color(0xFFF87171),
        bottomColor = Color(0xFFDC2626),
        lipColor = Color(0xFF7F1D1D),
        borderColor = Color(0xFFFECACA)
    ),
    SLATE(
        topColor = Color(0xFF64748B),
        bottomColor = Color(0xFF475569),
        lipColor = Color(0xFF1E293B),
        borderColor = Color(0xFF94A3B8)
    )
}

@Composable
fun ArcadeButton(
    onClick: () -> Unit,
    palette: ArcadeButtonPalette = ArcadeButtonPalette.PURPLE,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 16.dp,
    lipHeight: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "arcade_btn_scale"
    )
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && enabled) lipHeight * 0.75f else 0.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 650f),
        label = "arcade_btn_offset"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val effectivePalette = if (enabled) palette else ArcadeButtonPalette.SLATE

    Box(
        propagateMinConstraints = true,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .scale(scale)
            .alpha(if (enabled) 1f else 0.55f)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        // Bottom 3D lip shadow layer
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = lipHeight)
                .clip(shape)
                .background(effectivePalette.lipColor)
        )
        // Top glossy face
        Box(
            modifier = Modifier
                .padding(bottom = lipHeight)
                .offset(y = pressOffset)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(effectivePalette.topColor, effectivePalette.bottomColor)
                    )
                )
                .border(1.5.dp, effectivePalette.borderColor.copy(alpha = 0.75f), shape)
        ) {
            // Subtle glossy top highlight strip
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(0.95f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(cornerRadius))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.30f), Color.Transparent)
                            )
                        )
                )
            }
            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

@Composable
fun ArcadeLabelButton(
    text: String,
    onClick: () -> Unit,
    palette: ArcadeButtonPalette = ArcadeButtonPalette.PURPLE,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    emoji: String? = null,
    fontSize: TextUnit = 16.sp,
    useDisplayFont: Boolean = true,
    cornerRadius: Dp = 15.dp,
    lipHeight: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
) {
    ArcadeButton(
        onClick = onClick,
        palette = palette,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = cornerRadius,
        lipHeight = lipHeight,
        contentPadding = contentPadding
    ) {
        val textColor = if (enabled) palette.contentColor else Color.White
        if (emoji != null) {
            Text(text = emoji, fontSize = fontSize)
            Spacer(Modifier.width(5.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            color = textColor,
            fontFamily = if (useDisplayFont) LalezarFamily else null,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ArcadeCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    palette: ArcadeButtonPalette = ArcadeButtonPalette.PURPLE,
    modifier: Modifier = Modifier,
    visualSize: Dp = 40.dp
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 600f),
        label = "circle_btn_scale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .scale(scale)
            .clickable(
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // 3D bottom lip
        Box(
            modifier = Modifier
                .size(visualSize)
                .offset(y = 3.dp)
                .clip(CircleShape)
                .background(palette.lipColor)
        )
        // Main glossy circle
        Box(
            modifier = Modifier
                .size(visualSize)
                .offset(y = if (pressed) 2.dp else 0.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(listOf(palette.topColor, palette.bottomColor))
                )
                .border(1.5.dp, palette.borderColor.copy(alpha = 0.8f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = palette.contentColor,
                modifier = Modifier.size(visualSize * 0.54f)
            )
        }
    }
}

fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
fun LockScreenOrientation(orientation: Int) {
    val context = LocalContext.current
    DisposableEffect(orientation) {
        val activity = context.findActivity()
        val original = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = orientation
        onDispose {
            activity?.requestedOrientation = original
        }
    }
}

fun Activity.toggleLandscapePortrait(isCurrentlyLandscape: Boolean) {
    requestedOrientation = if (isCurrentlyLandscape) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
    } else {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }
}
