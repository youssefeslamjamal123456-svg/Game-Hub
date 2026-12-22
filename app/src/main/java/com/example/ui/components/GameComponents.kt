package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AvatarStyle
import com.example.model.DiceSkin
import com.example.model.PlayerSeat
import com.example.ui.theme.CoralOrange
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.IndigoNight
import com.example.ui.theme.LalezarFamily
import com.example.ui.theme.LightBgEnd
import com.example.ui.theme.LightBgMid
import com.example.ui.theme.LightBgStart
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.WarmGold
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun AnimatedArcadeBackground(
    isDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "bg_orbs")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )
    val twinkle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(5500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "twinkle"
    )
    val stars = remember {
        List(22) {
            Triple(Random.nextFloat(), Random.nextFloat(), 2.5f + Random.nextFloat() * 4.5f)
        }
    }
    val bgBrush = if (isDark) {
        Brush.linearGradient(
            listOf(RoyalPlum, IndigoNight, Color(0xFF3E1075), Color(0xFF1F0A42))
        )
    } else {
        Brush.linearGradient(listOf(LightBgStart, LightBgMid, LightBgEnd))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                color = Color(0xFFA855F7).copy(alpha = if (isDark) 0.28f else 0.24f),
                radius = w * 0.56f,
                center = Offset(w * (0.88f - drift * 0.18f), h * (0.06f + drift * 0.12f))
            )
            drawCircle(
                color = NeonMagenta.copy(alpha = if (isDark) 0.18f else 0.20f),
                radius = w * 0.44f,
                center = Offset(w * (0.10f + drift * 0.18f), h * (0.86f - drift * 0.12f))
            )
            drawCircle(
                color = ElectricTeal.copy(alpha = if (isDark) 0.10f else 0.14f),
                radius = w * 0.30f,
                center = Offset(w * (0.45f + drift * 0.16f), h * 0.48f)
            )
            drawCircle(
                color = WarmGold.copy(alpha = if (isDark) 0.09f else 0.14f),
                radius = w * 0.22f,
                center = Offset(w * (0.18f + drift * 0.12f), h * (0.28f - drift * 0.08f))
            )
            stars.forEachIndexed { i, (sx, sy, sr) ->
                val pulse = 0.25f + 0.65f * ((sin(twinkle + i * 1.1f) + 1f) * 0.5f)
                drawCircle(
                    color = (if (isDark) Color(0xFFE9D5FF) else Color(0xFFA855F7)).copy(alpha = pulse * (if (isDark) 0.55f else 0.28f)),
                    radius = sr,
                    center = Offset(sx * w, sy * h)
                )
            }
        }
        content()
    }
}

