package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FitnessGoal
import com.example.model.NutritionCalculator
import com.example.model.Somatotype
import com.example.model.UserProfile
import com.example.ui.theme.CaloriaBody
import com.example.ui.theme.CaloriaCard
import com.example.ui.theme.CaloriaGreen
import com.example.ui.theme.CaloriaGreenBorder
import com.example.ui.theme.CaloriaGreenBorderSoft
import com.example.ui.theme.CaloriaGreenContainer
import com.example.ui.theme.CaloriaGreenDark
import com.example.ui.theme.CaloriaInk
import com.example.ui.theme.CaloriaSurfaceTint
import com.example.ui.theme.HeatmapRed
import com.example.viewmodel.BodyIndexUiState
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CuerpoScreen(
    profile: UserProfile,
    bodyIndexState: BodyIndexUiState,
    userDisplayName: String?,
    userEmail: String?,
    isSaving: Boolean,
    onRequestBodyIndex: (weightKg: Double, heightCm: Double, ageYears: Int, force: Boolean) -> Unit,
    onSaveBodyProfile: (
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        goal: FitnessGoal
    ) -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var weightKg by remember(profile.weightKg) { mutableFloatStateOf(profile.weightKg.toFloat().coerceIn(35f, 180f)) }
    var heightCm by remember(profile.heightCm) { mutableFloatStateOf(profile.heightCm.toFloat().coerceIn(130f, 220f)) }
    var ageYears by remember(profile.ageYears) { mutableIntStateOf(profile.ageYears.toInt().coerceIn(15, 90)) }
    var goal by remember(profile.goal) { mutableStateOf(profile.goalEnum) }

    val roundedWeight = weightKg.roundToInt()
    val roundedHeight = heightCm.roundToInt()
    val heightMeters = roundedHeight / 100.0
    val formattedHeightMeters = String.format(Locale.US, "%.2f m", heightMeters)

    // Automatically request AI IMC calculation whenever weight (kg), height (m), or age updates
    LaunchedEffect(roundedWeight, roundedHeight, ageYears) {
        delay(550L)
        onRequestBodyIndex(roundedWeight.toDouble(), roundedHeight.toDouble(), ageYears, false)
    }

    val liveGoals = remember(roundedWeight, roundedHeight, ageYears, goal) {
        NutritionCalculator.calculateDailyGoals(
            weightKg = roundedWeight.toDouble(),
            heightCm = roundedHeight.toDouble(),
            ageYears = ageYears,
            somatotype = Somatotype.MESOMORFO,
            goal = goal
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CaloriaGreenContainer
                ) {
                    Text(
                        text = "PLAN PERSONALIZADO",
                        style = MaterialTheme.typography.labelSmall,
                        color = CaloriaGreenDark,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AccessibilityNew,
                        contentDescription = null,
                        tint = CaloriaGreen,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tu Perfil Corporal",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CaloriaInk,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Live Recalculated Goals Preview Card (all 5 nutrients)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CaloriaCard,
                border = BorderStroke(1.6.dp, CaloriaGreenBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_goals_preview_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "TUS METAS DIARIAS EN VIVO",
                        style = MaterialTheme.typography.labelSmall,
                        color = CaloriaGreenDark,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GoalPreviewBox(
                            icon = Icons.Filled.LocalFireDepartment,
                            accent = CaloriaGreen,
                            label = "Meta diaria",
                            value = "${liveGoals.calories} kcal",
                            modifier = Modifier.weight(1f)
                        )
                        GoalPreviewBox(
                            icon = Icons.Filled.Bolt,
                            accent = CaloriaGreenDark,
                            label = "Proteínas",
                            value = "${liveGoals.proteinGrams} g/día",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CompactMacroGoalTile(
                            label = "Hidratos",
                            value = "${liveGoals.carbsGrams} g",
                            modifier = Modifier.weight(1f)
                        )
                        CompactMacroGoalTile(
                            label = "G. saturadas",
                            value = "Máx. ${liveGoals.saturatedFatLimitGrams} g",
                            modifier = Modifier.weight(1f)
                        )
                        CompactMacroGoalTile(
                            label = "G. insaturadas",
                            value = "${liveGoals.unsaturatedFatGoalGrams} g",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Weight (kg), Height (m), Age Sliders
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CaloriaCard,
                border = BorderStroke(1.6.dp, CaloriaGreenBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BodySliderRow(
                        label = "Peso (kg)",
                        valueLabel = "$roundedWeight kg",
                        value = weightKg,
                        onValueChange = { weightKg = it },
                        range = 40f..170f,
                        testTag = "weight_slider"
                    )
                    BodySliderRow(
                        label = "Altura (m)",
                        valueLabel = formattedHeightMeters,
                        value = heightCm,
                        onValueChange = { heightCm = it },
                        range = 135f..215f,
                        testTag = "height_slider"
                    )
                    BodySliderRow(
                        label = "Edad",
                        valueLabel = "$ageYears años",
                        value = ageYears.toFloat(),
                        onValueChange = { ageYears = it.roundToInt() },
                        range = 15f..85f,
                        testTag = "age_slider"
                    )
                }
            }
        }

        // Automatic AI IMC Card — displays strictly the numeric IMC value (no status/categories)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CaloriaSurfaceTint,
                border = BorderStroke(1.6.dp, CaloriaGreenBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_body_index_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = CaloriaGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "IMC",
                                style = MaterialTheme.typography.titleMedium,
                                color = CaloriaGreenDark,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = "$roundedWeight kg · $formattedHeightMeters",
                            style = MaterialTheme.typography.bodySmall,
                            color = CaloriaBody,
                            fontWeight = FontWeight.Medium
                        )
                        if (bodyIndexState is BodyIndexUiState.Error) {
                            Text(
                                text = bodyIndexState.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = HeatmapRed
                            )
                        }
                    }

                    when (bodyIndexState) {
                        is BodyIndexUiState.Loading -> {
                            CircularProgressIndicator(
                                color = CaloriaGreen,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("ai_body_index_loading")
                            )
                        }

                        is BodyIndexUiState.Success -> {
                            Text(
                                text = String.format(Locale.US, "%.1f", bodyIndexState.value),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.Black
                                ),
                                color = CaloriaGreenDark,
                                modifier = Modifier.testTag("ai_body_index_value")
                            )
                        }

                        is BodyIndexUiState.Error -> {
                            IconButton(
                                onClick = {
                                    onRequestBodyIndex(
                                        roundedWeight.toDouble(),
                                        roundedHeight.toDouble(),
                                        ageYears,
                                        true
                                    )
                                },
                                modifier = Modifier.testTag("ai_body_index_retry")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Reintentar cálculo de IMC",
                                    tint = CaloriaGreenDark
                                )
                            }
                        }
                    }
                }
            }
        }

        // Goal Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "OBJETIVO PRINCIPAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = CaloriaGreenDark,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FitnessGoal.entries.forEach { g ->
                        val isSelected = g == goal
                        Surface(
                            onClick = { goal = g },
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) CaloriaGreenContainer else CaloriaCard,
                            border = BorderStroke(
                                width = if (isSelected) 1.8.dp else 1.2.dp,
                                color = if (isSelected) CaloriaGreenBorder else CaloriaGreenBorderSoft
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(112.dp)
                                .testTag("goal_${g.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FitnessCenter,
                                    contentDescription = null,
                                    tint = if (isSelected) CaloriaGreenDark else CaloriaBody,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = g.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CaloriaInk,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = when {
                                        g.calorieDelta > 0 -> "+${g.calorieDelta} kcal"
                                        g.calorieDelta < 0 -> "${g.calorieDelta} kcal"
                                        else -> "Balance"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) CaloriaGreenDark else CaloriaBody,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // Save Profile Button
        item {
            Button(
                onClick = {
                    onSaveBodyProfile(
                        roundedWeight.toDouble(),
                        roundedHeight.toDouble(),
                        ageYears,
                        goal
                    )
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CaloriaGreen,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_body_profile_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardando metas...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardar y Aplicar Metas", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Account & Sign-Out Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CaloriaCard,
                border = BorderStroke(1.5.dp, CaloriaGreenBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = CaloriaGreenContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = CaloriaGreenDark
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Cuenta de Google",
                                style = MaterialTheme.typography.titleSmall,
                                color = CaloriaInk,
                                fontWeight = FontWeight.Bold
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CaloriaBody
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOutClick,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.4.dp, CaloriaGreenBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = CaloriaGreenDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cerrar sesión", color = CaloriaInk, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun GoalPreviewBox(
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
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
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CaloriaBody
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = CaloriaInk,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun CompactMacroGoalTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CaloriaSurfaceTint,
        border = BorderStroke(1.dp, CaloriaGreenBorderSoft),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CaloriaBody,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = CaloriaGreenDark,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BodySliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    testTag: String
) {
    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = CaloriaInk)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.titleSmall,
                color = CaloriaGreenDark,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CaloriaGreen,
                activeTrackColor = CaloriaGreen,
                inactiveTrackColor = CaloriaGreenContainer
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
