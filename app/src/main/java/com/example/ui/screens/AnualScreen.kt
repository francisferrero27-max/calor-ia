package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AnnualVaultStats
import com.example.ui.theme.CaloriaBody
import com.example.ui.theme.CaloriaCard
import com.example.ui.theme.CaloriaGreen
import com.example.ui.theme.CaloriaGreenBorder
import com.example.ui.theme.CaloriaGreenBorderSoft
import com.example.ui.theme.CaloriaGreenContainer
import com.example.ui.theme.CaloriaGreenDark
import com.example.ui.theme.CaloriaInk
import com.example.ui.theme.CaloriaMuted
import com.example.ui.theme.CaloriaSurfaceTint
import java.util.Locale

@Composable
fun AnualScreen(
    stats: AnnualVaultStats,
    modifier: Modifier = Modifier
) {
    val formattedProteinKg = String.format(Locale.US, "%.2f", stats.totalProteinKg)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with intuitive badge
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CaloriaGreenContainer
                ) {
                    Text(
                        text = "RESUMEN ANUAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = CaloriaGreenDark,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = CaloriaGreen,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tu Progreso ${stats.year}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CaloriaInk,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = "Descubre todo lo que has logrado este año traducido en equivalencias claras.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CaloriaBody
                )
            }
        }

        // Hero Protein Kg Vault Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = CaloriaCard,
                border = BorderStroke(1.6.dp, CaloriaGreenBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("annual_protein_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = CaloriaGreenContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = CaloriaGreenDark,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "PROTEÍNA ACUMULADA",
                                style = MaterialTheme.typography.labelSmall,
                                color = CaloriaGreenDark,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$formattedProteinKg kg",
                                style = MaterialTheme.typography.displaySmall,
                                color = CaloriaInk
                            )
                        }
                    }

                    Text(
                        text = if (stats.totalProteinKg > 0.0) {
                            "Combustible saludable acumulado este año. Equivalencias reales:"
                        } else {
                            "Escanea tu primer plato en la pestaña Hoy para empezar a llenar tu bóveda de proteína."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = CaloriaBody
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        EquivalenceTile(
                            value = "${stats.chickenBreastsEquivalent}",
                            label = "Pechugas de pollo",
                            accent = CaloriaGreenDark,
                            modifier = Modifier.weight(1f)
                        )
                        EquivalenceTile(
                            value = "${stats.eggsEquivalent}",
                            label = "Huevos cocidos",
                            accent = CaloriaGreen,
                            modifier = Modifier.weight(1f)
                        )
                        EquivalenceTile(
                            value = "${stats.proteinTubsEquivalent}",
                            label = "Botes de proteína",
                            accent = CaloriaGreenDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Dishes Scanned & Activity Equivalences Grid
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                VaultStatCard(
                    icon = Icons.Filled.CameraAlt,
                    accent = CaloriaGreen,
                    title = "Platos escaneados",
                    bigValue = "${stats.totalDishesScanned}",
                    funEquivalence = if (stats.totalMealsLogged > 0) {
                        "${stats.totalMealsLogged} comidas totales (~${maxOf(1, stats.kitchenPlateTowers)} torres de vajilla)"
                    } else {
                        "Listo para tu primer escaneo con CalorIA"
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("annual_scanned_card")
                )

                VaultStatCard(
                    icon = Icons.Filled.DirectionsRun,
                    accent = CaloriaGreenDark,
                    title = "Energía quemada",
                    bigValue = "${stats.totalBonusCaloriesBurned} kcal",
                    funEquivalence = if (stats.totalBonusCaloriesBurned > 0) {
                        "Equivale a ${stats.pizzaSlicesBurned} porciones de pizza quemadas"
                    } else {
                        "Sincroniza tus pasos para sumar actividad"
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("annual_burned_card")
                )
            }
        }

        // Secondary Totals Row
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                VaultStatCard(
                    icon = Icons.Filled.LocalFireDepartment,
                    accent = CaloriaGreen,
                    title = "Calorías registradas",
                    bigValue = "${stats.totalCaloriesLogged}",
                    funEquivalence = "Total analizado este año en CalorIA",
                    modifier = Modifier.weight(1f)
                )
                VaultStatCard(
                    icon = Icons.Filled.AutoAwesome,
                    accent = CaloriaGreenDark,
                    title = "Días en verde",
                    bigValue = "${stats.greenVictoryDays}",
                    funEquivalence = "Días de equilibrio saludable en ${stats.year}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Unlockable Vault Milestones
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Logros de Salud",
                        style = MaterialTheme.typography.titleMedium,
                        color = CaloriaInk,
                        fontWeight = FontWeight.Bold
                    )
                    MilestoneRow(
                        title = "Primer Escaneo Saludable",
                        subtitle = "Escanea tu primer plato con CalorIA",
                        unlocked = stats.totalDishesScanned >= 1
                    )
                    MilestoneRow(
                        title = "Club del Kilo de Proteína",
                        subtitle = "Acumula 1.00 kg de proteína en ${stats.year}",
                        unlocked = stats.totalProteinKg >= 1.0
                    )
                    MilestoneRow(
                        title = "Vida Activa",
                        subtitle = "Quema al menos 3 porciones equivalentes con pasos o actividad",
                        unlocked = stats.pizzaSlicesBurned >= 3
                    )
                    MilestoneRow(
                        title = "Constancia de 10 Platos",
                        subtitle = "Registra 10 platos saludables en CalorIA",
                        unlocked = stats.totalMealsLogged >= 10
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun EquivalenceTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CaloriaSurfaceTint,
        border = BorderStroke(1.2.dp, CaloriaGreenBorderSoft),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CaloriaBody,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun VaultStatCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    bigValue: String,
    funEquivalence: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CaloriaCard,
        border = BorderStroke(1.5.dp, CaloriaGreenBorder),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = CaloriaBody
            )
            Text(
                text = bigValue,
                style = MaterialTheme.typography.headlineSmall,
                color = CaloriaInk,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = funEquivalence,
                style = MaterialTheme.typography.bodySmall,
                color = CaloriaGreenDark
            )
        }
    }
}

@Composable
private fun MilestoneRow(
    title: String,
    subtitle: String,
    unlocked: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (unlocked) CaloriaGreenContainer else CaloriaSurfaceTint,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
            contentDescription = if (unlocked) "Desbloqueado" else "Bloqueado",
            tint = if (unlocked) CaloriaGreenDark else CaloriaMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (unlocked) CaloriaInk else CaloriaBody,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CaloriaBody
            )
        }
    }
}
