package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MascotMood
import com.example.model.MascotReaction
import com.example.ui.theme.CaloriaCard
import com.example.ui.theme.CaloriaGreen
import com.example.ui.theme.CaloriaGreenBorder
import com.example.ui.theme.CaloriaGreenDark
import com.example.ui.theme.CaloriaInk
import com.example.ui.theme.CaloriaMuted
import com.example.ui.theme.CaloriaWhiteBg
import com.example.ui.theme.HeatmapRed
import com.example.ui.theme.HeatmapYellow
import kotlinx.coroutines.delay

@Composable
fun MrCaloriasMascotBanner(
    reaction: MascotReaction,
    onPokeMascot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "caloria_assistant_loop")
    val floatOffsetY by infiniteTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    var bounceActive by remember { mutableStateOf(false) }
    LaunchedEffect(reaction.pulseKey) {
        if (reaction.pulseKey > 0) {
            bounceActive = true
            delay(220)
            bounceActive = false
        }
    }
    val reactionScale by animateFloatAsState(
        targetValue = if (bounceActive) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "reaction_bounce"
    )

    val (moodColor, moodBadgeLabel, moodIcon) = when (reaction.mood) {
        MascotMood.VICTORY -> Triple(CaloriaGreen, "En equilibrio", Icons.Filled.CheckCircle)
        MascotMood.LOW_PROTEIN -> Triple(HeatmapYellow, "Suma proteína", Icons.Filled.Bolt)
        MascotMood.CALORIE_OVERLOAD -> Triple(HeatmapRed, "Ajuste sugerido", Icons.Filled.Warning)
        MascotMood.NEUTRAL -> Triple(CaloriaGreen, "Tu guía diaria", Icons.Filled.Spa)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // CalorIA Green Apple Assistant Avatar
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(86.dp)
                .offset(y = floatOffsetY.dp)
                .scale(reactionScale)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Tocar a CalorIA para ver otra recomendación",
                    onClick = onPokeMascot
                )
                .testTag("mascot_character")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = (size.minDimension / 2f) * glowPulse
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CaloriaGreen.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = radius
                    )
                )
            }

            Surface(
                shape = CircleShape,
                color = CaloriaWhiteBg,
                border = BorderStroke(2.dp, CaloriaGreenBorder),
                shadowElevation = 3.dp,
                modifier = Modifier.size(76.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.caloria_apple_icon),
                    contentDescription = "Asistente nutricional CalorIA",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = moodColor,
                border = BorderStroke(2.dp, CaloriaWhiteBg),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = moodIcon,
                        contentDescription = moodBadgeLabel,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Crisp White Card with Green Border
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomEnd = 20.dp,
                bottomStart = 6.dp
            ),
            color = CaloriaCard,
            border = BorderStroke(1.6.dp, CaloriaGreenBorder),
            shadowElevation = 2.dp,
            modifier = Modifier
                .weight(1f)
                .testTag("mascot_speech_bubble")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Asistente CalorIA",
                        style = MaterialTheme.typography.labelMedium,
                        color = CaloriaGreenDark,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = moodColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, moodColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = moodBadgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = moodColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                AnimatedContent(
                    targetState = reaction.message,
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(140))
                    },
                    label = "speech_bubble_text"
                ) { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CaloriaInk
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Toca la manzana para recibir otra sugerencia",
                    style = MaterialTheme.typography.labelSmall,
                    color = CaloriaMuted
                )
            }
        }
    }
}