@Composable
fun CartoonAvatar(
    avatar: AvatarStyle,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    isActive: Boolean = false
) {
    val hopScale by animateFloatAsState(
        targetValue = if (isActive) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.5f),
        label = "avatar_scale"
    )
    Canvas(modifier = modifier.size(size * hopScale)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f

        // Body
        drawOval(
            color = color,
            topLeft = Offset(w * 0.2f, h * 0.62f),
            size = Size(w * 0.6f, h * 0.36f)
        )

        // Headgear / Ears
        when (avatar) {
            AvatarStyle.CAT -> {
                val leftEar = Path().apply {
                    moveTo(w * 0.22f, h * 0.36f)
                    lineTo(w * 0.25f, h * 0.06f)
                    lineTo(w * 0.44f, h * 0.24f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(w * 0.78f, h * 0.36f)
                    lineTo(w * 0.75f, h * 0.06f)
                    lineTo(w * 0.56f, h * 0.24f)
                    close()
                }
                drawPath(leftEar, color)
                drawPath(rightEar, color)
            }
            AvatarStyle.BUNNY -> {
                drawOval(color, Offset(w * 0.28f, h * 0.02f), Size(w * 0.16f, h * 0.32f))
                drawOval(color, Offset(w * 0.56f, h * 0.02f), Size(w * 0.16f, h * 0.32f))
            }
            AvatarStyle.ROBOT -> {
                drawLine(color, Offset(cx, h * 0.26f), Offset(cx, h * 0.08f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                drawCircle(WarmGold, radius = w * 0.09f, center = Offset(cx, h * 0.08f))
            }
            AvatarStyle.CROWN -> {
                val crown = Path().apply {
                    moveTo(w * 0.22f, h * 0.28f)
                    lineTo(w * 0.22f, h * 0.07f)
                    lineTo(w * 0.38f, h * 0.18f)
                    lineTo(cx, h * 0.03f)
                    lineTo(w * 0.62f, h * 0.18f)
                    lineTo(w * 0.78f, h * 0.07f)
                    lineTo(w * 0.78f, h * 0.28f)
                    close()
                }
                drawPath(crown, WarmGold)
            }
            AvatarStyle.FOX -> {
                val left = Path().apply {
                    moveTo(w * 0.18f, h * 0.36f)
                    lineTo(w * 0.16f, h * 0.05f)
                    lineTo(w * 0.45f, h * 0.22f)
                    close()
                }
                val right = Path().apply {
                    moveTo(w * 0.82f, h * 0.36f)
                    lineTo(w * 0.84f, h * 0.05f)
                    lineTo(w * 0.55f, h * 0.22f)
                    close()
                }
                drawPath(left, color)
                drawPath(right, color)
            }
            AvatarStyle.STAR -> {
                drawCircle(WarmGold, radius = w * 0.13f, center = Offset(w * 0.25f, h * 0.18f))
                drawCircle(WarmGold, radius = w * 0.13f, center = Offset(w * 0.75f, h * 0.18f))
            }
            AvatarStyle.NINJA -> {
                // Headband tails
                drawLine(color, Offset(w * 0.76f, h * 0.31f), Offset(w * 0.94f, h * 0.22f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.76f, h * 0.34f), Offset(w * 0.92f, h * 0.38f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
            }
            AvatarStyle.ASTRONAUT -> {
                // Helmet dome
                drawCircle(
                    color = Color(0xCCFFFFFF),
                    radius = w * 0.39f,
                    center = Offset(cx, h * 0.43f),
                    style = Stroke(width = w * 0.07f)
                )
            }
        }

        // Head
        val faceColor = if (avatar == AvatarStyle.ROBOT) Color(0xFFCBD5E1) else Color(0xFFFFDCB5)
        drawCircle(
            color = faceColor,
            radius = w * 0.31f,
            center = Offset(cx, h * 0.44f)
        )
        drawCircle(
            color = Color(0x55000000),
            radius = w * 0.31f,
            center = Offset(cx, h * 0.44f),
            style = Stroke(width = w * 0.03f)
        )

        if (avatar == AvatarStyle.NINJA) {
            // Ninja hood mask covering head except eye slit
            drawCircle(
                color = Color(0xFF1E1B4B),
                radius = w * 0.31f,
                center = Offset(cx, h * 0.44f)
            )
            drawRoundRect(
                color = Color(0xFFFFDCB5),
                topLeft = Offset(w * 0.25f, h * 0.35f),
                size = Size(w * 0.50f, h * 0.15f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.19f, h * 0.27f),
                size = Size(w * 0.62f, h * 0.09f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
        } else if (avatar == AvatarStyle.ASTRONAUT) {
            // Visor
            drawRoundRect(
                color = Color(0xFF0F172A),
                topLeft = Offset(w * 0.24f, h * 0.33f),
                size = Size(w * 0.52f, h * 0.22f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
            )
        }

        // Eyes
        val eyeColor = if (avatar == AvatarStyle.ASTRONAUT) ElectricTeal else Color(0xFF1F1747)
        drawCircle(eyeColor, radius = w * 0.052f, center = Offset(w * 0.39f, h * 0.42f))
        drawCircle(eyeColor, radius = w * 0.052f, center = Offset(w * 0.61f, h * 0.42f))
        drawCircle(Color.White, radius = w * 0.018f, center = Offset(w * 0.405f, h * 0.405f))
        drawCircle(Color.White, radius = w * 0.018f, center = Offset(w * 0.625f, h * 0.405f))

        if (avatar != AvatarStyle.NINJA && avatar != AvatarStyle.ASTRONAUT) {
            // Cheeks
            drawCircle(NeonMagenta.copy(alpha = 0.45f), radius = w * 0.048f, center = Offset(w * 0.29f, h * 0.49f))
            drawCircle(NeonMagenta.copy(alpha = 0.45f), radius = w * 0.048f, center = Offset(w * 0.71f, h * 0.49f))

            // Smile
            val smile = Path().apply {
                moveTo(w * 0.39f, h * 0.54f)
                quadraticTo(cx, h * 0.64f, w * 0.61f, h * 0.54f)
            }
            drawPath(smile, Color(0xFF9B2C2C), style = Stroke(width = w * 0.045f, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun GraphicalDie(
    value: Int,
    skin: DiceSkin,
    isRolling: Boolean = false,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val spin by animateFloatAsState(
        targetValue = if (isRolling) 22f else 0f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 450f),
        label = "die_spin"
    )
    val bounceScale by animateFloatAsState(
        targetValue = if (isRolling) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.45f),
        label = "die_scale"
    )

    Canvas(modifier = modifier.size(size * bounceScale)) {
        val w = this.size.width
        val h = this.size.height
        val corner = w * 0.22f
        val v = value.coerceIn(1, 6)

        rotate(spin) {
            // Subtle neon glow for Neon Cyber skin
            if (skin == DiceSkin.NEON_CYBER) {
                drawRoundRect(
                    color = ElectricTeal.copy(alpha = 0.35f),
                    topLeft = Offset(-w * 0.03f, -h * 0.03f),
                    size = Size(w * 1.00f, h * 0.99f),
                    cornerRadius = CornerRadius(corner * 1.15f, corner * 1.15f)
                )
            }
            // Drop shadow
            drawRoundRect(
                color = Color(0x4D000000),
                topLeft = Offset(w * 0.06f, h * 0.11f),
                size = Size(w * 0.92f, h * 0.89f),
                cornerRadius = CornerRadius(corner, corner)
            )
            // 3D beveled lower lip
            drawRoundRect(
                color = skin.faceDark,
                topLeft = Offset(0f, h * 0.06f),
                size = Size(w * 0.94f, h * 0.90f),
                cornerRadius = CornerRadius(corner, corner)
            )
            // Main body gradient
            drawRoundRect(
                brush = Brush.linearGradient(listOf(skin.faceLight, skin.faceDark)),
                topLeft = Offset(0f, 0f),
                size = Size(w * 0.94f, h * 0.89f),
                cornerRadius = CornerRadius(corner, corner)
            )
            // Rim border
            drawRoundRect(
                color = skin.borderColor,
                topLeft = Offset(0f, 0f),
                size = Size(w * 0.94f, h * 0.89f),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = w * 0.06f)
            )
            // Glossy top-left sheen
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(w * 0.1f, h * 0.07f),
                size = Size(w * 0.72f, h * 0.20f),
                cornerRadius = CornerRadius(corner * 0.5f, corner * 0.5f)
            )

            // Pips
            val cx = w * 0.47f
            val cy = h * 0.445f
            val left = w * 0.26f
            val right = w * 0.68f
            val top = h * 0.24f
            val bottom = h * 0.65f
            val pipR = if (v == 1) w * 0.112f else w * 0.088f
            val effectivePipColor = if (v == 1 && skin == DiceSkin.CLASSIC) Color(0xFFE11D48) else skin.pipColor

            val pips = when (v) {
                1 -> listOf(Offset(cx, cy))
                2 -> listOf(Offset(left, top), Offset(right, bottom))
                3 -> listOf(Offset(left, top), Offset(cx, cy), Offset(right, bottom))
                4 -> listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
                5 -> listOf(Offset(left, top), Offset(right, top), Offset(cx, cy), Offset(left, bottom), Offset(right, bottom))
                else -> listOf(
                    Offset(left, top), Offset(right, top),
                    Offset(left, cy), Offset(right, cy),
                    Offset(left, bottom), Offset(right, bottom)
                )
            }
            pips.forEach { pt ->
                drawCircle(color = effectivePipColor, radius = pipR, center = pt)
                drawCircle(
                    color = Color.White.copy(alpha = 0.30f),
                    radius = pipR * 0.34f,
                    center = Offset(pt.x - pipR * 0.25f, pt.y - pipR * 0.25f)
                )
            }
        }
    }
}

@Composable
fun DiceMascotControlBar(
    message: String,
    activeSeat: PlayerSeat?,
    diceValues: List<Int>,
    diceSkin: DiceSkin,
    isRolling: Boolean,
    canRoll: Boolean,
    rollButtonText: String = "ارمي النرد",
    onRoll: () -> Unit,
    modifier: Modifier = Modifier,
    stacked: Boolean = false
) {
    val jumpOffset by animateFloatAsState(
        targetValue = if (isRolling) -14f else 0f,
        animationSpec = spring(dampingRatio = 0.35f, stiffness = 400f),
        label = "mascot_jump"
    )

    val mascotAndDice: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .size(if (stacked) 42.dp else 46.dp)
                    .offset(y = jumpOffset.dp)
            ) {
                val w = size.width
                val h = size.height
                drawOval(Color(0xFFD9531E), Offset(w * 0.14f, h * 0.86f), Size(w * 0.24f, h * 0.13f))
                drawOval(Color(0xFFD9531E), Offset(w * 0.62f, h * 0.86f), Size(w * 0.24f, h * 0.13f))
                drawOval(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFD98A), CoralOrange),
                        center = Offset(w * 0.4f, h * 0.4f)
                    ),
                    topLeft = Offset(w * 0.12f, h * 0.26f),
                    size = Size(w * 0.76f, h * 0.68f)
                )
                val hat = Path().apply {
                    moveTo(w * 0.32f, h * 0.30f)
                    lineTo(w * 0.50f, h * 0.04f)
                    lineTo(w * 0.68f, h * 0.30f)
                    close()
                }
                drawPath(hat, Color(0xFF7C3AED))
                drawCircle(WarmGold, radius = w * 0.06f, center = Offset(w * 0.5f, h * 0.05f))
                drawCircle(Color.White, radius = w * 0.105f, center = Offset(w * 0.37f, h * 0.53f))
                drawCircle(Color.White, radius = w * 0.105f, center = Offset(w * 0.63f, h * 0.53f))
                drawCircle(Color(0xFF222222), radius = w * 0.052f, center = Offset(w * 0.38f, h * 0.54f))
                drawCircle(Color(0xFF222222), radius = w * 0.052f, center = Offset(w * 0.64f, h * 0.54f))
                val mouth = Path().apply {
                    moveTo(w * 0.36f, h * 0.69f)
                    quadraticTo(w * 0.5f, h * 0.84f, w * 0.64f, h * 0.69f)
                    close()
                }
                drawPath(mouth, Color.White)
                drawPath(mouth, Color(0xFF7A2A0A), style = Stroke(width = 2f, join = StrokeJoin.Round))
            }

            diceValues.forEach { dVal ->
                GraphicalDie(
                    value = dVal,
                    skin = diceSkin,
                    isRolling = isRolling,
                    size = if (diceValues.size > 1) 36.dp else 44.dp
                )
            }
        }
    }

    val statusText: @Composable (Modifier) -> Unit = { mod ->
        Column(modifier = mod, horizontalAlignment = if (stacked) Alignment.CenterHorizontally else Alignment.Start) {
            if (activeSeat != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(activeSeat.color)
                            .border(1.5.dp, Color.White, CircleShape)
                    )
                    Text(
                        text = activeSeat.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = activeSeat.color
                    )
                }
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = if (stacked) TextAlign.Center else TextAlign.Start,
                maxLines = if (stacked) 3 else 2
            )
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        tonalElevation = 4.dp,
        border = androidx.compose.foundation.BorderStroke(
            1.5.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        )
    ) {
        if (stacked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                mascotAndDice()
                statusText(Modifier.fillMaxWidth())
                ArcadeLabelButton(
                    text = rollButtonText,
                    emoji = "🎲",
                    onClick = onRoll,
                    enabled = canRoll && !isRolling,
                    palette = ArcadeButtonPalette.GOLD,
                    fontSize = 18.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("roll_dice_button"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                mascotAndDice()
                statusText(Modifier.weight(1f))
                ArcadeLabelButton(
                    text = rollButtonText,
                    emoji = "🎲",
                    onClick = onRoll,
                    enabled = canRoll && !isRolling,
                    palette = ArcadeButtonPalette.GOLD,
                    fontSize = 16.sp,
                    modifier = Modifier.testTag("roll_dice_button"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
fun GameTopBar(
    title: String,
    rulesText: String,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleOrientation: (() -> Unit)? = null,
    compact: Boolean = false
) {
    var showRules by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        if (compact) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ArcadeCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        onClick = onBack,
                        palette = ArcadeButtonPalette.PURPLE,
                        visualSize = 34.dp,
                        modifier = Modifier.testTag("game_back_button")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                        if (onToggleOrientation != null) {
                            ArcadeCircleIconButton(
                                icon = Icons.Default.ScreenRotation,
                                contentDescription = "تدوير الشاشة",
                                onClick = onToggleOrientation,
                                palette = ArcadeButtonPalette.CYAN,
                                visualSize = 34.dp,
                                modifier = Modifier.testTag("rotate_screen_button")
                            )
                        }
                        ArcadeCircleIconButton(
                            icon = Icons.Outlined.Info,
                            contentDescription = "شرح اللعبة",
                            onClick = { showRules = true },
                            palette = ArcadeButtonPalette.GOLD,
                            visualSize = 34.dp,
                            modifier = Modifier.testTag("game_rules_button")
                        )
                        ArcadeCircleIconButton(
                            icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isMuted) "تشغيل الصوت" else "كتم الصوت",
                            onClick = onToggleMute,
                            palette = if (isMuted) ArcadeButtonPalette.CORAL else ArcadeButtonPalette.EMERALD,
                            visualSize = 34.dp,
                            modifier = Modifier.testTag("sound_toggle_button")
                        )
                    }
                }
                Text(
                    text = title,
                    fontFamily = LalezarFamily,
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ArcadeCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        onClick = onBack,
                        palette = ArcadeButtonPalette.PURPLE,
                        visualSize = 36.dp,
                        modifier = Modifier.testTag("game_back_button")
                    )
                    Text(
                        text = title,
                        fontFamily = LalezarFamily,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onToggleOrientation != null) {
                        ArcadeCircleIconButton(
                            icon = Icons.Default.ScreenRotation,
                            contentDescription = "تدوير الشاشة",
                            onClick = onToggleOrientation,
                            palette = ArcadeButtonPalette.CYAN,
                            visualSize = 36.dp,
                            modifier = Modifier.testTag("rotate_screen_button")
                        )
                    }
                    ArcadeCircleIconButton(
                        icon = Icons.Outlined.Info,
                        contentDescription = "شرح اللعبة",
                        onClick = { showRules = true },
                        palette = ArcadeButtonPalette.GOLD,
                        visualSize = 36.dp,
                        modifier = Modifier.testTag("game_rules_button")
                    )
                    ArcadeCircleIconButton(
                        icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "تشغيل الصوت" else "كتم الصوت",
                        onClick = onToggleMute,
                        palette = if (isMuted) ArcadeButtonPalette.CORAL else ArcadeButtonPalette.EMERALD,
                        visualSize = 36.dp,
                        modifier = Modifier.testTag("sound_toggle_button")
                    )
                }
            }
        }
    }

    if (showRules) {
        AlertDialog(
            onDismissRequest = { showRules = false },
            title = {
                Text(text = title, fontFamily = LalezarFamily, fontSize = 24.sp)
            },
            text = {
                Text(text = rulesText, style = MaterialTheme.typography.bodyLarge)
            },
            confirmButton = {
                TextButton(onClick = { showRules = false }) {
                    Text("فهمت")
                }
            }
        )
    }
}

private data class ConfettiBit(
    val xFrac: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val phase: Float
)

@Composable
fun VictoryOverlay(
    winnerTitle: String,
    subtitle: String = "",
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val confetti = remember {
        val colors = listOf(NeonMagenta, ElectricTeal, WarmGold, CoralOrange, Color(0xFF7C3AED))
        List(48) {
            ConfettiBit(
                xFrac = Random.nextFloat(),
                speed = 0.5f + Random.nextFloat() * 0.9f,
                size = 8f + Random.nextFloat() * 10f,
                color = colors[it % colors.size],
                phase = Random.nextFloat() * 6.28f
            )
        }
    }
    val inf = rememberInfiniteTransition(label = "confetti")
    val progress by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "fall"
    )
    var showCard by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(80)
        showCard = true
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xCC0D0824)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            confetti.forEach { bit ->
                val y = ((progress * bit.speed + bit.phase) % 1.15f) * size.height
                val x = bit.xFrac * size.width + sin(progress * 6.28f + bit.phase) * 22f
                drawRoundRect(
                    color = bit.color,
                    topLeft = Offset(x, y),
                    size = Size(bit.size, bit.size * 1.4f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }
        AnimatedVisibility(
            visible = showCard,
            enter = fadeIn() + scaleIn(initialScale = 0.78f)
        ) {
            Surface(
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(2.dp, WarmGold.copy(alpha = 0.7f)),
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "🏆", fontSize = 52.sp)
                    Text(
                        text = winnerTitle,
                        fontFamily = LalezarFamily,
                        fontSize = 28.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ArcadeLabelButton(
                            text = "القائمة",
                            emoji = "🏠",
                            onClick = onExit,
                            palette = ArcadeButtonPalette.CORAL,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("victory_exit_button"),
                            fontSize = 17.sp
                        )
                        ArcadeLabelButton(
                            text = "العب تاني",
                            emoji = "🔁",
                            onClick = onPlayAgain,
                            palette = ArcadeButtonPalette.EMERALD,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("victory_replay_button"),
                            fontSize = 17.sp
                        )
                    }
                }
            }
        }
    }
}
