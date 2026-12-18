package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DailyBattleCell
import com.example.model.DayHeatmapStatus
import com.example.model.MonthlyBattleSummary
import com.example.ui.theme.CaloriaBody
import com.example.ui.theme.CaloriaCard
import com.example.ui.theme.CaloriaGreen
import com.example.ui.theme.CaloriaGreenBorder
import com.example.ui.theme.CaloriaGreenBorderSoft
import com.example.ui.theme.CaloriaGreenContainer
import com.example.ui.theme.CaloriaGreenDark
import com.example.ui.theme.CaloriaInk
import com.example.ui.theme.CaloriaSurfaceTint
import com.example.ui.theme.HeatmapEmpty
import com.example.ui.theme.HeatmapGreen
import com.example.ui.theme.HeatmapRed
import com.example.ui.theme.HeatmapYellow

@Composable
fun MensualScreen(
    summary: MonthlyBattleSummary,
    todayKey: String,
    modifier: Modifier = Modifier
) {
    var selectedDateKey by remember(todayKey) { mutableStateOf(todayKey) }
    val selectedDay = summary.days.firstOrNull { it.dateKey == selectedDateKey }
        ?: summary.days.lastOrNull()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Screen Header with intuitive badge
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CaloriaGreenContainer
                ) {
                    Text(
                        text = "CONSTANCIA DE 30 DÍAS",
                        style = MaterialTheme.typography.labelSmall,
                        color = CaloriaGreenDark,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = CaloriaGreen,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Calendario Mensual",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CaloriaInk,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = "Visualiza tu equilibrio diario y toca cualquier fecha para revisar tus resultados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CaloriaBody
                )
            }
        }

        // Monthly Rank Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CaloriaCard,
                border = BorderStroke(1.6.dp, CaloriaGreenBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("monthly_rank_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = CaloriaGreenContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = "Rango del mes",
                                        tint = CaloriaGreenDark,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "NIVEL DEL MES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CaloriaGreenDark,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = summary.rankTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CaloriaInk
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CaloriaGreenContainer,
                            border = BorderStroke(1.dp, CaloriaGreenBorder)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = CaloriaGreenDark,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Racha ${summary.currentGreenStreak}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CaloriaGreenDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Text(
                        text = summary.rankSubtitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = CaloriaGreenDark,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = summary.coachVerdict,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CaloriaBody
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BattleCounterPill("Verde", summary.greenDays, HeatmapGreen, Modifier.weight(1f))
                        BattleCounterPill("Proteína", summary.yellowDays, HeatmapYellow, Modifier.weight(1f))
                        BattleCounterPill("Exceso", summary.redDays, HeatmapRed, Modifier.weight(1f))
                    }
                }
            }
        }

        // 30-Day Heatmap Grid (6 columns x 5 rows)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CaloriaCard,
                border = BorderStroke(1.6.dp, CaloriaGreenBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("monthly_heatmap_grid")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Últimos 30 días (toca un día para ver detalle)",
                        style = MaterialTheme.typography.labelLarge,
                        color = CaloriaInk,
                        fontWeight = FontWeight.Bold
                    )

                    val rows = summary.days.chunked(6)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowDays ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                rowDays.forEach { cell ->
                                    HeatmapDayTile(
                                        cell = cell,
                                        isToday = cell.dateKey == todayKey,
                                        isSelected = cell.dateKey == selectedDateKey,
                                        onClick = { selectedDateKey = cell.dateKey },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(6 - rowDays.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Legend
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        LegendDot(HeatmapGreen, "Meta cumplida")
                        LegendDot(HeatmapYellow, "Falta proteína")
                        LegendDot(HeatmapRed, "Exceso kcal")
                    }
                }
            }
        }

        // Selected Day Breakdown Card
        if (selectedDay != null) {
            item {
                SelectedDayCard(cell = selectedDay)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun BattleCounterPill(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CaloriaSurfaceTint,
        border = BorderStroke(1.2.dp, color.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = color,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CaloriaBody
            )
        }
    }
}

@Composable
private fun HeatmapDayTile(
    cell: DailyBattleCell,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fillColor = when (cell.status) {
        DayHeatmapStatus.GREEN -> HeatmapGreen
        DayHeatmapStatus.YELLOW -> HeatmapYellow
        DayHeatmapStatus.RED -> HeatmapRed
        DayHeatmapStatus.EMPTY -> HeatmapEmpty
    }
    val textColor = when (cell.status) {
        DayHeatmapStatus.GREEN, DayHeatmapStatus.RED -> Color.White
        DayHeatmapStatus.YELLOW, DayHeatmapStatus.EMPTY -> CaloriaInk
    }
    val borderStroke = when {
        isSelected -> BorderStroke(2.2.dp, CaloriaInk)
        isToday -> BorderStroke(1.8.dp, CaloriaGreenDark)
        else -> BorderStroke(1.dp, CaloriaGreenBorderSoft.copy(alpha = 0.6f))
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = fillColor,
        border = borderStroke,
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("heatmap_day_${cell.dateKey}")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = cell.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = textColor,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CaloriaBody
        )
    }
}

@Composable
private fun SelectedDayCard(cell: DailyBattleCell) {
    val (statusLabel, statusColor) = when (cell.status) {
        DayHeatmapStatus.GREEN -> "Meta cumplida" to HeatmapGreen
        DayHeatmapStatus.YELLOW -> "Faltó proteína" to HeatmapYellow
        DayHeatmapStatus.RED -> "Exceso calórico" to HeatmapRed
        DayHeatmapStatus.EMPTY -> "Sin comidas registradas" to CaloriaBody
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CaloriaCard,
        border = BorderStroke(1.5.dp, CaloriaGreenBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Día ${cell.shortLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = CaloriaInk,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (cell.mealsCount == 0) {
                Text(
                    text = "No registraste platos este día.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CaloriaBody
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Calorías: ${cell.caloriesConsumed} / ${cell.calorieBudget} kcal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CaloriaInk
                    )
                    Text(
                        text = "Proteína: ${cell.proteinConsumed} / ${cell.proteinGoal} g",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CaloriaGreenDark,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "${cell.mealsCount} platos registrados · +${cell.bonusCalories} kcal por actividad",
                    style = MaterialTheme.typography.bodySmall,
                    color = CaloriaBody
                )
            }
        }
    }
}
