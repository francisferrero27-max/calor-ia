package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DishScannerService
import com.example.data.MrCaloriasRepository
import com.example.model.AnnualVaultStats
import com.example.model.CoachHumorEngine
import com.example.model.CoachPersona
import com.example.model.ConsumptionType
import com.example.model.DailyActivity
import com.example.model.DailyBattleCell
import com.example.model.DateKeys
import com.example.model.DayHeatmapStatus
import com.example.model.DishScanResult
import com.example.model.FitnessGoal
import com.example.model.HealthAdvice
import com.example.model.HealthAdvisorEngine
import com.example.model.MascotReaction
import com.example.model.MealEntry
import com.example.model.MonthlyBattleSummary
import com.example.model.NutritionCalculator
import com.example.model.Somatotype
import com.example.model.UserProfile
import com.example.util.MealPhotoCodec
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val TAG = "CalorIaVM"

sealed interface DataLoadState<out T> {
    data object Loading : DataLoadState<Nothing>
    data class Success<T>(val data: T) : DataLoadState<T>
    data class Error(val message: String) : DataLoadState<Nothing>
}

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class PreviewConfirm(
        val previewBitmap: Bitmap,
        val initialHint: String = "",
        val initialConsumptionType: ConsumptionType = ConsumptionType.AUTO,
        val initialManualAmount: Int? = null,
        val initialDietModifiers: List<String> = emptyList()
    ) : ScanUiState
    data class Scanning(val previewBitmap: Bitmap?) : ScanUiState
    data class ResultReady(val result: DishScanResult, val previewBitmap: Bitmap?) : ScanUiState
    data class Error(
        val message: String,
        val previewBitmap: Bitmap?,
        val dishHint: String = "",
        val consumptionType: ConsumptionType = ConsumptionType.AUTO,
        val manualAmount: Int? = null,
        val dietModifiers: List<String> = emptyList()
    ) : ScanUiState
}

sealed interface ManualEstimateState {
    data object Idle : ManualEstimateState
    data object Estimating : ManualEstimateState
    data class Ready(val result: DishScanResult) : ManualEstimateState
    data class Error(val message: String) : ManualEstimateState
}

sealed interface BodyIndexUiState {
    data object Loading : BodyIndexUiState
    data class Success(val value: Double) : BodyIndexUiState
    data class Error(val message: String) : BodyIndexUiState
}

data class AppDashboardState(
    val profile: UserProfile,
    val todayKey: String,
    val todayMeals: List<MealEntry>,
    val todayCalories: Int,
    val todayProtein: Int,
    val todayCarbs: Int,
    val todaySaturatedFat: Int,
    val todayUnsaturatedFat: Int,
    val baseCalorieGoal: Int,
    val todayBonusCalories: Int,
    val effectiveCalorieBudget: Int,
    val proteinGoal: Int,
    val carbsGoal: Int,
    val saturatedFatLimit: Int,
    val unsaturatedFatGoal: Int,
    val todaySteps: Int,
    val todayActivitySummary: String,
    val mascotReaction: MascotReaction,
    val dailyHealthAdvice: HealthAdvice,
    val monthlySummary: MonthlyBattleSummary,
    val annualVault: AnnualVaultStats
)

