package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Preserved internal enum values for backward compatibility with existing Firestore documents
 * and deployed security rules; all user-facing text uses the warm, unified CalorIA tone.
 */
enum class CoachPersona(
    val title: String,
    val shortTitle: String
) {
    SARGENTO(title = "CalorIA", shortTitle = "CalorIA"),
    ABUELA(title = "CalorIA", shortTitle = "CalorIA"),
    CIENTIFICO(title = "CalorIA", shortTitle = "CalorIA"),
    AMIGO(title = "CalorIA", shortTitle = "CalorIA");

    companion object {
        val DEFAULT: CoachPersona = AMIGO

        fun fromRaw(raw: String?): CoachPersona =
            entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}

enum class Somatotype(
    val label: String,
    val subtitle: String,
    val calorieMultiplier: Double,
    val proteinPerKg: Double
) {
    ECTOMORFO(
        label = "Ectomorfo",
        subtitle = "Metabolismo acelerado, contextura delgada",
        calorieMultiplier = 1.08,
        proteinPerKg = 2.0
    ),
    MESOMORFO(
        label = "Mesomorfo",
        subtitle = "Contextura atlética y equilibrada",
        calorieMultiplier = 1.00,
        proteinPerKg = 1.9
    ),
    ENDOMORFO(
        label = "Endomorfo",
        subtitle = "Estructura sólida, tiende a conservar energía",
        calorieMultiplier = 0.93,
        proteinPerKg = 2.1
    );

    companion object {
        fun fromRaw(raw: String?): Somatotype =
            entries.firstOrNull { it.name == raw } ?: MESOMORFO
    }
}

enum class FitnessGoal(
    val label: String,
    val subtitle: String,
    val calorieDelta: Int,
    val proteinBonusPerKg: Double
) {
    BAJAR_GRASA(
        label = "Bajar grasa",
        subtitle = "Déficit suave cuidando tu masa muscular",
        calorieDelta = -380,
        proteinBonusPerKg = 0.2
    ),
    MANTENER(
        label = "Mantener",
        subtitle = "Equilibrio nutricional sostenible",
        calorieDelta = 0,
        proteinBonusPerKg = 0.0
    ),
    GANAR_MUSCULO(
        label = "Ganar músculo",
        subtitle = "Superávit limpio para fortalecer tu cuerpo",
        calorieDelta = 320,
        proteinBonusPerKg = 0.15
    );

    companion object {
        fun fromRaw(raw: String?): FitnessGoal =
            entries.firstOrNull { it.name == raw } ?: MANTENER
    }
}

enum class MascotMood {
    NEUTRAL,
    VICTORY,
    LOW_PROTEIN,
    CALORIE_OVERLOAD
}

data class MascotReaction(
    val message: String,
    val mood: MascotMood,
    val pulseKey: Int = 0
)

data class HealthAdvice(
    val category: String,
    val title: String,
    val body: String,
    val isFromAiScan: Boolean = false
)

enum class DayHeatmapStatus {
    EMPTY,
    GREEN,
    YELLOW,
    RED
}

enum class ConsumptionType(val label: String) {
    AUTO("Auto (IA)"),
    FOOD("Comida (g)"),
    BEVERAGE("Bebida (cm³)")
}

object NutritionModifierCatalog {
    val foodOptions: List<String> = listOf(
        "Diet / Light",
        "Bajas calorías",
        "Descremado",
        "Sin azúcar agregada",
        "Integral",
        "Al horno / Plancha"
    )

    val beverageOptions: List<String> = listOf(
        "Sin azúcar",
        "Con azúcar",
        "Con edulcorante",
        "Diet / Zero",
        "Leche descremada",
        "Leche entera"
    )

    val autoOptions: List<String> = listOf(
        "Sin azúcar",
        "Con azúcar",
        "Diet / Light",
        "Bajas calorías",
        "Descremado",
        "Con edulcorante"
    )

    val beverageCupPresets: List<Pair<String, Int>> = listOf(
        "Pocillo" to 80,
        "Taza" to 200,
        "Vaso" to 250,
        "Tazón" to 350
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val selectedCoach: String = CoachPersona.DEFAULT.name,
    val weightKg: Double = 75.0,
    val heightCm: Double = 175.0,
    val ageYears: Long = 28L,
    val somatotype: String = Somatotype.MESOMORFO.name,
    val goal: String = FitnessGoal.MANTENER.name,
    val dailyCalorieGoal: Long = 2350L,
    val dailyProteinGoal: Long = 143L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val coachEnum: CoachPersona get() = CoachPersona.fromRaw(selectedCoach)
    val somatotypeEnum: Somatotype get() = Somatotype.fromRaw(somatotype)
    val goalEnum: FitnessGoal get() = FitnessGoal.fromRaw(goal)
}

@Keep
@IgnoreExtraProperties
data class MealEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val year: Long = 2026L,
    val dishName: String = "",
    val ingredients: List<String> = emptyList(),
    val isBeverage: Boolean = false,
    val portionGrams: Long = 0L,
    val volumeCm3: Long = 0L,
    val dietTags: List<String> = emptyList(),
    val calories: Long = 0L,
    val proteinGrams: Long = 0L,
    val carbsGrams: Long = 0L,
    val fatGrams: Long = 0L,
    val saturatedFatGrams: Long = 0L,
    val unsaturatedFatGrams: Long = 0L,
    val coachPersona: String = CoachPersona.DEFAULT.name,
    val coachComment: String = "",
    val healthTip: String = "",
    val scannedWithAi: Boolean = false,
    val photoBase64: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val coachEnum: CoachPersona get() = CoachPersona.fromRaw(coachPersona)

    val effectiveSaturatedFat: Int
        get() = when {
            saturatedFatGrams > 0L || unsaturatedFatGrams > 0L -> saturatedFatGrams.toInt()
            fatGrams > 0L -> (fatGrams * 0.35).roundToInt()
            else -> 0
        }

    val effectiveUnsaturatedFat: Int
        get() = when {
            saturatedFatGrams > 0L || unsaturatedFatGrams > 0L -> unsaturatedFatGrams.toInt()
            fatGrams > 0L -> (fatGrams - effectiveSaturatedFat).toInt().coerceAtLeast(0)
            else -> 0
        }
}

@Keep
@IgnoreExtraProperties
data class DailyActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val year: Long = 2026L,
    val steps: Long = 0L,
    val bonusCalories: Long = 0L,
    val activitySummary: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class DishScanResult(
    val dishName: String,
    val ingredients: List<String>,
    val isBeverage: Boolean = false,
    val portionGrams: Int,
    val volumeCm3: Int = 0,
    val containerDescription: String = "",
    val dietTags: List<String> = emptyList(),
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val saturatedFatGrams: Int,
    val unsaturatedFatGrams: Int,
    val coachComment: String,
    val healthTip: String,
    val coachPersona: CoachPersona
)

data class DailyBattleCell(
    val dateKey: String,
    val dayOfMonth: Int,
    val shortLabel: String,
    val caloriesConsumed: Int,
    val calorieBudget: Int,
    val proteinConsumed: Int,
    val proteinGoal: Int,
    val bonusCalories: Int,
    val mealsCount: Int,
    val status: DayHeatmapStatus
)

data class MonthlyBattleSummary(
    val days: List<DailyBattleCell>,
    val greenDays: Int,
    val yellowDays: Int,
    val redDays: Int,
    val emptyDays: Int,
    val currentGreenStreak: Int,
    val rankTitle: String,
    val rankSubtitle: String,
    val coachVerdict: String
)

data class AnnualVaultStats(
    val year: Int,
    val totalProteinKg: Double,
    val totalDishesScanned: Int,
    val totalMealsLogged: Int,
    val totalCaloriesLogged: Long,
    val totalBonusCaloriesBurned: Long,
    val totalStepsSynced: Long,
    val greenVictoryDays: Int,
    val chickenBreastsEquivalent: Int,
    val eggsEquivalent: Int,
    val proteinTubsEquivalent: Int,
    val pizzaSlicesBurned: Int,
    val kitchenPlateTowers: Int
)

object NutritionCalculator {
    data class DailyGoals(
        val calories: Int,
        val proteinGrams: Int,
        val carbsGrams: Int,
        val saturatedFatLimitGrams: Int,
        val unsaturatedFatGoalGrams: Int
    )

    fun calculateDailyGoals(
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        somatotype: Somatotype,
        goal: FitnessGoal
    ): DailyGoals {
        val safeWeight = weightKg.coerceIn(30.0, 300.0)
        val safeHeight = heightCm.coerceIn(100.0, 250.0)
        val safeAge = ageYears.coerceIn(13, 110)

        val bmr = (10.0 * safeWeight) + (6.25 * safeHeight) - (5.0 * safeAge) + 5.0
        val maintenance = bmr * 1.45 * somatotype.calorieMultiplier
        val targetCalories = (maintenance + goal.calorieDelta)
            .roundToInt()
            .coerceIn(1200, 5500)

        val proteinFactor = somatotype.proteinPerKg + goal.proteinBonusPerKg
        val targetProtein = (safeWeight * proteinFactor)
            .roundToInt()
            .coerceIn(50, 360)

        val macroTargets = computeMacroTargets(
            dailyCalories = targetCalories,
            dailyProteinGrams = targetProtein
        )

        return DailyGoals(
            calories = targetCalories,
            proteinGrams = targetProtein,
            carbsGrams = macroTargets.first,
            saturatedFatLimitGrams = macroTargets.second,
            unsaturatedFatGoalGrams = macroTargets.third
        )
    }

    /**
     * Derives daily targets for carbs, recommended saturated fat ceiling (~9% kcal),
     * and healthy unsaturated fat target (~18% kcal) from any calorie + protein goal.
     */
    fun computeMacroTargets(
        dailyCalories: Int,
        dailyProteinGrams: Int
    ): Triple<Int, Int, Int> {
        val safeCal = dailyCalories.coerceIn(1200, 6000)
        val safeProt = dailyProteinGrams.coerceIn(40, 400)
        val totalFatGrams = ((safeCal * 0.27) / 9.0).roundToInt().coerceIn(32, 180)
        val saturatedLimit = ((safeCal * 0.09) / 9.0).roundToInt().coerceIn(12, 45)
        val unsaturatedGoal = (totalFatGrams - saturatedLimit).coerceAtLeast(18)
        val remainingKcalForCarbs = safeCal - (safeProt * 4) - (totalFatGrams * 9)
        val carbsGoal = (remainingKcalForCarbs / 4.0).roundToInt().coerceIn(60, 650)
        return Triple(carbsGoal, saturatedLimit, unsaturatedGoal)
    }

    fun estimateCaloriesFromSteps(steps: Int, weightKg: Double): Int {
        val safeSteps = steps.coerceIn(0, 200_000)
        val weightFactor = (weightKg.coerceIn(40.0, 160.0) / 70.0)
        return (safeSteps * 0.042 * weightFactor).roundToInt().coerceIn(0, 5000)
    }
}

object HealthAdvisorEngine {
    private val evergreenWellnessTips = listOf(
        HealthAdvice(
            category = "Hidratación",
            title = "Comienza cada comida con agua fresca",
            body = "Tomar un vaso de agua unos 15 minutos antes de comer favorece la digestión y te ayuda a escuchar mejor tus señales naturales de saciedad."
        ),
        HealthAdvice(
            category = "Energía estable",
            title = "Prioriza fibra y proteína primero",
            body = "Empezar por vegetales y proteína antes de los hidratos de carbono ayuda a mantener estables tus niveles de energía durante toda la tarde."
        ),
        HealthAdvice(
            category = "Grasas saludables",
            title = "Elige grasas insaturadas de calidad",
            body = "Sumar aceite de oliva virgen extra, palta, nueces o pescados azules cuida tu salud cardiovascular y favorece la absorción de vitaminas."
        ),
        HealthAdvice(
            category = "Movimiento suave",
            title = "Un paseo breve después de comer",
            body = "Caminar entre 10 y 15 minutos tras el almuerzo o la cena mejora la digestión y aporta energía saludable a tu jornada."
        ),
        HealthAdvice(
            category = "Equilibrio proteico",
            title = "Distribuye tu proteína a lo largo del día",
            body = "Aportar entre 25 y 35 g de proteína en cada comida principal ayuda a cuidar tu masa muscular y evita el hambre entre horas."
        ),
        HealthAdvice(
            category = "Descanso reparador",
            title = "Dormir bien también nutre",
            body = "Descansar entre 7 y 8 horas regula de forma natural las hormonas del apetito y hace más sencillo sostener hábitos saludables."
        )
    )

    fun buildDailyAdvice(
        caloriesConsumed: Int,
        calorieGoal: Int,
        proteinConsumed: Int,
        proteinGoal: Int,
        saturatedFatConsumed: Int,
        saturatedFatLimit: Int,
        stepsToday: Int,
        goal: FitnessGoal,
        latestMealHealthTip: String?,
        tipIndex: Int
    ): HealthAdvice {
        if (tipIndex == 0 && !latestMealHealthTip.isNullOrBlank()) {
            return HealthAdvice(
                category = "Consejo IA de tu plato",
                title = "Sugerencia para tu última comida",
                body = latestMealHealthTip,
                isFromAiScan = true
            )
        }

        val contextualPool = buildList {
            if (saturatedFatConsumed > saturatedFatLimit && saturatedFatLimit > 0) {
                add(
                    HealthAdvice(
                        category = "Grasas saludables",
                        title = "Prioriza grasas insaturadas en tu próxima comida",
                        body = "Hoy ya cubriste el límite sugerido de grasas saturadas ($saturatedFatConsumed g). Para tu siguiente plato, elige opciones ligeras con aceite de oliva, semillas o palta."
                    )
                )
            }
            if (caloriesConsumed > calorieGoal) {
                add(
                    HealthAdvice(
                        category = "Equilibrio diario",
                        title = "Retoma el ritmo con tranquilidad",
                        body = "Hoy sumaste ${caloriesConsumed - calorieGoal} kcal por encima de tu meta diaria. No necesitas compensar con restricciones: una caminata suave y una próxima comida rica en vegetales te ayudarán a sentirte ligero."
                    )
                )
            }
            if (caloriesConsumed > 0 && proteinConsumed < (proteinGoal * 0.65f)) {
                add(
                    HealthAdvice(
                        category = "Proteína diaria",
                        title = "Un refuerzo sencillo de proteína",
                        body = "Aún te faltan ${maxOf(0, proteinGoal - proteinConsumed)} g de proteína para tu objetivo de hoy. Puedes sumar yogur griego natural, huevos, legumbres, tofu o pollo a la plancha."
                    )
                )
            }
            if (stepsToday < 3000) {
                add(
                    HealthAdvice(
                        category = "Actividad diaria",
                        title = "Suma pasos a tu ritmo",
                        body = "Un breve paseo de 15 minutos activa la circulación, mejora tu bienestar general y suma energía extra a tu meta diaria."
                    )
                )
            }
            when (goal) {
                FitnessGoal.BAJAR_GRASA -> add(
                    HealthAdvice(
                        category = "Tu objetivo: Bajar grasa",
                        title = "Llena medio plato con vegetales frescos",
                        body = "Los vegetales crujientes y las frutas enteras como la manzana aportan volumen, fibra y saciedad con muy pocas calorías."
                    )
                )
                FitnessGoal.GANAR_MUSCULO -> add(
                    HealthAdvice(
                        category = "Tu objetivo: Ganar músculo",
                        title = "Combina proteína e hidratos complejos",
                        body = "Acompañar tu proteína con avena, quinoa, arroz integral o batata favorece una mejor recuperación y energía para entrenar."
                    )
                )
                FitnessGoal.MANTENER -> add(
                    HealthAdvice(
                        category = "Tu objetivo: Mantener",
                        title = "Disfruta el equilibrio sin presión",
                        body = "Priorizar alimentos frescos y variados la mayor parte de la semana hace que cuidarte sea natural y sostenible."
                    )
                )
            }
            addAll(evergreenWellnessTips)
        }

        val safeIndex = ((tipIndex % contextualPool.size) + contextualPool.size) % contextualPool.size
        return contextualPool[safeIndex]
    }
}

object CoachHumorEngine {
    private val legacyPersonaKeywords = listOf(
        "recluta",
        "firmes",
        "nonna",
        "bambino",
        "madonna",
        "termodinámica",
        "mr. calorías",
        "ey crack",
        "presupuesto"
    )

    fun sanitizeStoredComment(comment: String?): String? {
        val clean = comment?.trim().orEmpty()
        if (clean.isBlank()) return null
        val lower = clean.lowercase()
        if (legacyPersonaKeywords.any { it in lower }) {
            return null
        }
        return clean
    }

    fun buildReaction(
        caloriesConsumed: Int,
        calorieGoal: Int,
        proteinConsumed: Int,
        proteinGoal: Int,
        latestDishName: String? = null,
        latestSummaryComment: String? = null,
        pulseKey: Int = 0
    ): MascotReaction {
        val overCalories = caloriesConsumed > calorieGoal
        val calorieProgress = if (calorieGoal > 0) caloriesConsumed.toFloat() / calorieGoal else 0f
        val proteinProgress = if (proteinGoal > 0) proteinConsumed.toFloat() / proteinGoal else 0f
        val lowProtein = caloriesConsumed > 0 && (
            (calorieProgress >= 0.45f && proteinProgress < calorieProgress - 0.18f) ||
                (calorieProgress >= 0.75f && proteinProgress < 0.8f)
            )

        val mood = when {
            overCalories -> MascotMood.CALORIE_OVERLOAD
            lowProtein -> MascotMood.LOW_PROTEIN
            caloriesConsumed > 0 && proteinProgress >= 0.8f -> MascotMood.VICTORY
            else -> MascotMood.NEUTRAL
        }

        val safeComment = sanitizeStoredComment(latestSummaryComment)
        if (!safeComment.isNullOrBlank()) {
            val statusSuffix = when {
                overCalories -> " Hoy superaste tu objetivo por ${caloriesConsumed - calorieGoal} kcal; un paseo ligero te vendrá muy bien."
                lowProtein -> " Te quedan ${maxOf(0, proteinGoal - proteinConsumed)} g de proteína para completar tu meta."
                else -> ""
            }
            return MascotReaction(
                message = "$safeComment$statusSuffix",
                mood = mood,
                pulseKey = pulseKey
            )
        }

        val message = when {
            caloriesConsumed == 0 ->
                "¡Hola! Qué bueno verte por aquí. Cuando gustes, escanea tu primer plato para conocer sus nutrientes y recibir consejos pensados para ti."
            overCalories ->
                "Hoy superaste tu meta diaria por ${caloriesConsumed - calorieGoal} kcal${latestDishName?.let { " con $it" } ?: ""}. No pasa nada: disfruta tu día, hidrátate bien y suma una caminata tranquila si te apetece."
            lowProtein ->
                "Llevas un buen equilibrio de calorías, aunque tu aporte de proteína va en $proteinConsumed g. En tu próxima comida puedes incluir huevo, pollo, pescado, yogur griego o legumbres."
            proteinProgress >= 0.8f ->
                "¡Qué buen día llevas! Ya sumas $proteinConsumed g de proteína y mantienes tus calorías dentro de un rango muy saludable."
            else ->
                "Vas avanzando muy bien con $caloriesConsumed kcal registradas hoy. Continúa combinando buena proteína, hidratos de calidad y grasas saludables."
        }

        return MascotReaction(message = message, mood = mood, pulseKey = pulseKey)
    }

    fun computeMonthlyRank(
        greenDays: Int,
        yellowDays: Int,
        redDays: Int
    ): Triple<String, String, String> {
        val loggedDays = greenDays + yellowDays + redDays
        return when {
            loggedDays == 0 -> Triple(
                "Primeros Pasos",
                "Aún sin días registrados este mes",
                "Escanea tu primer plato en CalorIA para empezar a ver tu evolución diaria."
            )
            greenDays >= 20 -> Triple(
                "Constancia Brillante",
                "$greenDays días en equilibrio este mes",
                "Tu constancia es admirable: estás construyendo hábitos saludables que realmente se notan."
            )
            greenDays >= 12 -> Triple(
                "Equilibrio en Marcha",
                "$greenDays días cumplidos este mes",
                "Llevas un ritmo excelente; tu energía y tu bienestar lo agradecen cada día."
            )
            redDays > greenDays + yellowDays && redDays >= 4 -> Triple(
                "Ajustando el Ritmo",
                "$redDays días por encima de tu meta calórica",
                "Pequeños cambios como añadir más vegetales y caminatas cortas te ayudarán a volver al verde con facilidad."
            )
            yellowDays >= greenDays && yellowDays >= 3 -> Triple(
                "Enfoque en Proteína",
                "$yellowDays días con margen para más proteína",
                "Controlas muy bien tus calorías; sumar una porción extra de proteína cada día potenciará tu saciedad."
            )
            else -> Triple(
                "Hábito Saludable",
                "$loggedDays días registrados este mes",
                "Cada registro cuenta: sigue escuchando a tu cuerpo y disfrutando una alimentación consciente."
            )
        }
    }
}

object DateKeys {
    private fun keyFormat(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val shortMonths = arrayOf(
        "Ene", "Feb", "Mar", "Abr", "May", "Jun",
        "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
    )

    fun todayKey(): String = keyFormat().format(Calendar.getInstance().time)

    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    fun last30Days(): List<Triple<String, Int, String>> {
        val fmt = keyFormat()
        val list = mutableListOf<Triple<String, Int, String>>()
        for (offset in 29 downTo 0) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            val key = fmt.format(cal.time)
            val dom = cal.get(Calendar.DAY_OF_MONTH)
            val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
            list.add(Triple(key, dom, "$dom ${shortMonths[monthIdx]}"))
        }
        return list
    }
}
