package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.firebase.signOutUser
import com.example.model.CoachPersona
import com.example.model.ConsumptionType
import com.example.ui.components.ActivitySyncModalSheet
import com.example.ui.components.ManualMealModalSheet
import com.example.ui.components.ScanResultModalSheet
import com.example.ui.components.ScanSourceSheet
import com.example.ui.screens.AnualScreen
import com.example.ui.screens.CuerpoScreen
import com.example.ui.screens.HoyScreen
import com.example.ui.screens.MensualScreen
import com.example.ui.theme.CaloriaBody
import com.example.ui.theme.CaloriaGreen
import com.example.ui.theme.CaloriaGreenBorder
import com.example.ui.theme.CaloriaGreenContainer
import com.example.ui.theme.CaloriaGreenDark
import com.example.ui.theme.CaloriaInk
import com.example.ui.theme.CaloriaWhiteBg
import com.example.ui.theme.HeatmapRed
import com.example.viewmodel.DataLoadState
import com.example.viewmodel.MrCaloriasViewModel
import com.example.viewmodel.ScanUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOY("Hoy", Icons.Filled.Spa, Icons.Outlined.Spa),
    MENSUAL("Mensual", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    ANUAL("Anual", Icons.Filled.WorkspacePremium, Icons.Outlined.WorkspacePremium),
    CUERPO("Cuerpo", Icons.Filled.AccessibilityNew, Icons.Outlined.AccessibilityNew)
}

