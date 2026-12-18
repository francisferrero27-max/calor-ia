package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.StepCounterManager
import com.example.model.CoachPersona
import com.example.model.ConsumptionType
import com.example.model.DishScanResult
import com.example.model.NutritionCalculator
import com.example.model.NutritionModifierCatalog
import com.example.ui.theme.CaloriaBody
import com.example.ui.theme.CaloriaCard
import com.example.ui.theme.CaloriaGreen
import com.example.ui.theme.CaloriaGreen3DDepth
import com.example.ui.theme.CaloriaGreenBorder
import com.example.ui.theme.CaloriaGreenBorderSoft
import com.example.ui.theme.CaloriaGreenBright
import com.example.ui.theme.CaloriaGreenContainer
import com.example.ui.theme.CaloriaGreenDark
import com.example.ui.theme.CaloriaInk
import com.example.ui.theme.CaloriaSurfaceTint
import com.example.ui.theme.CaloriaWhiteBg
import com.example.ui.theme.HeatmapRed
import com.example.viewmodel.ManualEstimateState
import com.example.viewmodel.ScanUiState
import kotlin.math.roundToInt

private val Green3DTop = CaloriaGreenBright
private val Green3DDepth = CaloriaGreen3DDepth

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScanSourceSheet(
    onDismiss: () -> Unit,
    onTakePhotoClick: (
        dishHint: String,
        consumptionType: ConsumptionType,
        manualAmount: Int?,
        dietModifiers: List<String>
    ) -> Unit,
    onPickFromGalleryClick: (
        dishHint: String,
        consumptionType: ConsumptionType,
        manualAmount: Int?,
        dietModifiers: List<String>
    ) -> Unit,
    onManualEntryClick: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dishHint by remember { mutableStateOf("") }
    var consumptionType by remember { mutableStateOf(ConsumptionType.AUTO) }
    var amountHintText by remember { mutableStateOf("") }
    var selectedModifiers by remember { mutableStateOf<Set<String>>(emptySet()) }

    val availableModifiers = when (consumptionType) {
        ConsumptionType.FOOD -> NutritionModifierCatalog.foodOptions
        ConsumptionType.BEVERAGE -> NutritionModifierCatalog.beverageOptions
        ConsumptionType.AUTO -> NutritionModifierCatalog.autoOptions
    }

    val parsedAmount = amountHintText.toIntOrNull()?.takeIf { it in 5..5000 }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CaloriaWhiteBg,
        contentColor = CaloriaInk
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = CaloriaGreen,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Escanear con CalorIA",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CaloriaInk,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = "Toma una foto o sube una imagen de tu comida o bebida. CalorIA estima gramos o cm³ (incluso el tamaño de tu taza o pocillo) y calcula todos los macros.",
                style = MaterialTheme.typography.bodyMedium,
                color = CaloriaBody
            )

            // 3D Green Photo Grid (perfectly aligned equal-height tiles with crisp white text)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("photo_capture_3d_grid")
            ) {
                Green3DPhotoTile(
                    icon = Icons.Filled.CameraAlt,
                    title = "Usar Cámara",
                    subtitle = "Foto al instante",
                    onClick = {
                        onTakePhotoClick(
                            dishHint.trim(),
                            consumptionType,
                            parsedAmount,
                            selectedModifiers.toList()
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("source_camera_button")
                )
                Green3DPhotoTile(
                    icon = Icons.Filled.PhotoLibrary,
                    title = "Subir Imagen",
                    subtitle = "Desde galería",
                    onClick = {
                        onPickFromGalleryClick(
                            dishHint.trim(),
                            consumptionType,
                            parsedAmount,
                            selectedModifiers.toList()
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("source_gallery_button")
                )
            }

            // Optional guide card: Food/Beverage + Diet/Sugar Modifiers + g/cm³
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CaloriaSurfaceTint,
                border = BorderStroke(1.3.dp, CaloriaGreenBorderSoft),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Personalizar antes de la foto",
                            style = MaterialTheme.typography.labelLarge,
                            color = CaloriaGreenDark,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CaloriaGreenContainer
                        ) {
                            Text(
                                text = "Opcional",
                                style = MaterialTheme.typography.labelSmall,
                                color = CaloriaGreenDark,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    ConsumptionTypeSelectorRow(
                        selected = consumptionType,
                        onSelect = { newType ->
                            consumptionType = newType
                        }
                    )

                    OutlinedTextField(
                        value = dishHint,
                        onValueChange = { dishHint = it.take(160) },
                        label = {
                            Text(
                                if (consumptionType == ConsumptionType.BEVERAGE) {
                                    "¿Qué bebida es? (opcional)"
                                } else {
                                    "¿Qué plato o bebida es? (opcional)"
                                }
                            )
                        },
                        placeholder = {
                            Text(
                                if (consumptionType == ConsumptionType.BEVERAGE) {
                                    "Ej. Café con leche, té, jugo, gaseosa..."
                                } else {
                                    "Ej. Tostada con queso y mermelada, pollo con arroz..."
                                }
                            )
                        },
                        singleLine = true,
                        colors = caloriaTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("source_dish_hint_input")
                    )

                    // Optional g or cm³ input
                    OutlinedTextField(
                        value = amountHintText,
                        onValueChange = { amountHintText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = {
                            Text(
                                when (consumptionType) {
                                    ConsumptionType.BEVERAGE -> "Cantidad en cm³ (opcional)"
                                    ConsumptionType.FOOD -> "Peso en gramos (opcional)"
                                    ConsumptionType.AUTO -> "Cantidad en g o cm³ (opcional)"
                                }
                            )
                        },
                        placeholder = {
                            Text(
                                if (consumptionType == ConsumptionType.BEVERAGE) {
                                    "Vacío = la IA calcula el tamaño de taza o pocillo"
                                } else {
                                    "Vacío = CalorIA lo estima desde la foto"
                                }
                            )
                        },
                        suffix = {
                            Text(
                                text = when (consumptionType) {
                                    ConsumptionType.BEVERAGE -> "cm³"
                                    ConsumptionType.FOOD -> "g"
                                    ConsumptionType.AUTO -> "g/cm³"
                                },
                                color = CaloriaGreenDark,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = caloriaTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("source_grams_hint_input")
                    )

                    if (consumptionType == ConsumptionType.BEVERAGE) {
                        CupPresetRow(
                            selectedCm3 = amountHintText.toIntOrNull(),
                            onSelectCm3 = { amountHintText = it.toString() }
                        )
                    }

                    Text(
                        text = if (consumptionType == ConsumptionType.BEVERAGE) {
                            "¿Con azúcar, sin azúcar o diet? (opcional)"
                        } else {
                            "Variantes diet, bajas calorías o azúcar (opcional)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = CaloriaInk,
                        fontWeight = FontWeight.SemiBold
                    )

                    ModifierChipGrid(
                        options = availableModifiers,
                        selected = selectedModifiers,
                        onToggle = { opt ->
                            selectedModifiers = toggleNutritionModifier(selectedModifiers, opt)
                        }
                    )
                }
            }

            OutlinedButton(
                onClick = onManualEntryClick,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, CaloriaGreenBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("source_manual_button")
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null, tint = CaloriaGreenDark, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Calcular por gramos / cm³ manualmente",
                    color = CaloriaInk,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun Green3DPhotoTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.height(136.dp)
    ) {
        // 3D Bottom Lip / Extrusion Shadow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Green3DDepth)
        )

        // Raised 3D Green Face with Crisp White Text (gradient inside Surface content for clean edges)
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(22.dp),
            color = CaloriaGreen,
            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.38f)),
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 6.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Green3DTop, CaloriaGreen, CaloriaGreenDark)
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = Color.White.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.92f),
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ConsumptionTypeSelectorRow(
    selected: ConsumptionType,
    onSelect: (ConsumptionType) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        ConsumptionType.entries.forEach { type ->
            val isSelected = type == selected
            Surface(
                onClick = { onSelect(type) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) CaloriaGreen else CaloriaWhiteBg,
                border = BorderStroke(
                    width = 1.3.dp,
                    color = if (isSelected) CaloriaGreenDark else CaloriaGreenBorderSoft
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .testTag("type_${type.name.lowercase()}")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        text = type.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) Color.White else CaloriaInk,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModifierChipGrid(
    options: List<String>,
    selected: Set<String>,
    onToggle: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        options.forEach { option ->
            val isChecked = option in selected
            Surface(
                onClick = { onToggle(option) },
                shape = RoundedCornerShape(50),
                color = if (isChecked) CaloriaGreen else CaloriaWhiteBg,
                border = BorderStroke(
                    width = 1.2.dp,
                    color = if (isChecked) CaloriaGreenDark else CaloriaGreenBorderSoft
                ),
                modifier = Modifier.testTag("modifier_chip_${option.lowercase().replace(" ", "_")}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    if (isChecked) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isChecked) Color.White else CaloriaInk,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CupPresetRow(
    selectedCm3: Int?,
    onSelectCm3: (Int) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        NutritionModifierCatalog.beverageCupPresets.forEach { (label, cm3) ->
            val isActive = selectedCm3 == cm3
            Surface(
                onClick = { onSelectCm3(cm3) },
                shape = RoundedCornerShape(10.dp),
                color = if (isActive) CaloriaGreen else CaloriaWhiteBg,
                border = BorderStroke(1.1.dp, if (isActive) CaloriaGreenDark else CaloriaGreenBorderSoft),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 2.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive) Color.White else CaloriaInk,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "$cm3 cm³",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive) Color.White.copy(alpha = 0.9f) else CaloriaGreenDark,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun toggleNutritionModifier(current: Set<String>, option: String): Set<String> {
    if (option in current) return current - option
    val updated = current.toMutableSet()
    // Keep mutually exclusive sugar/milk pairs clean
    when (option) {
        "Sin azúcar" -> updated.remove("Con azúcar")
        "Con azúcar" -> {
            updated.remove("Sin azúcar")
            updated.remove("Con edulcorante")
        }
        "Con edulcorante" -> updated.remove("Con azúcar")
        "Leche descremada" -> updated.remove("Leche entera")
        "Leche entera" -> updated.remove("Leche descremada")
    }
    updated.add(option)
    return updated
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScanResultModalSheet(
    scanState: ScanUiState,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onChangePhoto: () -> Unit,
    onAnalyze: (Bitmap, String, ConsumptionType, Int?, List<String>) -> Unit,
    onRetry: (Bitmap, String, ConsumptionType, Int?, List<String>) -> Unit,
    onConfirmSave: (
        dishName: String,
        ingredients: List<String>,
        isBeverage: Boolean,
        portionGrams: Int,
        volumeCm3: Int,
        dietTags: List<String>,
        calories: Int,
        proteinGrams: Int,
        carbsGrams: Int,
        fatGrams: Int,
        saturatedFatGrams: Int,
        unsaturatedFatGrams: Int,
        coachPersona: CoachPersona,
        coachComment: String,
        healthTip: String,
        photoBitmap: Bitmap?
    ) -> Unit
) {
    if (scanState is ScanUiState.Idle) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CaloriaWhiteBg,
        contentColor = CaloriaInk
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (scanState) {
                is ScanUiState.PreviewConfirm -> {
                    var dishHint by remember(scanState.previewBitmap, scanState.initialHint) {
                        mutableStateOf(scanState.initialHint)
                    }
                    var consumptionType by remember(scanState.previewBitmap, scanState.initialConsumptionType) {
                        mutableStateOf(scanState.initialConsumptionType)
                    }
                    var manualAmountText by remember(scanState.previewBitmap, scanState.initialManualAmount) {
                        mutableStateOf(scanState.initialManualAmount?.toString().orEmpty())
                    }
                    var selectedModifiers by remember(scanState.previewBitmap, scanState.initialDietModifiers) {
                        mutableStateOf(scanState.initialDietModifiers.toSet())
                    }

                    val modifierChoices = when (consumptionType) {
                        ConsumptionType.FOOD -> NutritionModifierCatalog.foodOptions
                        ConsumptionType.BEVERAGE -> NutritionModifierCatalog.beverageOptions
                        ConsumptionType.AUTO -> NutritionModifierCatalog.autoOptions
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = null,
                            tint = CaloriaGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Confirmar foto",
                            style = MaterialTheme.typography.headlineSmall,
                            color = CaloriaInk,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.8.dp, CaloriaGreenBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            bitmap = scanState.previewBitmap.asImageBitmap(),
                            contentDescription = "Foto capturada del plato o bebida",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(22.dp))
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CaloriaSurfaceTint,
                        border = BorderStroke(1.4.dp, CaloriaGreenBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Guía para la IA",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CaloriaInk,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = CaloriaGreenContainer
                                ) {
                                    Text(
                                        text = "Opcional",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CaloriaGreenDark,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            ConsumptionTypeSelectorRow(
                                selected = consumptionType,
                                onSelect = { consumptionType = it }
                            )

                            Text(
                                text = if (consumptionType == ConsumptionType.BEVERAGE) {
                                    "Si dejas los cm³ vacíos, la IA calculará primero la dimensión de tu taza o pocillo desde la foto y luego podrás ajustarlos."
                                } else {
                                    "Aclarar qué es, si es diet/sin azúcar o su cantidad exacta ayuda a evitar errores y mejora la precisión."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CaloriaBody
                            )

                            OutlinedTextField(
                                value = dishHint,
                                onValueChange = { dishHint = it.take(160) },
                                label = { Text("Nombre o detalle (opcional)") },
                                placeholder = {
                                    Text(
                                        if (consumptionType == ConsumptionType.BEVERAGE) {
                                            "Ej. Café con leche, mate cocido, jugo..."
                                        } else {
                                            "Ej. Queso crema con mermelada, pollo con arroz..."
                                        }
                                    )
                                },
                                singleLine = true,
                                colors = caloriaTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("preview_dish_hint_input")
                            )

                            OutlinedTextField(
                                value = manualAmountText,
                                onValueChange = { manualAmountText = it.filter { ch -> ch.isDigit() }.take(4) },
                                label = {
                                    Text(
                                        when (consumptionType) {
                                            ConsumptionType.BEVERAGE -> "Cantidad en cm³ (opcional)"
                                            ConsumptionType.FOOD -> "Peso exacto en gramos (opcional)"
                                            ConsumptionType.AUTO -> "Cantidad en g o cm³ (opcional)"
                                        }
                                    )
                                },
                                placeholder = {
                                    Text(
                                        if (consumptionType == ConsumptionType.BEVERAGE) {
                                            "Vacío = estimar taza / pocillo automáticamente"
                                        } else {
                                            "Vacío = estimar desde la foto"
                                        }
                                    )
                                },
                                suffix = {
                                    Text(
                                        text = when (consumptionType) {
                                            ConsumptionType.BEVERAGE -> "cm³"
                                            ConsumptionType.FOOD -> "g"
                                            ConsumptionType.AUTO -> "g/cm³"
                                        },
                                        color = CaloriaGreenDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = caloriaTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("preview_manual_grams_input")
                            )

                            if (consumptionType == ConsumptionType.BEVERAGE) {
                                CupPresetRow(
                                    selectedCm3 = manualAmountText.toIntOrNull(),
                                    onSelectCm3 = { manualAmountText = it.toString() }
                                )
                            }

                            Text(
                                text = "Opciones (sin azúcar, diet, bajas calorías...)",
                                style = MaterialTheme.typography.labelMedium,
                                color = CaloriaGreenDark,
                                fontWeight = FontWeight.Bold
                            )
                            ModifierChipGrid(
                                options = modifierChoices,
                                selected = selectedModifiers,
                                onToggle = { opt ->
                                    selectedModifiers = toggleNutritionModifier(selectedModifiers, opt)
                                }
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onChangePhoto,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.4.dp, CaloriaGreenBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("change_photo_button")
                        ) {
                            Text("Cambiar foto", color = CaloriaInk, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1.45f)
                                .height(56.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = 4.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Green3DDepth)
                            )
                            Surface(
                                onClick = {
                                    val amount = manualAmountText.toIntOrNull()?.takeIf { it in 5..5000 }
                                    onAnalyze(
                                        scanState.previewBitmap,
                                        dishHint.trim(),
                                        consumptionType,
                                        amount,
                                        selectedModifiers.toList()
                                    )
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = CaloriaGreen,
                                border = BorderStroke(1.3.dp, Color.White.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = 4.dp)
                                    .testTag("start_ai_analysis_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Green3DTop, CaloriaGreen, CaloriaGreenDark)
                                            )
                                        )
                                        .padding(horizontal = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Analizar con IA",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                is ScanUiState.Scanning -> {
                    val pulse = rememberInfiniteTransition(label = "scan_pulse")
                    val alpha by pulse.animateFloat(
                        initialValue = 0.45f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(800, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "scan_alpha"
                    )

                    Text(
                        text = "Analizando con CalorIA...",
                        style = MaterialTheme.typography.headlineSmall,
                        color = CaloriaInk
                    )

                    scanState.previewBitmap?.let { bmp ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(22.dp))
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Vista previa",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(200.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(CaloriaInk.copy(alpha = 0.48f))
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                CircularProgressIndicator(
                                    color = CaloriaGreenContainer,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Calculando tamaño, gramos/cm³ y macros...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White.copy(alpha = alpha)
                                )
                            }
                        }
                    } ?: Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = CaloriaGreen)
                        Text("CalorIA está analizando tu consumo...")
                    }
                }

                is ScanUiState.Error -> {
                    Text(
                        text = "No pudimos completar el análisis",
                        style = MaterialTheme.typography.headlineSmall,
                        color = HeatmapRed
                    )
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = scanState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.4.dp, CaloriaGreenBorder),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Cerrar", color = CaloriaInk)
                        }
                        if (scanState.previewBitmap != null) {
                            Button(
                                onClick = {
                                    onRetry(
                                        scanState.previewBitmap,
                                        scanState.dishHint,
                                        scanState.consumptionType,
                                        scanState.manualAmount,
                                        scanState.dietModifiers
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CaloriaGreen),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Reintentar", color = Color.White)
                            }
                        }
                    }
                }

                is ScanUiState.ResultReady -> {
                    val result = scanState.result
                    val isBeverage = result.isBeverage
                    val baseAmount = if (isBeverage) {
                        result.volumeCm3.coerceAtLeast(0)
                    } else {
                        result.portionGrams.coerceAtLeast(0)
                    }

                    var dishName by remember(result) { mutableStateOf(result.dishName) }
                    var amountText by remember(result) {
                        mutableStateOf(if (baseAmount > 0) baseAmount.toString() else "")
                    }
                    var caloriesText by remember(result) { mutableStateOf(result.calories.toString()) }
                    var proteinText by remember(result) { mutableStateOf(result.proteinGrams.toString()) }
                    var carbsText by remember(result) { mutableStateOf(result.carbsGrams.toString()) }
                    var satFatText by remember(result) { mutableStateOf(result.saturatedFatGrams.toString()) }
                    var unsatFatText by remember(result) { mutableStateOf(result.unsaturatedFatGrams.toString()) }
                    var editableModifiers by remember(result) { mutableStateOf(result.dietTags.toSet()) }

                    val modifierOptions = if (isBeverage) {
                        NutritionModifierCatalog.beverageOptions
                    } else {
                        NutritionModifierCatalog.foodOptions
                    }

                    fun rescaleMacrosForAmount(newAmount: Int) {
                        if (baseAmount > 0 && newAmount > 0) {
                            val ratio = newAmount.toDouble() / baseAmount.toDouble()
                            caloriesText = (result.calories * ratio).roundToInt().coerceIn(0, 10000).toString()
                            proteinText = (result.proteinGrams * ratio).roundToInt().coerceIn(0, 500).toString()
                            carbsText = (result.carbsGrams * ratio).roundToInt().coerceIn(0, 1000).toString()
                            satFatText = (result.saturatedFatGrams * ratio).roundToInt().coerceIn(0, 300).toString()
                            unsatFatText = (result.unsaturatedFatGrams * ratio).roundToInt().coerceIn(0, 300).toString()
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Análisis de CalorIA",
                            style = MaterialTheme.typography.headlineSmall,
                            color = CaloriaInk,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CaloriaGreenContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBeverage) Icons.Filled.LocalCafe else Icons.Filled.Restaurant,
                                    contentDescription = null,
                                    tint = CaloriaGreenDark,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isBeverage) "Bebida" else "Comida",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CaloriaGreenDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    scanState.previewBitmap?.let { bmp ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.6.dp, CaloriaGreenBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Foto analizada",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(156.dp)
                                    .clip(RoundedCornerShape(20.dp))
                            )
                        }
                    }

                    // Portion Grams (Food) OR Volume cm³ + Cup Dimension (Beverage) Interactive Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CaloriaSurfaceTint,
                        border = BorderStroke(1.6.dp, CaloriaGreenBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("portion_grams_scaler_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isBeverage) Icons.Filled.LocalCafe else Icons.Filled.Scale,
                                        contentDescription = null,
                                        tint = CaloriaGreenDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isBeverage) "Volumen de bebida (cm³)" else "Peso de la porción (g)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CaloriaInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (baseAmount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = CaloriaGreenContainer
                                    ) {
                                        Text(
                                            text = if (isBeverage) "Base IA: $baseAmount cm³" else "Base IA: $baseAmount g",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CaloriaGreenDark,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            if (isBeverage && result.containerDescription.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CaloriaWhiteBg,
                                    border = BorderStroke(1.dp, CaloriaGreenBorderSoft),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Recipiente estimado: ${result.containerDescription}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CaloriaGreenDark,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Text(
                                text = if (isBeverage) {
                                    "Puedes ajustar la cantidad en cm³ o tocar un tamaño de taza/pocillo: calorías y macros se actualizan al instante."
                                } else {
                                    "Ajusta los gramos manualmente si conoces el peso real: calorías, proteínas, hidratos y grasas se recalculan al instante."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CaloriaBody
                            )

                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { raw ->
                                    val digits = raw.filter { ch -> ch.isDigit() }.take(4)
                                    amountText = digits
                                    val parsed = digits.toIntOrNull()
                                    if (parsed != null && parsed in 1..5000) {
                                        rescaleMacrosForAmount(parsed)
                                    }
                                },
                                label = {
                                    Text(if (isBeverage) "Cantidad a consumir (cm³)" else "Gramos de la porción")
                                },
                                suffix = {
                                    Text(
                                        text = if (isBeverage) "cm³" else "g",
                                        color = CaloriaGreenDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = caloriaTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("result_portion_grams_input")
                            )

                            if (isBeverage) {
                                CupPresetRow(
                                    selectedCm3 = amountText.toIntOrNull(),
                                    onSelectCm3 = { cm3 ->
                                        amountText = cm3.toString()
                                        rescaleMacrosForAmount(cm3)
                                    }
                                )
                            }

                            if (baseAmount > 0) {
                                val unit = if (isBeverage) "cm³" else "g"
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val currentVal = amountText.toIntOrNull() ?: baseAmount
                                    PortionQuickChip(
                                        label = "-50 $unit",
                                        onClick = {
                                            val next = (currentVal - 50).coerceAtLeast(10)
                                            amountText = next.toString()
                                            rescaleMacrosForAmount(next)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PortionQuickChip(
                                        label = "+50 $unit",
                                        onClick = {
                                            val next = (currentVal + 50).coerceAtMost(5000)
                                            amountText = next.toString()
                                            rescaleMacrosForAmount(next)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PortionQuickChip(
                                        label = "Original ($baseAmount)",
                                        onClick = {
                                            amountText = baseAmount.toString()
                                            rescaleMacrosForAmount(baseAmount)
                                        },
                                        modifier = Modifier.weight(1.35f)
                                    )
                                }
                            }
                        }
                    }

                    // Variant modifiers selector + Recalculate with AI option if modified
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CaloriaCard,
                        border = BorderStroke(1.4.dp, CaloriaGreenBorderSoft),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isBeverage) {
                                    "¿Es sin azúcar, con azúcar o diet?"
                                } else {
                                    "¿Es diet, bajas calorías o descremado?"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = CaloriaGreenDark,
                                fontWeight = FontWeight.Bold
                            )
                            ModifierChipGrid(
                                options = modifierOptions,
                                selected = editableModifiers,
                                onToggle = { opt ->
                                    editableModifiers = toggleNutritionModifier(editableModifiers, opt)
                                }
                            )
                            val modifiersChanged = editableModifiers != result.dietTags.toSet()
                            if (modifiersChanged && scanState.previewBitmap != null) {
                                Button(
                                    onClick = {
                                        val amount = amountText.toIntOrNull()?.takeIf { it in 5..5000 }
                                        onAnalyze(
                                            scanState.previewBitmap,
                                            dishName.ifBlank { result.dishName },
                                            if (isBeverage) ConsumptionType.BEVERAGE else ConsumptionType.FOOD,
                                            amount,
                                            editableModifiers.toList()
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CaloriaGreen,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("recalculate_with_modifiers_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Recalcular con estas opciones", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Nutrition Evaluation Card
                    if (result.coachComment.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = CaloriaCard,
                            border = BorderStroke(1.5.dp, CaloriaGreenBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Resumen nutricional de CalorIA",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CaloriaGreenDark,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = result.coachComment,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CaloriaInk
                                )
                            }
                        }
                    }

                    // AI Health Tip Callout
                    if (result.healthTip.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = CaloriaGreenContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.5.dp, CaloriaGreenBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scan_health_tip_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Spa,
                                    contentDescription = "Consejo de salud",
                                    tint = CaloriaGreenDark,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "Consejo de salud de CalorIA",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CaloriaGreenDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = result.healthTip,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CaloriaInk
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = dishName,
                        onValueChange = { dishName = it.take(120) },
                        label = { Text(if (isBeverage) "Nombre de la bebida" else "Nombre del plato") },
                        singleLine = true,
                        colors = caloriaTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = caloriesText,
                            onValueChange = { caloriesText = it.filter { ch -> ch.isDigit() }.take(5) },
                            label = { Text("Calorías (kcal)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = caloriaTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = proteinText,
                            onValueChange = { proteinText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Proteína (g)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = caloriaTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = carbsText,
                            onValueChange = { carbsText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Hidratos (g)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = caloriaTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = satFatText,
                            onValueChange = { satFatText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("G. sat. (g)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = caloriaTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unsatFatText,
                            onValueChange = { unsatFatText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("G. insat. (g)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = caloriaTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (result.ingredients.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Ingredientes detectados",
                                style = MaterialTheme.typography.labelMedium,
                                color = CaloriaBody
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                result.ingredients.forEach { ingredient ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = CaloriaSurfaceTint,
                                        border = BorderStroke(1.dp, CaloriaGreenBorderSoft)
                                    ) {
                                        Text(
                                            text = ingredient,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CaloriaInk,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isSaving,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.4.dp, CaloriaGreenBorder),
                            modifier = Modifier.weight(1f).height(52.dp)
                        ) {
                            Text("Descartar", color = CaloriaInk)
                        }
                        Button(
                            onClick = {
                                val parsedVal = amountText.toIntOrNull()?.coerceIn(0, 5000) ?: baseAmount
                                val grams = if (!isBeverage) parsedVal else 0
                                val cm3 = if (isBeverage) parsedVal else 0
                                val cals = caloriesText.toIntOrNull()?.coerceIn(0, 10000) ?: result.calories
                                val prot = proteinText.toIntOrNull()?.coerceIn(0, 500) ?: result.proteinGrams
                                val carbs = carbsText.toIntOrNull()?.coerceIn(0, 1000) ?: result.carbsGrams
                                val satFat = satFatText.toIntOrNull()?.coerceIn(0, 300) ?: result.saturatedFatGrams
                                val unsatFat = unsatFatText.toIntOrNull()?.coerceIn(0, 300) ?: result.unsaturatedFatGrams
                                val totalFat = (satFat + unsatFat).coerceIn(0, 500)
                                onConfirmSave(
                                    dishName.ifBlank { result.dishName },
                                    result.ingredients,
                                    isBeverage,
                                    grams,
                                    cm3,
                                    editableModifiers.toList(),
                                    cals,
                                    prot,
                                    carbs,
                                    totalFat,
                                    satFat,
                                    unsatFat,
                                    result.coachPersona,
                                    result.coachComment,
                                    result.healthTip,
                                    scanState.previewBitmap
                                )
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CaloriaGreen,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(52.dp)
                                .testTag("confirm_save_dish_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isBeverage) "Registrar Bebida" else "Registrar Plato", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                is ScanUiState.Idle -> Unit
            }
        }
    }
}

@Composable
private fun PortionQuickChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, CaloriaGreenBorder),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CaloriaWhiteBg,
            contentColor = CaloriaGreenDark
        ),
        modifier = modifier.height(38.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualMealModalSheet(
    isSaving: Boolean,
    estimateState: ManualEstimateState,
    onEstimateByAmount: (dishName: String, isBeverage: Boolean, amount: Int, dietModifiers: List<String>) -> Unit,
    onClearEstimate: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        dishName: String,
        ingredients: List<String>,
        isBeverage: Boolean,
        portionGrams: Int,
        volumeCm3: Int,
        dietTags: List<String>,
        calories: Int,
        protein: Int,
        carbs: Int,
        saturatedFat: Int,
        unsaturatedFat: Int,
        coachComment: String,
        healthTip: String,
        usedAi: Boolean
    ) -> Unit
) {
    var isBeverage by remember { mutableStateOf(false) }
    var dishName by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("250") }
    var selectedModifiers by remember { mutableStateOf<Set<String>>(emptySet()) }
    var caloriesText by remember { mutableStateOf("") }
    var proteinText by remember { mutableStateOf("") }
    var carbsText by remember { mutableStateOf("") }
    var satFatText by remember { mutableStateOf("") }
    var unsatFatText by remember { mutableStateOf("") }
    var lastAiResult by remember { mutableStateOf<DishScanResult?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val availableModifiers = if (isBeverage) {
        NutritionModifierCatalog.beverageOptions
    } else {
        NutritionModifierCatalog.foodOptions
    }

    LaunchedEffect(estimateState) {
        if (estimateState is ManualEstimateState.Ready) {
            val res = estimateState.result
            lastAiResult = res
            val baseVal = if (res.isBeverage) res.volumeCm3 else res.portionGrams
            if (baseVal > 0) amountText = baseVal.toString()
            caloriesText = res.calories.toString()
            proteinText = res.proteinGrams.toString()
            carbsText = res.carbsGrams.toString()
            satFatText = res.saturatedFatGrams.toString()
            unsatFatText = res.unsaturatedFatGrams.toString()
            validationError = null
        }
    }

    fun rescaleFromAiBase(newAmount: Int) {
        val base = lastAiResult ?: return
        val baseAmt = if (base.isBeverage) base.volumeCm3 else base.portionGrams
        if (baseAmt > 0 && newAmount > 0) {
            val ratio = newAmount.toDouble() / baseAmt.toDouble()
            caloriesText = (base.calories * ratio).roundToInt().coerceIn(0, 10000).toString()
            proteinText = (base.proteinGrams * ratio).roundToInt().coerceIn(0, 500).toString()
            carbsText = (base.carbsGrams * ratio).roundToInt().coerceIn(0, 1000).toString()
            satFatText = (base.saturatedFatGrams * ratio).roundToInt().coerceIn(0, 300).toString()
            unsatFatText = (base.unsaturatedFatGrams * ratio).roundToInt().coerceIn(0, 300).toString()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            onClearEstimate()
            onDismiss()
        },
        containerColor = CaloriaWhiteBg,
        contentColor = CaloriaInk
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Calcular por gramos / cm³",
                style = MaterialTheme.typography.headlineSmall,
                color = CaloriaInk,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Elige si es comida o bebida, selecciona variantes como sin azúcar o diet, e ingresa la cantidad para calcular con IA o manualmente.",
                style = MaterialTheme.typography.bodyMedium,
                color = CaloriaBody
            )

            // Food vs Beverage Toggle
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    onClick = {
                        if (isBeverage) {
                            isBeverage = false
                            selectedModifiers = emptySet()
                            amountText = "250"
                            lastAiResult = null
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (!isBeverage) CaloriaGreen else CaloriaSurfaceTint,
                    border = BorderStroke(1.4.dp, if (!isBeverage) CaloriaGreenDark else CaloriaGreenBorderSoft),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("manual_type_food")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Filled.Restaurant,
                            contentDescription = null,
                            tint = if (!isBeverage) Color.White else CaloriaGreenDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Comida (g)",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!isBeverage) Color.White else CaloriaInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    onClick = {
                        if (!isBeverage) {
                            isBeverage = true
                            selectedModifiers = emptySet()
                            amountText = "200"
                            lastAiResult = null
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isBeverage) CaloriaGreen else CaloriaSurfaceTint,
                    border = BorderStroke(1.4.dp, if (isBeverage) CaloriaGreenDark else CaloriaGreenBorderSoft),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("manual_type_beverage")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Filled.LocalCafe,
                            contentDescription = null,
                            tint = if (isBeverage) Color.White else CaloriaGreenDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Bebida (cm³)",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isBeverage) Color.White else CaloriaInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            OutlinedTextField(
                value = dishName,
                onValueChange = {
                    dishName = it.take(120)
                    validationError = null
                },
                label = { Text(if (isBeverage) "¿Qué bebida consumiste?" else "¿Qué comida consumiste?") },
                placeholder = {
                    Text(
                        if (isBeverage) {
                            "Ej. Café con leche, jugo de naranja, gaseosa..."
                        } else {
                            "Ej. Tostada con queso crema y mermelada, pollo..."
                        }
                    )
                },
                singleLine = true,
                colors = caloriaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_dish_name_input")
            )

            // Sugar / Diet / Low-cal Modifiers
            Text(
                text = if (isBeverage) {
                    "Opciones de bebida (azúcar, diet, leche...)"
                } else {
                    "Opciones de comida (diet, bajas calorías, descremado...)"
                },
                style = MaterialTheme.typography.labelMedium,
                color = CaloriaGreenDark,
                fontWeight = FontWeight.Bold
            )
            ModifierChipGrid(
                options = availableModifiers,
                selected = selectedModifiers,
                onToggle = { opt ->
                    selectedModifiers = toggleNutritionModifier(selectedModifiers, opt)
                }
            )

            // Amount + AI Auto-Calculate Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CaloriaSurfaceTint,
                border = BorderStroke(1.4.dp, CaloriaGreenBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isBeverage) {
                        CupPresetRow(
                            selectedCm3 = amountText.toIntOrNull(),
                            onSelectCm3 = { cm3 ->
                                amountText = cm3.toString()
                                rescaleFromAiBase(cm3)
                            }
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { raw ->
                                val digits = raw.filter { ch -> ch.isDigit() }.take(4)
                                amountText = digits
                                validationError = null
                                val parsed = digits.toIntOrNull()
                                if (parsed != null && parsed in 1..5000) {
                                    rescaleFromAiBase(parsed)
                                }
                            },
                            label = { Text(if (isBeverage) "Cantidad (cm³)" else "Porción (g)") },
                            suffix = {
                                Text(
                                    text = if (isBeverage) "cm³" else "g",
                                    color = CaloriaGreenDark,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = caloriaTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_portion_grams_input")
                        )

                        Button(
                            onClick = {
                                val amt = amountText.toIntOrNull()
                                if (dishName.isBlank() || amt == null || amt < 5) {
                                    validationError = if (isBeverage) {
                                        "Escribe la bebida y una cantidad válida en cm³ (mín. 5 cm³)."
                                    } else {
                                        "Escribe el plato y una cantidad válida en gramos (mín. 5 g)."
                                    }
                                } else {
                                    validationError = null
                                    onEstimateByAmount(
                                        dishName.trim(),
                                        isBeverage,
                                        amt,
                                        selectedModifiers.toList()
                                    )
                                }
                            },
                            enabled = estimateState !is ManualEstimateState.Estimating && !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CaloriaGreen,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(54.dp)
                                .testTag("manual_calculate_by_grams_button")
                        ) {
                            if (estimateState is ManualEstimateState.Estimating) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Calculando...", style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Calcular con IA", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (lastAiResult != null) {
                        val unit = if (isBeverage) "cm³" else "g"
                        Text(
                            text = "Calculado automáticamente para ${amountText} $unit. Si ajustas la cantidad, todo se recalcula en vivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CaloriaGreenDark,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (estimateState is ManualEstimateState.Error) {
                        Text(
                            text = estimateState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = HeatmapRed
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it.filter { ch -> ch.isDigit() }.take(5); validationError = null },
                    label = { Text("Calorías (kcal)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = caloriaTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = { proteinText = it.filter { ch -> ch.isDigit() }.take(3); validationError = null },
                    label = { Text("Proteína (g)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = caloriaTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Hidratos y grasas (opcional)",
                style = MaterialTheme.typography.labelMedium,
                color = CaloriaGreenDark,
                fontWeight = FontWeight.SemiBold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = carbsText,
                    onValueChange = { carbsText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Hidratos (g)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = caloriaTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = satFatText,
                    onValueChange = { satFatText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("G. sat. (g)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = caloriaTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unsatFatText,
                    onValueChange = { unsatFatText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("G. insat. (g)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = caloriaTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            if (validationError != null) {
                Text(validationError.orEmpty(), color = HeatmapRed, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val amt = amountText.toIntOrNull()?.coerceIn(0, 5000) ?: 0
                    val grams = if (!isBeverage) amt else 0
                    val cm3 = if (isBeverage) amt else 0
                    val cals = caloriesText.toIntOrNull()
                    val prot = proteinText.toIntOrNull() ?: 0
                    val carbs = carbsText.toIntOrNull() ?: 0
                    val satFat = satFatText.toIntOrNull() ?: 0
                    val unsatFat = unsatFatText.toIntOrNull() ?: 0
                    if (dishName.isBlank() || cals == null) {
                        validationError = "Ingresa el nombre y calcula o escribe las calorías."
                    } else {
                        val ai = lastAiResult
                        onSave(
                            dishName.trim(),
                            ai?.ingredients.orEmpty(),
                            isBeverage,
                            grams,
                            cm3,
                            selectedModifiers.toList(),
                            cals.coerceIn(0, 10000),
                            prot.coerceIn(0, 500),
                            carbs.coerceIn(0, 1000),
                            satFat.coerceIn(0, 300),
                            unsatFat.coerceIn(0, 300),
                            ai?.coachComment.orEmpty(),
                            ai?.healthTip.orEmpty(),
                            ai != null
                        )
                    }
                },
                enabled = !isSaving && estimateState !is ManualEstimateState.Estimating,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CaloriaGreen, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("manual_save_meal_button")
            ) {
                Text(if (isBeverage) "Guardar bebida" else "Guardar comida", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivitySyncModalSheet(
    weightKg: Double,
    todaySteps: Int,
    todayBonusCalories: Int,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSyncActivity: (stepsToAdd: Int, extraWorkoutCalories: Int, summaryLabel: String) -> Unit
) {
    val context = LocalContext.current
    val stepManager = remember(context) { StepCounterManager(context) }

    var hasActivityPerm by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasActivityPerm = granted
    }

    var sensorSteps by remember { mutableIntStateOf(0) }
    LaunchedEffect(hasActivityPerm) {
        if (hasActivityPerm && stepManager.hasHardwareStepSensor) {
            stepManager.observeHardwareSteps().collect { count ->
                sensorSteps = count
            }
        }
    }

    var customStepsSlider by remember { mutableFloatStateOf(3000f) }
    val previewSteps = customStepsSlider.roundToInt()
    val previewBonus = NutritionCalculator.estimateCaloriesFromSteps(previewSteps, weightKg)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CaloriaWhiteBg,
        contentColor = CaloriaInk
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.DirectionsRun,
                    contentDescription = null,
                    tint = CaloriaGreen,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sincronizar Pasos y Actividad", style = MaterialTheme.typography.headlineSmall, color = CaloriaInk)
            }

            Text(
                text = "Hoy llevas $todaySteps pasos (+$todayBonusCalories kcal extra). Cada paso o entrenamiento cuida tu corazón y amplía tu meta diaria de energía.",
                style = MaterialTheme.typography.bodyMedium,
                color = CaloriaBody
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CaloriaCard,
                border = BorderStroke(1.4.dp, CaloriaGreenBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.Sensors,
                            contentDescription = null,
                            tint = CaloriaGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Sensor de pasos del dispositivo",
                                style = MaterialTheme.typography.titleSmall,
                                color = CaloriaInk
                            )
                            Text(
                                text = when {
                                    !stepManager.hasHardwareStepSensor -> "Sensor físico no disponible en este dispositivo"
                                    !hasActivityPerm -> "Concede permiso para leer tus pasos reales"
                                    else -> "$sensorSteps pasos nuevos detectados"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CaloriaBody
                            )
                        }
                    }

                    if (stepManager.hasHardwareStepSensor && !hasActivityPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        TextButton(onClick = { permLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION) }) {
                            Text("Activar", color = CaloriaGreenDark, fontWeight = FontWeight.Bold)
                        }
                    } else if (sensorSteps > 0) {
                        TextButton(
                            onClick = {
                                onSyncActivity(sensorSteps, 0, "$sensorSteps pasos desde sensor")
                                onDismiss()
                            }
                        ) {
                            Text("Sumar", color = CaloriaGreenDark, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Text(
                text = "Accesos rápidos de actividad",
                style = MaterialTheme.typography.labelLarge,
                color = CaloriaGreenDark,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ActivityPresetChip(
                    icon = Icons.Filled.DirectionsWalk,
                    title = "Caminata",
                    detail = "+3,500 pasos",
                    onClick = {
                        onSyncActivity(3500, 0, "Caminata (+3,500 pasos)")
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                ActivityPresetChip(
                    icon = Icons.Filled.FitnessCenter,
                    title = "Pesas 45m",
                    detail = "+240 kcal",
                    onClick = {
                        onSyncActivity(1200, 240, "Entrenamiento de fuerza 45 min")
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                ActivityPresetChip(
                    icon = Icons.Filled.LocalFireDepartment,
                    title = "Cardio 30m",
                    detail = "+320 kcal",
                    onClick = {
                        onSyncActivity(3800, 160, "Cardio intenso 30 min")
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CaloriaCard,
                border = BorderStroke(1.4.dp, CaloriaGreenBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Agregar pasos manualmente", style = MaterialTheme.typography.titleSmall, color = CaloriaInk)
                        Text(
                            text = "+$previewSteps pasos (+$previewBonus kcal)",
                            style = MaterialTheme.typography.labelLarge,
                            color = CaloriaGreenDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = customStepsSlider,
                        onValueChange = { customStepsSlider = it },
                        valueRange = 500f..15000f,
                        steps = 28,
                        colors = SliderDefaults.colors(
                            thumbColor = CaloriaGreen,
                            activeTrackColor = CaloriaGreen,
                            inactiveTrackColor = CaloriaGreenContainer
                        )
                    )
                }
            }

            Button(
                onClick = {
                    onSyncActivity(previewSteps, 0, "+$previewSteps pasos sincronizados")
                    onDismiss()
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CaloriaGreen, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_sync_steps_button")
            ) {
                Text("Sumar +$previewBonus kcal al día", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ActivityPresetChip(
    icon: ImageVector,
    title: String,
    detail: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = CaloriaCard,
        border = BorderStroke(1.4.dp, CaloriaGreenBorder),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
        ) {
            Icon(icon, contentDescription = title, tint = CaloriaGreen, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, color = CaloriaInk, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.labelSmall, color = CaloriaGreenDark)
        }
    }
}

@Composable
fun caloriaTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CaloriaGreen,
    unfocusedBorderColor = CaloriaGreenBorderSoft,
    focusedLabelColor = CaloriaGreenDark,
    unfocusedLabelColor = CaloriaBody,
    cursorColor = CaloriaGreen,
    focusedTextColor = CaloriaInk,
    unfocusedTextColor = CaloriaInk,
    focusedContainerColor = CaloriaWhiteBg,
    unfocusedContainerColor = CaloriaWhiteBg
)