class MrCaloriasViewModel(
    private val repository: MrCaloriasRepository,
    private val scannerService: DishScannerService,
    private val currentUserId: String
) : ViewModel() {

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    private val _manualEstimateState = MutableStateFlow<ManualEstimateState>(ManualEstimateState.Idle)
    val manualEstimateState: StateFlow<ManualEstimateState> = _manualEstimateState.asStateFlow()

    private val _bodyIndexState = MutableStateFlow<BodyIndexUiState>(BodyIndexUiState.Loading)
    val bodyIndexState: StateFlow<BodyIndexUiState> = _bodyIndexState.asStateFlow()
    private var bodyIndexJob: Job? = null
    private var lastBodyIndexKey: Triple<Int, Int, Int>? = null

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _latestManualReaction = MutableStateFlow<Pair<String?, Int>>(null to 0)
    private val _healthTipIndex = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            repository.ensureInitialProfile(currentUserId).onFailure { err ->
                Log.w(TAG, "Initial profile bootstrap warning", err)
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable, fallback: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, fallback, rootError)
        return rootError.localizedMessage ?: fallback
    }

    private val profileFlow: StateFlow<DataLoadState<UserProfile>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, DataLoadState<UserProfile>> { profile ->
                DataLoadState.Success(profile ?: UserProfile(userId = currentUserId))
            }
            .catch { error ->
                val message = unwrapFirestoreError(error, "No se pudo cargar tu perfil.")
                emit(DataLoadState.Error(message))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataLoadState.Loading
            )

    private val mealsFlow: StateFlow<DataLoadState<List<MealEntry>>> =
        repository.observeMeals(currentUserId)
            .map<List<MealEntry>, DataLoadState<List<MealEntry>>> { DataLoadState.Success(it) }
            .catch { error ->
                val message = unwrapFirestoreError(error, "No se pudieron cargar tus comidas.")
                emit(DataLoadState.Error(message))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataLoadState.Loading
            )

    private val activitiesFlow: StateFlow<DataLoadState<List<DailyActivity>>> =
        repository.observeDailyActivities(currentUserId)
            .map<List<DailyActivity>, DataLoadState<List<DailyActivity>>> { DataLoadState.Success(it) }
            .catch { error ->
                val message = unwrapFirestoreError(error, "No se pudo cargar tu actividad física.")
                emit(DataLoadState.Error(message))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataLoadState.Loading
            )

    val dashboardState: StateFlow<DataLoadState<AppDashboardState>> = combine(
        profileFlow,
        mealsFlow,
        activitiesFlow,
        _latestManualReaction,
        _healthTipIndex
    ) { profileState, mealsState, activitiesState, latestReaction, tipIndex ->
        when {
            profileState is DataLoadState.Error -> DataLoadState.Error(profileState.message)
            mealsState is DataLoadState.Error -> DataLoadState.Error(mealsState.message)
            activitiesState is DataLoadState.Error -> DataLoadState.Error(activitiesState.message)
            profileState is DataLoadState.Loading ||
                mealsState is DataLoadState.Loading ||
                activitiesState is DataLoadState.Loading -> DataLoadState.Loading
            else -> {
                val profile = (profileState as DataLoadState.Success).data
                val meals = (mealsState as DataLoadState.Success).data
                val activities = (activitiesState as DataLoadState.Success).data
                DataLoadState.Success(
                    buildDashboard(
                        profile = profile,
                        allMeals = meals,
                        allActivities = activities,
                        forcedComment = latestReaction.first,
                        pulseKey = latestReaction.second,
                        tipIndex = tipIndex
                    )
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DataLoadState.Loading
    )

    private fun buildDashboard(
        profile: UserProfile,
        allMeals: List<MealEntry>,
        allActivities: List<DailyActivity>,
        forcedComment: String?,
        pulseKey: Int,
        tipIndex: Int
    ): AppDashboardState {
        val todayKey = DateKeys.todayKey()
        val currentYear = DateKeys.currentYear()
        val baseCalGoal = profile.dailyCalorieGoal.toInt().coerceAtLeast(1000)
        val proteinGoal = profile.dailyProteinGoal.toInt().coerceAtLeast(30)

        val activitiesByDate = allActivities.associateBy { it.dateKey }
        val mealsByDate = allMeals.groupBy { it.dateKey }

        val todayMeals = (mealsByDate[todayKey] ?: emptyList())
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        val todayCalories = todayMeals.sumOf { it.calories.toInt() }
        val todayProtein = todayMeals.sumOf { it.proteinGrams.toInt() }
        val todayCarbs = todayMeals.sumOf { it.carbsGrams.toInt() }
        val todaySaturatedFat = todayMeals.sumOf { it.effectiveSaturatedFat }
        val todayUnsaturatedFat = todayMeals.sumOf { it.effectiveUnsaturatedFat }
        val todayActivity = activitiesByDate[todayKey]
        val todayBonus = todayActivity?.bonusCalories?.toInt() ?: 0
        val todaySteps = todayActivity?.steps?.toInt() ?: 0
        val effectiveGoal = baseCalGoal + todayBonus

        val (carbsGoal, satFatLimit, unsatFatGoal) = NutritionCalculator.computeMacroTargets(
            dailyCalories = effectiveGoal,
            dailyProteinGrams = proteinGoal
        )

        val latestMeal = todayMeals.firstOrNull()
        val commentToUse = CoachHumorEngine.sanitizeStoredComment(forcedComment)
            ?: CoachHumorEngine.sanitizeStoredComment(latestMeal?.coachComment)
        val mascotReaction = CoachHumorEngine.buildReaction(
            caloriesConsumed = todayCalories,
            calorieGoal = effectiveGoal,
            proteinConsumed = todayProtein,
            proteinGoal = proteinGoal,
            latestDishName = latestMeal?.dishName,
            latestSummaryComment = commentToUse,
            pulseKey = pulseKey + todayMeals.size
        )

        val latestAiHealthTip = todayMeals.firstOrNull { it.healthTip.isNotBlank() }?.healthTip
        val dailyHealthAdvice = HealthAdvisorEngine.buildDailyAdvice(
            caloriesConsumed = todayCalories,
            calorieGoal = effectiveGoal,
            proteinConsumed = todayProtein,
            proteinGoal = proteinGoal,
            saturatedFatConsumed = todaySaturatedFat,
            saturatedFatLimit = satFatLimit,
            stepsToday = todaySteps,
            goal = profile.goalEnum,
            latestMealHealthTip = latestAiHealthTip,
            tipIndex = tipIndex
        )

        // 30-day Monthly Heatmap
        val last30 = DateKeys.last30Days()
        val cells = last30.map { (dateKey, dom, shortLabel) ->
            val dayMeals = mealsByDate[dateKey].orEmpty()
            val cals = dayMeals.sumOf { it.calories.toInt() }
            val prot = dayMeals.sumOf { it.proteinGrams.toInt() }
            val bonus = activitiesByDate[dateKey]?.bonusCalories?.toInt() ?: 0
            val dayGoal = baseCalGoal + bonus
            val status = when {
                dayMeals.isEmpty() -> DayHeatmapStatus.EMPTY
                cals > dayGoal -> DayHeatmapStatus.RED
                prot < (proteinGoal * 0.80f).roundToInt() -> DayHeatmapStatus.YELLOW
                else -> DayHeatmapStatus.GREEN
            }
            DailyBattleCell(
                dateKey = dateKey,
                dayOfMonth = dom,
                shortLabel = shortLabel,
                caloriesConsumed = cals,
                calorieBudget = dayGoal,
                proteinConsumed = prot,
                proteinGoal = proteinGoal,
                bonusCalories = bonus,
                mealsCount = dayMeals.size,
                status = status
            )
        }

        val greenDays = cells.count { it.status == DayHeatmapStatus.GREEN }
        val yellowDays = cells.count { it.status == DayHeatmapStatus.YELLOW }
        val redDays = cells.count { it.status == DayHeatmapStatus.RED }
        val emptyDays = cells.count { it.status == DayHeatmapStatus.EMPTY }

        var streak = 0
        for (cell in cells.asReversed()) {
            if (cell.status == DayHeatmapStatus.GREEN) {
                streak++
            } else if (cell.dateKey == todayKey && cell.status == DayHeatmapStatus.EMPTY) {
                continue
            } else {
                break
            }
        }

        val (rankTitle, rankSubtitle, verdict) = CoachHumorEngine.computeMonthlyRank(
            greenDays = greenDays,
            yellowDays = yellowDays,
            redDays = redDays
        )

        val monthlySummary = MonthlyBattleSummary(
            days = cells,
            greenDays = greenDays,
            yellowDays = yellowDays,
            redDays = redDays,
            emptyDays = emptyDays,
            currentGreenStreak = streak,
            rankTitle = rankTitle,
            rankSubtitle = rankSubtitle,
            coachVerdict = verdict
        )

        // Annual Historical Vault
        val yearMeals = allMeals.filter { it.year.toInt() == currentYear }
        val yearActivities = allActivities.filter { it.year.toInt() == currentYear }
        val totalProteinGrams = yearMeals.sumOf { it.proteinGrams }
        val totalProteinKg = totalProteinGrams / 1000.0
        val totalDishesScanned = yearMeals.count { it.scannedWithAi }
        val totalCaloriesLogged = yearMeals.sumOf { it.calories }
        val totalBonusBurned = yearActivities.sumOf { it.bonusCalories }
        val totalStepsSynced = yearActivities.sumOf { it.steps }

        val yearMealsByDate = yearMeals.groupBy { it.dateKey }
        val yearGreenDays = yearMealsByDate.count { (dKey, dMeals) ->
            val dCals = dMeals.sumOf { it.calories.toInt() }
            val dProt = dMeals.sumOf { it.proteinGrams.toInt() }
            val dGoal = baseCalGoal + (activitiesByDate[dKey]?.bonusCalories?.toInt() ?: 0)
            dCals <= dGoal && dProt >= (proteinGoal * 0.80f).roundToInt()
        }

        val annualVault = AnnualVaultStats(
            year = currentYear,
            totalProteinKg = totalProteinKg,
            totalDishesScanned = totalDishesScanned,
            totalMealsLogged = yearMeals.size,
            totalCaloriesLogged = totalCaloriesLogged,
            totalBonusCaloriesBurned = totalBonusBurned,
            totalStepsSynced = totalStepsSynced,
            greenVictoryDays = yearGreenDays,
            chickenBreastsEquivalent = (totalProteinGrams / 31.0).roundToInt(),
            eggsEquivalent = (totalProteinGrams / 6.0).roundToInt(),
            proteinTubsEquivalent = (totalProteinGrams / 750.0).roundToInt(),
            pizzaSlicesBurned = (totalBonusBurned / 285.0).roundToInt(),
            kitchenPlateTowers = (yearMeals.size / 12.0).roundToInt()
        )

        return AppDashboardState(
            profile = profile,
            todayKey = todayKey,
            todayMeals = todayMeals,
            todayCalories = todayCalories,
            todayProtein = todayProtein,
            todayCarbs = todayCarbs,
            todaySaturatedFat = todaySaturatedFat,
            todayUnsaturatedFat = todayUnsaturatedFat,
            baseCalorieGoal = baseCalGoal,
            todayBonusCalories = todayBonus,
            effectiveCalorieBudget = effectiveGoal,
            proteinGoal = proteinGoal,
            carbsGoal = carbsGoal,
            saturatedFatLimit = satFatLimit,
            unsaturatedFatGoal = unsatFatGoal,
            todaySteps = todaySteps,
            todayActivitySummary = todayActivity?.activitySummary.orEmpty(),
            mascotReaction = mascotReaction,
            dailyHealthAdvice = dailyHealthAdvice,
            monthlySummary = monthlySummary,
            annualVault = annualVault
        )
    }

    fun nextHealthTip() {
        _healthTipIndex.value = _healthTipIndex.value + 1
    }

    fun pokeMascot() {
        val tips = listOf(
            "Beber un vaso de agua fresca antes de cada comida ayuda a mejorar la digestión y a disfrutar más tu plato.",
            "Combinar proteínas magras, vegetales coloridos y grasas insaturadas te dará energía estable durante todo el día.",
            "Una caminata suave de 10 a 15 minutos después de comer favorece el bienestar digestivo y suma pasos saludables.",
            "Priorizar alimentos frescos y dormir bien cada noche hace que cuidar tu alimentación se sienta natural y sencillo."
        )
        val nextPulse = _latestManualReaction.value.second + 1
        val chosen = tips[nextPulse % tips.size]
        _latestManualReaction.value = chosen to nextPulse
    }

    fun prepareDishScan(
        bitmap: Bitmap,
        initialHint: String = "",
        initialConsumptionType: ConsumptionType = ConsumptionType.AUTO,
        initialManualAmount: Int? = null,
        initialDietModifiers: List<String> = emptyList()
    ) {
        _scanState.value = ScanUiState.PreviewConfirm(
            previewBitmap = bitmap,
            initialHint = initialHint.trim().take(160),
            initialConsumptionType = initialConsumptionType,
            initialManualAmount = initialManualAmount?.takeIf { it in 5..5000 },
            initialDietModifiers = initialDietModifiers.take(8)
        )
    }

    fun scanDishBitmap(
        bitmap: Bitmap,
        dishHint: String = "",
        consumptionType: ConsumptionType = ConsumptionType.AUTO,
        manualAmount: Int? = null,
        dietModifiers: List<String> = emptyList()
    ) {
        val current = (dashboardState.value as? DataLoadState.Success)?.data
        val caloriesSoFar = current?.todayCalories ?: 0
        val calorieGoal = current?.effectiveCalorieBudget ?: 2350
        val proteinSoFar = current?.todayProtein ?: 0
        val proteinGoal = current?.proteinGoal ?: 140
        val cleanHint = dishHint.trim().take(160)
        val safeAmount = manualAmount?.takeIf { it in 5..5000 }
        val cleanModifiers = dietModifiers.map { it.trim() }.filter { it.isNotBlank() }.take(8)

        viewModelScope.launch {
            _scanState.value = ScanUiState.Scanning(bitmap)
            try {
                val result = scannerService.analyzeDish(
                    bitmap = bitmap,
                    coach = CoachPersona.DEFAULT,
                    caloriesSoFar = caloriesSoFar,
                    calorieGoal = calorieGoal,
                    proteinSoFar = proteinSoFar,
                    proteinGoal = proteinGoal,
                    dishHint = cleanHint,
                    consumptionType = consumptionType,
                    manualAmount = safeAmount,
                    dietModifiers = cleanModifiers
                )
                _scanState.value = ScanUiState.ResultReady(result, bitmap)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini dish scan timed out", e)
                _scanState.value = ScanUiState.Error(
                    message = "El análisis de CalorIA tardó demasiado. Verifica tu conexión e intenta de nuevo.",
                    previewBitmap = bitmap,
                    dishHint = cleanHint,
                    consumptionType = consumptionType,
                    manualAmount = safeAmount,
                    dietModifiers = cleanModifiers
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini dish scan failed", e)
                _scanState.value = ScanUiState.Error(
                    message = e.localizedMessage ?: "No se pudo analizar la foto con CalorIA.",
                    previewBitmap = bitmap,
                    dishHint = cleanHint,
                    consumptionType = consumptionType,
                    manualAmount = safeAmount,
                    dietModifiers = cleanModifiers
                )
            }
        }
    }

    fun estimateManualDishByAmount(
        dishName: String,
        isBeverage: Boolean,
        amount: Int,
        dietModifiers: List<String>
    ) {
        val cleanDish = dishName.trim().take(120)
        val safeAmount = amount.coerceIn(5, 5000)
        val current = (dashboardState.value as? DataLoadState.Success)?.data
        val caloriesSoFar = current?.todayCalories ?: 0
        val calorieGoal = current?.effectiveCalorieBudget ?: 2350
        val proteinSoFar = current?.todayProtein ?: 0
        val proteinGoal = current?.proteinGoal ?: 140

        viewModelScope.launch {
            _manualEstimateState.value = ManualEstimateState.Estimating
            try {
                val result = scannerService.estimateDishByAmount(
                    dishName = cleanDish,
                    isBeverage = isBeverage,
                    amount = safeAmount,
                    dietModifiers = dietModifiers,
                    caloriesSoFar = caloriesSoFar,
                    calorieGoal = calorieGoal,
                    proteinSoFar = proteinSoFar,
                    proteinGoal = proteinGoal
                )
                _manualEstimateState.value = ManualEstimateState.Ready(result)
            } catch (e: TimeoutCancellationException) {
                _manualEstimateState.value = ManualEstimateState.Error(
                    "El cálculo tardó demasiado. Intenta nuevamente o ingresa los valores manualmente."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Manual dish amount estimate failed", e)
                _manualEstimateState.value = ManualEstimateState.Error(
                    e.localizedMessage ?: "No pudimos calcular este registro automáticamente."
                )
            }
        }
    }

    fun resetManualEstimate() {
        _manualEstimateState.value = ManualEstimateState.Idle
    }

    fun dismissScanSheet() {
        _scanState.value = ScanUiState.Idle
    }

    fun saveScannedOrManualMeal(
        dishName: String,
        ingredients: List<String>,
        isBeverage: Boolean = false,
        portionGrams: Int = 0,
        volumeCm3: Int = 0,
        dietTags: List<String> = emptyList(),
        calories: Int,
        proteinGrams: Int,
        carbsGrams: Int,
        fatGrams: Int,
        saturatedFatGrams: Int = 0,
        unsaturatedFatGrams: Int = 0,
        coachPersona: CoachPersona = CoachPersona.DEFAULT,
        coachComment: String,
        healthTip: String = "",
        scannedWithAi: Boolean,
        photoBitmap: Bitmap? = null
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val encodedPhoto = if (photoBitmap != null) {
                withContext(Dispatchers.Default) {
                    MealPhotoCodec.encodeThumbnailBase64(photoBitmap)
                }
            } else {
                ""
            }
            val result = repository.addMeal(
                userId = currentUserId,
                dishName = dishName,
                ingredients = ingredients,
                isBeverage = isBeverage,
                portionGrams = portionGrams,
                volumeCm3 = volumeCm3,
                dietTags = dietTags,
                calories = calories,
                proteinGrams = proteinGrams,
                carbsGrams = carbsGrams,
                fatGrams = fatGrams,
                saturatedFatGrams = saturatedFatGrams,
                unsaturatedFatGrams = unsaturatedFatGrams,
                coachPersona = coachPersona,
                coachComment = coachComment,
                healthTip = healthTip,
                scannedWithAi = scannedWithAi,
                photoBase64 = encodedPhoto
            )
            _isSaving.value = false
            result.onSuccess {
                _scanState.value = ScanUiState.Idle
                _manualEstimateState.value = ManualEstimateState.Idle
                _healthTipIndex.value = 0
                val nextPulse = _latestManualReaction.value.second + 1
                _latestManualReaction.value = CoachHumorEngine.sanitizeStoredComment(coachComment) to nextPulse
                val qtySuffix = when {
                    isBeverage && volumeCm3 > 0 -> " · $volumeCm3 cm³"
                    portionGrams > 0 -> " · $portionGrams g"
                    else -> ""
                }
                _snackbarMessage.value = "Registrado: $dishName$qtySuffix (+${calories} kcal)"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "No se pudo guardar el registro."
            }
        }
    }

    fun deleteMeal(mealId: String) {
        viewModelScope.launch {
            repository.deleteMeal(currentUserId, mealId).onSuccess {
                _latestManualReaction.value = null to (_latestManualReaction.value.second + 1)
                _snackbarMessage.value = "Plato eliminado del registro de hoy."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "No se pudo eliminar el plato."
            }
        }
    }

    fun syncActivity(stepsToAdd: Int, extraWorkoutCalories: Int, summaryLabel: String) {
        val current = (dashboardState.value as? DataLoadState.Success)?.data ?: return
        val totalSteps = (current.todaySteps + stepsToAdd).coerceIn(0, 200_000)
        val stepBonus = NutritionCalculator.estimateCaloriesFromSteps(
            steps = stepsToAdd,
            weightKg = current.profile.weightKg
        )
        val totalBonus = (current.todayBonusCalories + stepBonus + extraWorkoutCalories)
            .coerceIn(0, 5_000)
        val summary = summaryLabel.ifBlank { "$totalSteps pasos sincronizados" }

        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.syncDailyActivity(
                userId = currentUserId,
                dateKey = DateKeys.todayKey(),
                year = DateKeys.currentYear(),
                steps = totalSteps,
                bonusCalories = totalBonus,
                activitySummary = summary
            )
            _isSaving.value = false
            result.onSuccess {
                val addedKcal = stepBonus + extraWorkoutCalories
                val nextPulse = _latestManualReaction.value.second + 1
                _latestManualReaction.value =
                    "¡Excelente movimiento! Sumaste +$addedKcal kcal de margen saludable a tu meta de hoy." to nextPulse
                _snackbarMessage.value = "+$addedKcal kcal sumadas a tu meta diaria"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "No se pudo sincronizar la actividad."
            }
        }
    }

    fun calculateBodyIndex(
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        force: Boolean = false
    ) {
        val key = Triple(weightKg.roundToInt(), heightCm.roundToInt(), ageYears)
        if (!force && key == lastBodyIndexKey && _bodyIndexState.value is BodyIndexUiState.Success) {
            return
        }
        lastBodyIndexKey = key
        bodyIndexJob?.cancel()
        bodyIndexJob = viewModelScope.launch {
            _bodyIndexState.value = BodyIndexUiState.Loading
            try {
                val bmi = scannerService.calculateBodyIndexWithAi(
                    weightKg = weightKg,
                    heightCm = heightCm,
                    ageYears = ageYears
                )
                _bodyIndexState.value = BodyIndexUiState.Success(bmi)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI body index calculation timed out", e)
                _bodyIndexState.value = BodyIndexUiState.Error("Tiempo agotado al calcular.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI body index calculation failed", e)
                _bodyIndexState.value = BodyIndexUiState.Error(
                    e.localizedMessage ?: "No se pudo calcular."
                )
            }
        }
    }

    fun saveBodyProfile(
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        goal: FitnessGoal
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateBodyProfile(
                userId = currentUserId,
                coach = CoachPersona.DEFAULT,
                weightKg = weightKg,
                heightCm = heightCm,
                ageYears = ageYears,
                somatotype = Somatotype.MESOMORFO,
                goal = goal
            )
            _isSaving.value = false
            result.onSuccess { goals ->
                _snackbarMessage.value =
                    "Metas actualizadas: ${goals.calories} kcal, ${goals.proteinGrams} g prot y ${goals.carbsGrams} g hidratos"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "No se pudo guardar tu perfil físico."
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }
}