@Composable
fun MainAppScreen(
    viewModel: MrCaloriasViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val manualEstimateState by viewModel.manualEstimateState.collectAsStateWithLifecycle()
    val bodyIndexState by viewModel.bodyIndexState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(AppTab.HOY) }
    var showSourceSheet by remember { mutableStateOf(false) }
    var showManualSheet by remember { mutableStateOf(false) }
    var showActivitySheet by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingDishHint by remember { mutableStateOf("") }
    var pendingConsumptionType by remember { mutableStateOf(ConsumptionType.AUTO) }
    var pendingManualAmount by remember { mutableStateOf<Int?>(null) }
    var pendingDietModifiers by remember { mutableStateOf<List<String>>(emptyList()) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Back navigation from secondary tabs returns to Hoy
    BackHandler(enabled = selectedTab != AppTab.HOY) {
        selectedTab = AppTab.HOY
    }

    fun decodeAndPrepareScan(uri: Uri) {
        val hintForPhoto = pendingDishHint
        val typeForPhoto = pendingConsumptionType
        val amountForPhoto = pendingManualAmount
        val modifiersForPhoto = pendingDietModifiers
        pendingDishHint = ""
        pendingConsumptionType = ConsumptionType.AUTO
        pendingManualAmount = null
        pendingDietModifiers = emptyList()
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                decodeSampledBitmap(context, uri, maxDimension = 1280)
            }
            if (bitmap != null) {
                viewModel.prepareDishScan(
                    bitmap = bitmap,
                    initialHint = hintForPhoto,
                    initialConsumptionType = typeForPhoto,
                    initialManualAmount = amountForPhoto,
                    initialDietModifiers = modifiersForPhoto
                )
            } else {
                snackbarHostState.showSnackbar("No se pudo leer la imagen seleccionada.")
            }
        }
    }

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            decodeAndPrepareScan(uri)
        }
    }

    // Camera capture via FileProvider temp URI
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            decodeAndPrepareScan(uri)
        }
    }

    fun launchCameraCapture() {
        val tempUri = createTempDishUri(context)
        if (tempUri != null) {
            pendingCameraUri = tempUri
            takePictureLauncher.launch(tempUri)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("No se pudo abrir la cámara temporalmente.")
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Necesitas permitir la cámara para tomar foto del plato, o usa Subir Imagen.")
            }
        }
    }

    val currentUser = Firebase.auth.currentUser

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CaloriaWhiteBg)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = CaloriaWhiteBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    Column {
                        HorizontalDivider(thickness = 1.6.dp, color = CaloriaGreenBorder)
                        NavigationBar(
                            containerColor = CaloriaWhiteBg,
                            contentColor = CaloriaInk,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            AppTab.entries.forEach { tab ->
                                val isSelected = selectedTab == tab
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CaloriaGreenDark,
                                        selectedTextColor = CaloriaGreenDark,
                                        indicatorColor = CaloriaGreenContainer,
                                        unselectedIconColor = CaloriaBody,
                                        unselectedTextColor = CaloriaBody
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = CaloriaWhiteBg,
                        contentColor = CaloriaInk,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        AppTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CaloriaGreenDark,
                                    selectedTextColor = CaloriaGreenDark,
                                    indicatorColor = CaloriaGreenContainer,
                                    unselectedIconColor = CaloriaBody,
                                    unselectedTextColor = CaloriaBody
                                ),
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .border(
                            width = 2.dp,
                            color = CaloriaGreenBorder,
                            shape = RoundedCornerShape(24.dp)
                        )
                        .background(CaloriaWhiteBg, RoundedCornerShape(24.dp))
                ) {
                    when (val state = dashboardState) {
                        is DataLoadState.Loading -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                CircularProgressIndicator(color = CaloriaGreen, modifier = Modifier.size(40.dp))
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Preparando tu espacio de CalorIA...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CaloriaBody
                                )
                            }
                        }

                        is DataLoadState.Error -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp)
                            ) {
                                Text(
                                    text = "No pudimos conectar con tus datos",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = HeatmapRed
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CaloriaBody
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        signOutUser(credentialManager, scope, onSignedOut)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CaloriaGreen,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("Volver a iniciar sesión")
                                }
                            }
                        }

                        is DataLoadState.Success -> {
                            val dashboard = state.data
                            val contentModifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 680.dp)

                            when (selectedTab) {
                                AppTab.HOY -> HoyScreen(
                                    dashboard = dashboard,
                                    onPokeMascot = viewModel::pokeMascot,
                                    onNextHealthTip = viewModel::nextHealthTip,
                                    onScanDishClick = { showSourceSheet = true },
                                    onManualAddClick = { showManualSheet = true },
                                    onSyncStepsClick = { showActivitySheet = true },
                                    onDeleteMeal = viewModel::deleteMeal,
                                    modifier = contentModifier
                                )

                                AppTab.MENSUAL -> MensualScreen(
                                    summary = dashboard.monthlySummary,
                                    todayKey = dashboard.todayKey,
                                    modifier = contentModifier
                                )

                                AppTab.ANUAL -> AnualScreen(
                                    stats = dashboard.annualVault,
                                    modifier = contentModifier
                                )

                                AppTab.CUERPO -> CuerpoScreen(
                                    profile = dashboard.profile,
                                    bodyIndexState = bodyIndexState,
                                    userDisplayName = currentUser?.displayName,
                                    userEmail = currentUser?.email,
                                    isSaving = isSaving,
                                    onRequestBodyIndex = viewModel::calculateBodyIndex,
                                    onSaveBodyProfile = viewModel::saveBodyProfile,
                                    onSignOutClick = {
                                        signOutUser(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onSignOutComplete = onSignedOut
                                        )
                                    },
                                    modifier = contentModifier
                                )
                            }

                            // Modal Bottom Sheets
                            if (showSourceSheet) {
                                ScanSourceSheet(
                                    onDismiss = { showSourceSheet = false },
                                    onTakePhotoClick = { hint, type, amount, modifiers ->
                                        pendingDishHint = hint
                                        pendingConsumptionType = type
                                        pendingManualAmount = amount
                                        pendingDietModifiers = modifiers
                                        showSourceSheet = false
                                        val hasCamera = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasCamera) {
                                            launchCameraCapture()
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    onPickFromGalleryClick = { hint, type, amount, modifiers ->
                                        pendingDishHint = hint
                                        pendingConsumptionType = type
                                        pendingManualAmount = amount
                                        pendingDietModifiers = modifiers
                                        showSourceSheet = false
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(
                                                ActivityResultContracts.PickVisualMedia.ImageOnly
                                            )
                                        )
                                    },
                                    onManualEntryClick = {
                                        showSourceSheet = false
                                        showManualSheet = true
                                    }
                                )
                            }

                            if (showManualSheet) {
                                ManualMealModalSheet(
                                    isSaving = isSaving,
                                    estimateState = manualEstimateState,
                                    onEstimateByAmount = viewModel::estimateManualDishByAmount,
                                    onClearEstimate = viewModel::resetManualEstimate,
                                    onDismiss = { showManualSheet = false },
                                    onSave = { name, ingredients, isBeverage, portionGrams, volumeCm3, dietTags, cals, prot, carbs, satFat, unsatFat, comment, healthTip, usedAi ->
                                        showManualSheet = false
                                        viewModel.saveScannedOrManualMeal(
                                            dishName = name,
                                            ingredients = ingredients,
                                            isBeverage = isBeverage,
                                            portionGrams = portionGrams,
                                            volumeCm3 = volumeCm3,
                                            dietTags = dietTags,
                                            calories = cals,
                                            proteinGrams = prot,
                                            carbsGrams = carbs,
                                            fatGrams = (satFat + unsatFat).coerceIn(0, 500),
                                            saturatedFatGrams = satFat,
                                            unsaturatedFatGrams = unsatFat,
                                            coachPersona = CoachPersona.DEFAULT,
                                            coachComment = comment,
                                            healthTip = healthTip,
                                            scannedWithAi = usedAi
                                        )
                                    }
                                )
                            }

                            if (showActivitySheet) {
                                ActivitySyncModalSheet(
                                    weightKg = dashboard.profile.weightKg,
                                    todaySteps = dashboard.todaySteps,
                                    todayBonusCalories = dashboard.todayBonusCalories,
                                    isSaving = isSaving,
                                    onDismiss = { showActivitySheet = false },
                                    onSyncActivity = viewModel::syncActivity
                                )
                            }

                            if (scanState !is ScanUiState.Idle) {
                                ScanResultModalSheet(
                                    scanState = scanState,
                                    isSaving = isSaving,
                                    onDismiss = viewModel::dismissScanSheet,
                                    onChangePhoto = {
                                        viewModel.dismissScanSheet()
                                        showSourceSheet = true
                                    },
                                    onAnalyze = { bmp, hint, type, amount, modifiers ->
                                        viewModel.scanDishBitmap(bmp, hint, type, amount, modifiers)
                                    },
                                    onRetry = { bmp, hint, type, amount, modifiers ->
                                        viewModel.scanDishBitmap(bmp, hint, type, amount, modifiers)
                                    },
                                    onConfirmSave = { dish, ingredients, isBeverage, portionGrams, volumeCm3, dietTags, cals, prot, carbs, fat, satFat, unsatFat, coach, comment, healthTip, photoBitmap ->
                                        viewModel.saveScannedOrManualMeal(
                                            dishName = dish,
                                            ingredients = ingredients,
                                            isBeverage = isBeverage,
                                            portionGrams = portionGrams,
                                            volumeCm3 = volumeCm3,
                                            dietTags = dietTags,
                                            calories = cals,
                                            proteinGrams = prot,
                                            carbsGrams = carbs,
                                            fatGrams = fat,
                                            saturatedFatGrams = satFat,
                                            unsaturatedFatGrams = unsatFat,
                                            coachPersona = coach,
                                            coachComment = comment,
                                            healthTip = healthTip,
                                            scannedWithAi = true,
                                            photoBitmap = photoBitmap
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun createTempDishUri(context: Context): Uri? {
    return try {
        val dir = File(context.cacheDir, "dish_photos").apply { mkdirs() }
        val file = File(dir, "dish_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (_: Exception) {
        null
    }
}

private fun decodeSampledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val rawWidth = bounds.outWidth
        val rawHeight = bounds.outHeight
        if (rawWidth <= 0 || rawHeight <= 0) return null

        var sampleSize = 1
        while (rawWidth / sampleSize > maxDimension * 2 || rawHeight / sampleSize > maxDimension * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    } catch (_: Exception) {
        null
    }
}
