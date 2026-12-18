package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.CoachHumorEngine
import com.example.model.HealthAdvice
import com.example.model.MealEntry
import com.example.ui.components.MrCaloriasMascotBanner
import com.example.util.MealPhotoCodec
import com.example.ui.theme.CaloriaBody
import com.example.ui.theme.CaloriaCard
import com.example.ui.theme.CaloriaGreen
import com.example.ui.theme.CaloriaGreenBorder
import com.example.ui.theme.CaloriaGreenBorderSoft
import com.example.ui.theme.CaloriaGreenBright
import com.example.ui.theme.CaloriaGreenContainer
import com.example.ui.theme.CaloriaGreenDark
import com.example.ui.theme.CaloriaGreenShimmer
import com.example.ui.theme.CaloriaInk
import com.example.ui.theme.CaloriaSurfaceTint
import com.example.ui.theme.CaloriaWhiteBg
import com.example.ui.theme.HeatmapRed
import com.example.ui.theme.HeatmapYellow
import com.example.viewmodel.AppDashboardState

@Composable
fun HoyScreen(
    dashboard: AppDashboardState,
    onPokeMascot: () -> Unit,
    onNextHealthTip: () -> Unit,
    onScanDishClick: () -> Unit,
    onManualAddClick: () -> Unit,
    onSyncStepsClick: () -> Unit,
    onDeleteMeal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val showFloatingScanButton by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 2 }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 86.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // Clean Brand Header with CalorIA logo & Today pill
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CaloriaWhiteBg,
                        border = BorderStroke(1.6.dp, CaloriaGreenBorder),
                        shadowElevation = 2.dp
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.caloria_logo_brand),
                            contentDescription = "CalorIA",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .height(36.dp)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Tu plato, tu salud inteligente.",
                        style = MaterialTheme.typography.labelLarge,
                        color = CaloriaGreenDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = CaloriaSurfaceTint,
                    border = BorderStroke(1.4.dp, CaloriaGreenBorder)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(CaloriaGreen)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = dashboard.todayKey,
                            style = MaterialTheme.typography.labelMedium,
                            color = CaloriaGreenDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // High-Conversion Hero Scan Card + Quick Manual Button
        item {
            HeroScanActionRow(
                onScanDishClick = onScanDishClick,
                onManualAddClick = onManualAddClick
            )
        }

        // Live Calories, Protein, Carbs, Saturated & Unsaturated Fats + Step Sync
        item {
            DailyProgressCard(
                todayCalories = dashboard.todayCalories,
                baseCalorieGoal = dashboard.baseCalorieGoal,
                bonusCalories = dashboard.todayBonusCalories,
                effectiveCalorieBudget = dashboard.effectiveCalorieBudget,
                todayProtein = dashboard.todayProtein,
                proteinGoal = dashboard.proteinGoal,
                todayCarbs = dashboard.todayCarbs,
                carbsGoal = dashboard.carbsGoal,
                todaySaturatedFat = dashboard.todaySaturatedFat,
                saturatedFatLimit = dashboard.saturatedFatLimit,
                todayUnsaturatedFat = dashboard.todayUnsaturatedFat,
                unsaturatedFatGoal = dashboard.unsaturatedFatGoal,
                todaySteps = dashboard.todaySteps,
                onSyncStepsClick = onSyncStepsClick
            )
        }

        // Warm CalorIA Smart Assistant Banner
        item {
            MrCaloriasMascotBanner(
                reaction = dashboard.mascotReaction,
                onPokeMascot = onPokeMascot
            )
        }

        // Editorial Health Advice Card
        item {
            HealthAdviceCard(
                advice = dashboard.dailyHealthAdvice,
                onNextTip = onNextHealthTip
            )
        }

        // Today's Meals Header
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Platos de hoy (${dashboard.todayMeals.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = CaloriaInk,
                    fontWeight = FontWeight.ExtraBold
                )
                if (dashboard.todayMeals.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CaloriaGreenContainer
                    ) {
                        Text(
                            text = "${dashboard.todayCalories} kcal · ${dashboard.todayProtein} g prot",
                            style = MaterialTheme.typography.labelMedium,
                            color = CaloriaGreenDark,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (dashboard.todayMeals.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CaloriaSurfaceTint,
                    border = BorderStroke(1.5.dp, CaloriaGreenBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = CaloriaGreenContainer,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Restaurant,
                                    contentDescription = null,
                                    tint = CaloriaGreenDark,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Comienza tu registro de hoy",
                            style = MaterialTheme.typography.titleMedium,
                            color = CaloriaInk,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Toca el botón verde para fotografiar tu comida o bebida y conocer al instante calorías, gramos, cm³, nutrientes y consejos de salud.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CaloriaBody,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onScanDishClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CaloriaGreen,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("empty_state_scan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Escanear mi primera comida",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        } else {
            items(dashboard.todayMeals, key = { it.id }) { meal ->
                MealEntryCard(
                    meal = meal,
                    onDelete = { onDeleteMeal(meal.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
        }

        // Persistent floating 3D green scan pill when user scrolls past the Hero Scan Card
        AnimatedVisibility(
            visible = showFloatingScanButton,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.88f, animationSpec = tween(220)),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.88f, animationSpec = tween(180)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 14.dp)
        ) {
            FloatingGreenScanPill(onClick = onScanDishClick)
        }
    }
}

@Composable
private fun HeroScanActionRow(
    onScanDishClick: () -> Unit,
    onManualAddClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hero_scan_motion")
    val shimmerShift by infiniteTransition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val heroShape = RoundedCornerShape(26.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Modern, Luminous, Marketing-Grade Green Hero Scan Card (pure crisp white typography)
        Surface(
            onClick = onScanDishClick,
            shape = heroShape,
            color = CaloriaGreen,
            border = BorderStroke(1.5.dp, CaloriaGreenDark.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 10.dp,
                    shape = heroShape,
                    ambientColor = CaloriaGreen,
                    spotColor = CaloriaGreenDark
                )
                .testTag("scan_dish_button")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                CaloriaGreenBright,
                                CaloriaGreen,
                                CaloriaGreenDark
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(950f, 650f)
                        )
                    )
            ) {
                // Soft ambient radial highlight + subtle animated sheen
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.90f, size.height * 0.14f),
                            radius = size.width * 0.55f
                        ),
                        center = Offset(size.width * 0.90f, size.height * 0.14f),
                        radius = size.width * 0.55f
                    )
                    val bandWidth = size.width * 0.30f
                    val centerX = size.width * shimmerShift
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                CaloriaGreenShimmer.copy(alpha = 0.18f),
                                Color.White.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            start = Offset(centerX - bandWidth, 0f),
                            end = Offset(centerX + bandWidth, size.height)
                        )
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    // Clean Top Eyebrow Strip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.36f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "ESCÁNER INTELIGENTE IA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }

                        Text(
                            text = "Al instante",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.94f),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Intuitive Focal Row: Luminous Viewfinder Camera Badge + Punchy Copy
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = pulseAlpha))
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(11.dp)) {
                                val stroke = Stroke(
                                    width = 2.4.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                                val cornerLen = size.minDimension * 0.27f
                                val w = size.width
                                val h = size.height
                                val c = Color.White.copy(alpha = 0.95f)
                                drawPath(Path().apply { moveTo(0f, cornerLen); lineTo(0f, 0f); lineTo(cornerLen, 0f) }, c, style = stroke)
                                drawPath(Path().apply { moveTo(w - cornerLen, 0f); lineTo(w, 0f); lineTo(w, cornerLen) }, c, style = stroke)
                                drawPath(Path().apply { moveTo(0f, h - cornerLen); lineTo(0f, h); lineTo(cornerLen, h) }, c, style = stroke)
                                drawPath(Path().apply { moveTo(w - cornerLen, h); lineTo(w, h); lineTo(w, h - cornerLen) }, c, style = stroke)
                            }
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Sacar foto al plato",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Saca una foto a tu plato",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                lineHeight = 25.sp
                            )
                            Text(
                                text = "Calcula calorías, gramos, cm³ y consejos de salud en segundos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.94f),
                                fontWeight = FontWeight.Medium,
                                lineHeight = 17.sp
                            )
                        }
                    }

                    // High-Contrast Crisp Frosted Action CTA Pill (white text & arrow)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.48f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Escanear comida o bebida",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.26f),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subordinate Clean White Secondary Button for Manual Entry
        OutlinedButton(
            onClick = onManualAddClick,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.4.dp, CaloriaGreenBorderSoft),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = CaloriaSurfaceTint,
                contentColor = CaloriaGreenDark
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("manual_add_meal_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Agregar manualmente",
                tint = CaloriaGreenDark,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "¿Sin foto? Cargar por gramos o cm³ manualmente",
                style = MaterialTheme.typography.labelLarge,
                color = CaloriaGreenDark,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FloatingGreenScanPill(
    onClick: () -> Unit
) {
    val pillShape = RoundedCornerShape(50)
    Surface(
        onClick = onClick,
        shape = pillShape,
        color = CaloriaGreen,
        border = BorderStroke(1.3.dp, Color.White.copy(alpha = 0.45f)),
        modifier = Modifier
            .height(54.dp)
            .shadow(
                elevation = 10.dp,
                shape = pillShape,
                ambientColor = CaloriaGreen,
                spotColor = CaloriaGreenDark
            )
            .testTag("floating_scan_button")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(CaloriaGreenBright, CaloriaGreen, CaloriaGreenDark)
                    )
                )
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = "Escanear comida o bebida",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
                Text(
                    text = "Escanear",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun HealthAdviceCard(
    advice: HealthAdvice,
    onNextTip: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CaloriaSurfaceTint,
        border = BorderStroke(1.6.dp, CaloriaGreenBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("health_advice_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = CaloriaGreenContainer,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (advice.isFromAiScan) Icons.Filled.AutoAwesome else Icons.Filled.Spa,
                                contentDescription = "Consejo de salud",
                                tint = CaloriaGreenDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CaloriaWhiteBg,
                        border = BorderStroke(1.dp, CaloriaGreenBorderSoft)
                    ) {
                        Text(
                            text = advice.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = CaloriaGreenDark,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                TextButton(
                    onClick = onNextTip,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("next_health_tip_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = CaloriaGreenDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Otro consejo",
                        style = MaterialTheme.typography.labelMedium,
                        color = CaloriaGreenDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            AnimatedContent(
                targetState = advice,
                label = "health_advice_transition"
            ) { currentAdvice ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = currentAdvice.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = CaloriaInk,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = currentAdvice.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CaloriaInk.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyProgressCard(
    todayCalories: Int,
    baseCalorieGoal: Int,
    bonusCalories: Int,
    effectiveCalorieBudget: Int,
    todayProtein: Int,
    proteinGoal: Int,
    todayCarbs: Int,
    carbsGoal: Int,
    todaySaturatedFat: Int,
    saturatedFatLimit: Int,
    todayUnsaturatedFat: Int,
    unsaturatedFatGoal: Int,
    todaySteps: Int,
    onSyncStepsClick: () -> Unit
) {
    val calRawRatio = if (effectiveCalorieBudget > 0) {
        todayCalories.toFloat() / effectiveCalorieBudget.toFloat()
    } else 0f
    val protRawRatio = if (proteinGoal > 0) {
        todayProtein.toFloat() / proteinGoal.toFloat()
    } else 0f
    val carbsRawRatio = if (carbsGoal > 0) {
        todayCarbs.toFloat() / carbsGoal.toFloat()
    } else 0f
    val satFatRawRatio = if (saturatedFatLimit > 0) {
        todaySaturatedFat.toFloat() / saturatedFatLimit.toFloat()
    } else 0f
    val unsatFatRawRatio = if (unsaturatedFatGoal > 0) {
        todayUnsaturatedFat.toFloat() / unsaturatedFatGoal.toFloat()
    } else 0f

    val animatedCalProgress by animateFloatAsState(
        targetValue = calRawRatio.coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "cal_progress"
    )
    val animatedProtProgress by animateFloatAsState(
        targetValue = protRawRatio.coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "prot_progress"
    )
    val animatedCarbsProgress by animateFloatAsState(
        targetValue = carbsRawRatio.coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "carbs_progress"
    )
    val animatedSatFatProgress by animateFloatAsState(
        targetValue = satFatRawRatio.coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "sat_fat_progress"
    )
    val animatedUnsatFatProgress by animateFloatAsState(
        targetValue = unsatFatRawRatio.coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "unsat_fat_progress"
    )

    val calBarColor = when {
        todayCalories > effectiveCalorieBudget -> HeatmapRed
        calRawRatio >= 0.88f -> HeatmapYellow
        else -> CaloriaGreen
    }
    val protBarColor = when {
        protRawRatio >= 0.8f -> CaloriaGreen
        protRawRatio >= 0.45f -> CaloriaGreenDark
        else -> HeatmapYellow
    }
    val carbsBarColor = when {
        carbsRawRatio > 1.1f -> HeatmapYellow
        else -> CaloriaGreen
    }
    val satFatBarColor = when {
        todaySaturatedFat > saturatedFatLimit -> HeatmapRed
        satFatRawRatio >= 0.8f -> HeatmapYellow
        else -> CaloriaGreen
    }
    val unsatFatBarColor = CaloriaGreenDark

    val remainingKcal = effectiveCalorieBudget - todayCalories

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CaloriaCard,
        border = BorderStroke(1.6.dp, CaloriaGreenBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_progress_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Marketing KPI Summary Strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CaloriaSurfaceTint,
                border = BorderStroke(1.dp, CaloriaGreenBorderSoft),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column {
                        Text(
                            text = if (remainingKcal >= 0) "DISPONIBLE HOY" else "POR ENCIMA DE LA META",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (remainingKcal >= 0) CaloriaGreenDark else HeatmapRed,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (remainingKcal >= 0) "$remainingKcal kcal" else "+${-remainingKcal} kcal",
                            style = MaterialTheme.typography.headlineSmall,
                            color = CaloriaInk,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Meta diaria: $effectiveCalorieBudget kcal",
                            style = MaterialTheme.typography.labelMedium,
                            color = CaloriaInk,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (bonusCalories > 0) {
                                "Base $baseCalorieGoal + $bonusCalories actividad"
                            } else {
                                "Consumido: $todayCalories kcal"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = CaloriaGreenDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 1. Calorías del día
            NutrientProgressBarRow(
                icon = Icons.Filled.LocalFireDepartment,
                label = "Calorías del día",
                valueLabel = "$todayCalories / $effectiveCalorieBudget kcal",
                helperText = if (remainingKcal >= 0) {
                    "Te quedan $remainingKcal kcal para completar tu meta diaria"
                } else {
                    "Superaste tu meta diaria en ${-remainingKcal} kcal"
                },
                progress = animatedCalProgress,
                barColor = calBarColor,
                helperColor = if (remainingKcal >= 0) CaloriaBody else HeatmapRed
            )

            // 2. Proteínas
            NutrientProgressBarRow(
                icon = Icons.Filled.Bolt,
                label = "Proteínas",
                valueLabel = "$todayProtein / $proteinGoal g",
                helperText = if (todayProtein >= proteinGoal) {
                    "Meta diaria de proteínas alcanzada"
                } else {
                    "Te faltan ${proteinGoal - todayProtein} g para llegar a tu objetivo"
                },
                progress = animatedProtProgress,
                barColor = protBarColor,
                helperColor = CaloriaBody
            )

            HorizontalDivider(thickness = 1.dp, color = CaloriaGreenContainer)

            Text(
                text = "DETALLE DE MACRONUTRIENTES",
                style = MaterialTheme.typography.labelSmall,
                color = CaloriaGreenDark,
                fontWeight = FontWeight.Bold
            )

            // 3. Hidratos de carbono
            NutrientProgressBarRow(
                icon = Icons.Filled.Grain,
                label = "Hidratos de carbono",
                valueLabel = "$todayCarbs / $carbsGoal g",
                helperText = if (todayCarbs <= carbsGoal) {
                    "Energía principal · quedan ${carbsGoal - todayCarbs} g estimados"
                } else {
                    "Por encima de la referencia diaria (+${todayCarbs - carbsGoal} g)"
                },
                progress = animatedCarbsProgress,
                barColor = carbsBarColor,
                helperColor = CaloriaBody,
                compact = true
            )

            // 4 & 5. Grasas saturadas & Grasas insaturadas side by side
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FatMacroTile(
                    icon = Icons.Filled.WaterDrop,
                    title = "Grasas saturadas",
                    valueText = "$todaySaturatedFat / $saturatedFatLimit g",
                    subtitle = if (todaySaturatedFat > saturatedFatLimit) "Límite superado" else "Máx. recomendado",
                    progress = animatedSatFatProgress,
                    barColor = satFatBarColor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("saturated_fat_tile")
                )
                FatMacroTile(
                    icon = Icons.Filled.Eco,
                    title = "Grasas insaturadas",
                    valueText = "$todayUnsaturatedFat / $unsaturatedFatGoal g",
                    subtitle = "Grasas saludables",
                    progress = animatedUnsatFatProgress,
                    barColor = unsatFatBarColor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("unsaturated_fat_tile")
                )
            }

            // Activity / Step Sync Bar
            OutlinedButton(
                onClick = onSyncStepsClick,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, CaloriaGreenBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CaloriaSurfaceTint,
                    contentColor = CaloriaGreenDark
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sync_steps_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DirectionsWalk,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (todaySteps > 0 || bonusCalories > 0) {
                        "Pasos: $todaySteps (+$bonusCalories kcal) · Sincronizar más"
                    } else {
                        "Sincronizar pasos / actividad (+kcal extra)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NutrientProgressBarRow(
    icon: ImageVector,
    label: String,
    valueLabel: String,
    helperText: String,
    progress: Float,
    barColor: Color,
    helperColor: Color,
    compact: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = barColor,
                    modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    color = CaloriaInk,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.titleSmall,
                color = barColor,
                fontWeight = FontWeight.Bold
            )
        }

        LinearProgressIndicator(
            progress = { progress },
            color = barColor,
            trackColor = CaloriaGreenContainer,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 9.dp else 11.dp)
                .clip(RoundedCornerShape(50))
        )

        Text(
            text = helperText,
            style = MaterialTheme.typography.bodySmall,
            color = helperColor
        )
    }
}

@Composable
private fun FatMacroTile(
    icon: ImageVector,
    title: String,
    valueText: String,
    subtitle: String,
    progress: Float,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CaloriaSurfaceTint,
        border = BorderStroke(1.2.dp, CaloriaGreenBorderSoft),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = barColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = CaloriaInk,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    lineHeight = 14.sp,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall,
                color = barColor,
                fontWeight = FontWeight.ExtraBold
            )
            LinearProgressIndicator(
                progress = { progress },
                color = barColor,
                trackColor = CaloriaGreenContainer,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = CaloriaBody,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealEntryCard(
    meal: MealEntry,
    onDelete: () -> Unit
) {
    val cleanComment = CoachHumorEngine.sanitizeStoredComment(meal.coachComment)
    val mealPhotoBitmap = remember(meal.id, meal.photoBase64) {
        MealPhotoCodec.decodeThumbnail(meal.id, meal.photoBase64)
    }
    var showFullPhoto by remember(meal.id) { mutableStateOf(false) }

    if (showFullPhoto && mealPhotoBitmap != null) {
        Dialog(onDismissRequest = { showFullPhoto = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CaloriaWhiteBg,
                border = BorderStroke(1.8.dp, CaloriaGreenBorder),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = meal.dishName,
                                style = MaterialTheme.typography.titleMedium,
                                color = CaloriaInk,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${meal.calories} kcal · ${meal.proteinGrams} g prot",
                                style = MaterialTheme.typography.labelMedium,
                                color = CaloriaGreenDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(onClick = { showFullPhoto = false }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cerrar foto",
                                tint = CaloriaInk
                            )
                        }
                    }
                    Image(
                        bitmap = mealPhotoBitmap.asImageBitmap(),
                        contentDescription = "Foto de ${meal.dishName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp))
                    )
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CaloriaCard,
        border = BorderStroke(1.5.dp, CaloriaGreenBorder),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("meal_card_${meal.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Preserved captured dish photo displayed right beside the meal description
                if (mealPhotoBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, CaloriaGreenBorderSoft),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(86.dp)
                            .clickable { showFullPhoto = true }
                            .testTag("meal_photo_${meal.id}")
                    ) {
                        Image(
                            bitmap = mealPhotoBitmap.asImageBitmap(),
                            contentDescription = "Foto de ${meal.dishName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = meal.dishName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CaloriaInk,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (meal.scannedWithAi) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = CaloriaGreenContainer
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = "Escaneado con CalorIA",
                                            tint = CaloriaGreenDark,
                                            modifier = Modifier
                                                .padding(4.dp)
                                                .size(13.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${meal.calories} kcal  ·  ${meal.proteinGrams} g prot",
                                style = MaterialTheme.typography.labelLarge,
                                color = CaloriaGreenDark,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Eliminar plato",
                                tint = CaloriaBody,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    // Compact macro pills right beside the photo & title
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (meal.isBeverage && meal.volumeCm3 > 0L) {
                            MealMacroChip("Bebida · ${meal.volumeCm3} cm³")
                        } else if (meal.portionGrams > 0L) {
                            MealMacroChip("Porción ${meal.portionGrams} g")
                        }
                        meal.dietTags.take(3).forEach { tag ->
                            MealMacroChip(tag)
                        }
                        MealMacroChip("Hidratos ${meal.carbsGrams} g")
                        MealMacroChip("G. sat. ${meal.effectiveSaturatedFat} g")
                        MealMacroChip("G. insat. ${meal.effectiveUnsaturatedFat} g")
                    }
                }
            }

            if (meal.ingredients.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    meal.ingredients.take(6).forEach { ing ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CaloriaSurfaceTint,
                            border = BorderStroke(1.dp, CaloriaGreenBorderSoft)
                        ) {
                            Text(
                                text = ing,
                                style = MaterialTheme.typography.labelSmall,
                                color = CaloriaInk,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (cleanComment != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CaloriaSurfaceTint,
                    border = BorderStroke(1.dp, CaloriaGreenBorderSoft),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "CalorIA: $cleanComment",
                        style = MaterialTheme.typography.bodySmall,
                        color = CaloriaInk,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            if (meal.healthTip.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CaloriaGreenContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, CaloriaGreenBorderSoft),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Spa,
                            contentDescription = null,
                            tint = CaloriaGreenDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = meal.healthTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = CaloriaGreenDark
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MealMacroChip(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CaloriaGreenContainer.copy(alpha = 0.55f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = CaloriaGreenDark,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
