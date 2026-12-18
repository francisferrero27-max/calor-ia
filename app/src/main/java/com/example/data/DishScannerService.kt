package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.CoachPersona
import com.example.model.ConsumptionType
import com.example.model.DishScanResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "DishScannerService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class DishScannerService {

    private val dishSchema = Schema.obj(
        properties = mapOf(
            "dishName" to Schema.string(
                description = "Nombre apetitoso y claro del plato o bebida en español (máximo 60 caracteres)."
            ),
            "isBeverage" to Schema.boolean(
                description = "true si lo analizado es principalmente una bebida (café, té, mate, jugo, licuado, gaseosa, leche, yogur bebible, cerveza, vino, etc.); false si es comida sólida o plato."
            ),
            "containerDescription" to Schema.string(
                description = "Si es una bebida, describe brevemente la dimensión estimada del recipiente visible (ej. 'Pocillo de café chico (~80 cm³)', 'Taza mediana (~200 cm³)', 'Vaso estándar (~250 cm³)', 'Tazón grande (~350 cm³)'). Si es comida sólida, devuelve cadena vacía."
            ),
            "ingredients" to Schema.array(
                items = Schema.string(),
                description = "Lista de los ingredientes principales visibles o mencionados en español (entre 1 y 12 ítems)."
            ),
            "portionGrams" to Schema.integer(
                description = "Si es comida sólida, peso total estimado de la porción en gramos (entero positivo realista, ej. 280). Si es bebida, puede coincidir aproximadamente con los cm³ o ser 0."
            ),
            "volumeCm3" to Schema.integer(
                description = "Si es bebida, cantidad total estimada en cm³ / ml según el tamaño visual de la taza, pocillo, vaso o botella (ej. 80 para pocillo de café, 200 para taza, 250 para vaso). Si el usuario indicó cm³ exactos, devuelve ese valor. Si es comida sólida, devuelve 0."
            ),
            "calories" to Schema.integer(
                description = "Calorías totales estimadas correspondientes a la porción (g o cm³) y a sus variantes (sin azúcar, diet, bajas calorías, descremado, etc.) en kcal."
            ),
            "proteinGrams" to Schema.integer(
                description = "Gramos totales estimados de proteína correspondientes a la porción (entero)."
            ),
            "carbsGrams" to Schema.integer(
                description = "Gramos totales estimados de hidratos de carbono correspondientes a la porción, ajustados según si tiene azúcar, edulcorante o es diet/light (entero)."
            ),
            "saturatedFatGrams" to Schema.integer(
                description = "Gramos totales estimados de grasas saturadas correspondientes a la porción, ajustados si es descremado/light/bajas calorías (entero)."
            ),
            "unsaturatedFatGrams" to Schema.integer(
                description = "Gramos totales estimados de grasas insaturadas (saludables, mono y poliinsaturadas) correspondientes a la porción (entero)."
            ),
            "fatGrams" to Schema.integer(
                description = "Gramos totales estimados de grasa (suma de saturadas + insaturadas) correspondientes a la porción (entero)."
            ),
            "coachComment" to Schema.string(
                description = "Resumen nutricional amable, bien redactado y cercano (1-2 frases, máximo 220 caracteres) en español describiendo el aporte del plato o bebida. Sin jerga militar ni mencionar la palabra presupuesto."
            ),
            "healthTip" to Schema.string(
                description = "Consejo práctico, cálido y bien redactado de salud y nutrición (1-2 frases, máximo 240 caracteres) adaptado a este plato o bebida (hidratación, fibra, grasas saludables, azúcar, digestión o cómo equilibrar la siguiente comida)."
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = dishSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (never MINIMAL)
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val bodyIndexSchema = Schema.obj(
        properties = mapOf(
            "bodyMassIndex" to Schema.double(
                description = "Índice de masa corporal numérico (peso en kg dividido por altura en metros al cuadrado), redondeado a 1 decimal (ej. 24.5)."
            )
        )
    )

    private fun buildBodyIndexConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = bodyIndexSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val bodyIndexPrimaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildBodyIndexConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val bodyIndexFallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildBodyIndexConfig(ThinkingLevel.LOW)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Computes the numeric Body Mass Index (IMC) via Firebase AI Logic structured JSON output.
     */
    suspend fun calculateBodyIndexWithAi(
        weightKg: Double,
        heightCm: Double,
        ageYears: Int
    ): Double {
        val safeWeight = weightKg.coerceIn(30.0, 300.0)
        val safeHeightCm = heightCm.coerceIn(100.0, 250.0)
        val heightMeters = safeHeightCm / 100.0
        val heightMetersStr = String.format(Locale.US, "%.2f", heightMeters)
        val weightKgStr = String.format(Locale.US, "%.1f", safeWeight)
        val safeAge = ageYears.coerceIn(13, 110)

        val promptText = buildString {
            appendLine("Calcula exactamente el índice de masa corporal (IMC = peso_kg / (altura_m * altura_m)) usando estos datos:")
            appendLine("- Peso: $weightKgStr kg")
            appendLine("- Altura: $heightMetersStr m")
            appendLine("- Edad: $safeAge años")
            appendLine("Devuelve únicamente el número en el campo 'bodyMassIndex' redondeado a 1 decimal. No devuelvas categorías, diagnósticos ni texto adicional.")
        }

        val jsonString = runWithFallback(
            primary = bodyIndexPrimaryModel,
            fallback = bodyIndexFallbackModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("La IA no devolvió un valor de índice corporal.")
        }

        val json = JSONObject(jsonString)
        val value = json.getDouble("bodyMassIndex")
        if (value.isNaN() || value.isInfinite() || value <= 0.0) {
            throw IllegalStateException("Valor numérico inválido para índice corporal.")
        }
        return (value * 10.0).roundToInt() / 10.0
    }

    suspend fun analyzeDish(
        bitmap: Bitmap,
        coach: CoachPersona = CoachPersona.DEFAULT,
        caloriesSoFar: Int,
        calorieGoal: Int,
        proteinSoFar: Int,
        proteinGoal: Int,
        dishHint: String = "",
        consumptionType: ConsumptionType = ConsumptionType.AUTO,
        manualAmount: Int? = null,
        dietModifiers: List<String> = emptyList()
    ): DishScanResult {
        val scaledBitmap = scaleBitmapForAi(bitmap, maxDimension = 1024)
        val cleanHint = dishHint.trim().take(160)
        val safeAmount = manualAmount?.takeIf { it in 5..5000 }
        val cleanModifiers = dietModifiers.map { it.trim() }.filter { it.isNotBlank() }.take(8)

        val promptText = buildString {
            appendLine("Eres el asistente de nutrición y bienestar de 'CalorIA' ('Tu plato, tu salud inteligente.').")
            appendLine("Hablas siempre en español con un tono sumamente amable, respetuoso, claro y bien redactado, como un nutricionista cercano que acompaña sin juzgar.")
            appendLine("PROHIBIDO usar palabras como 'recluta', 'presupuesto', jerga militar, sarcasmo o personajes teatrales.")
            appendLine("Analiza la foto para determinar si se trata de una comida sólida o una bebida.")
            when (consumptionType) {
                ConsumptionType.BEVERAGE -> {
                    appendLine("La persona indicó que es una BEBIDA: establece 'isBeverage' = true.")
                    appendLine("Primero evalúa visualmente la dimensión de la taza, pocillo, vaso, copa o botella (ej. pocillo de café ~70-100 cm³, taza mediana ~180-220 cm³, vaso ~250 cm³, tazón ~320-380 cm³) y descríbela en 'containerDescription'.")
                    if (safeAmount != null) {
                        appendLine("La persona indicó manualmente que consumirá exactamente $safeAmount cm³. Usa exactamente $safeAmount en 'volumeCm3' y calcula calorías y macros en base a esos $safeAmount cm³.")
                    } else {
                        appendLine("Estima con precisión realista los cm³ visibles en 'volumeCm3' según el tamaño del recipiente y el nivel de llenado.")
                    }
                }
                ConsumptionType.FOOD -> {
                    appendLine("La persona indicó que es una COMIDA: establece 'isBeverage' = false y 'volumeCm3' = 0.")
                    if (safeAmount != null) {
                        appendLine("Peso exacto indicado manualmente por la persona: $safeAmount gramos. Usa exactamente $safeAmount en 'portionGrams' y calcula calorías y macros para esos $safeAmount gramos.")
                    } else {
                        appendLine("Estima el peso total visible de la porción en gramos ('portionGrams') usando referencias visuales (plato, cubiertos, densidad).")
                    }
                }
                ConsumptionType.AUTO -> {
                    appendLine("Detecta automáticamente si es bebida ('isBeverage' = true) o comida ('isBeverage' = false).")
                    appendLine("Si es una bebida (ej. café, té, licuado, jugo, gaseosa, leche), calcula primero la dimensión de la taza, pocillo o vaso en 'containerDescription' y estima el volumen en cm³ en 'volumeCm3'.")
                    if (safeAmount != null) {
                        appendLine("Cantidad indicada manualmente por la persona: $safeAmount (gramos si es comida, cm³ si es bebida). Respeta esa cantidad exacta para calcular todos los valores nutricionales.")
                    } else {
                        appendLine("Si es comida, estima el peso realista en gramos ('portionGrams'); si es bebida, estima el volumen realista en cm³ ('volumeCm3').")
                    }
                }
            }
            if (cleanHint.isNotBlank()) {
                appendLine("Aclaración opcional escrita por la persona para evitar errores en la foto: \"$cleanHint\". Úsala como guía principal.")
            }
            if (cleanModifiers.isNotEmpty()) {
                appendLine("OPCIONES / VARIANTES NUTRICIONALES INDICADAS POR LA PERSONA: ${cleanModifiers.joinToString(", ")}.")
                appendLine("MUY IMPORTANTE: Ajusta calorías, hidratos de carbono, azúcares y grasas saturadas de forma realista según estas variantes (por ejemplo: 'Sin azúcar' o 'Con edulcorante' o 'Diet / Zero' reduce drásticamente hidratos y calorías; 'Con azúcar' suma aprox. 1-2 cucharaditas según tamaño; 'Diet / Light', 'Bajas calorías' o 'Descremado' reduce grasas saturadas y calorías en quesos, mermeladas, yogures o leches).")
            }
            appendLine("Contexto del día ANTES de este registro:")
            appendLine("- Calorías registradas hoy: $caloriesSoFar kcal de una meta diaria de $calorieGoal kcal.")
            appendLine("- Proteína registrada hoy: $proteinSoFar g de una meta diaria de $proteinGoal g.")
            appendLine("Reglas:")
            appendLine("1. Identifica el nombre del plato o bebida y sus ingredientes principales en español.")
            appendLine("2. Estima calorías, proteínas (g), hidratos de carbono (g), grasas saturadas (g), grasas insaturadas (g) y grasas totales (g).")
            appendLine("3. En 'coachComment', escribe un comentario amable y bien redactado (1-2 frases) explicando el aporte nutricional.")
            appendLine("4. En 'healthTip', brinda un consejo práctico, cálido y bien redactado de salud (1-2 frases).")
            appendLine("5. Si la imagen no muestra comida ni bebida clara y no hay descripción válida, estima 0 en todo e indícalo con amabilidad.")
        }

        val inputContent = content {
            image(scaledBitmap)
            text(promptText)
        }

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        return parseDishResponse(
            jsonString = jsonString,
            coach = coach,
            fallbackDishName = cleanHint.ifBlank { if (consumptionType == ConsumptionType.BEVERAGE) "Bebida analizada" else "Plato analizado" },
            forcedType = consumptionType,
            forcedAmount = safeAmount,
            dietTags = cleanModifiers
        )
    }

    /**
     * Text-only nutrition estimator when the user enters a food (grams) or beverage (cm³) + optional diet/sugar variants manually.
     */
    suspend fun estimateDishByAmount(
        dishName: String,
        isBeverage: Boolean,
        amount: Int,
        dietModifiers: List<String>,
        caloriesSoFar: Int,
        calorieGoal: Int,
        proteinSoFar: Int,
        proteinGoal: Int
    ): DishScanResult {
        val cleanDish = dishName.trim().take(120)
        val safeAmount = amount.coerceIn(5, 5000)
        val cleanModifiers = dietModifiers.map { it.trim() }.filter { it.isNotBlank() }.take(8)
        val unitLabel = if (isBeverage) "cm³" else "gramos"

        val promptText = buildString {
            appendLine("Eres el asistente de nutrición y bienestar de 'CalorIA' ('Tu plato, tu salud inteligente.').")
            appendLine("Hablas siempre en español con un tono sumamente amable, respetuoso, claro y bien redactado.")
            appendLine("PROHIBIDO usar palabras como 'recluta', 'presupuesto', jerga militar, sarcasmo o personajes teatrales.")
            appendLine("Calcula con precisión nutricional el siguiente registro:")
            appendLine("- Tipo: ${if (isBeverage) "BEBIDA (isBeverage = true)" else "COMIDA (isBeverage = false)"}")
            appendLine("- Nombre / descripción: \"$cleanDish\"")
            appendLine("- Cantidad exacta: $safeAmount $unitLabel")
            if (cleanModifiers.isNotEmpty()) {
                appendLine("- Variantes seleccionadas (MUY IMPORTANTE ajustar calorías, azúcares y grasas en consecuencia): ${cleanModifiers.joinToString(", ")}.")
            }
            appendLine("Contexto del día ANTES de este registro:")
            appendLine("- Calorías registradas hoy: $caloriesSoFar kcal de una meta diaria de $calorieGoal kcal.")
            appendLine("- Proteína registrada hoy: $proteinSoFar g de una meta diaria de $proteinGoal g.")
            appendLine("Reglas:")
            if (isBeverage) {
                appendLine("1. Devuelve 'isBeverage' = true, 'volumeCm3' = $safeAmount y una 'containerDescription' amigable (ej. 'Porción de $safeAmount cm³').")
            } else {
                appendLine("1. Devuelve 'isBeverage' = false, 'portionGrams' = $safeAmount y 'volumeCm3' = 0.")
            }
            appendLine("2. Calcula con precisión para exactamente $safeAmount $unitLabel: calorías, proteínas (g), hidratos de carbono (g), grasas saturadas (g), grasas insaturadas (g) y grasas totales (g), respetando fielmente variantes como sin azúcar, con azúcar, diet/light, bajas calorías o descremado.")
            appendLine("3. Lista en 'ingredients' los ingredientes principales.")
            appendLine("4. En 'coachComment', redacta 1-2 frases amables sobre el aporte de esta porción de $safeAmount $unitLabel.")
            appendLine("5. En 'healthTip', comparte un consejo práctico y cálido de salud.")
        }

        val inputContent = content {
            text(promptText)
        }

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        return parseDishResponse(
            jsonString = jsonString,
            coach = CoachPersona.DEFAULT,
            fallbackDishName = cleanDish.ifBlank { if (isBeverage) "Bebida calculada" else "Plato calculado" },
            forcedType = if (isBeverage) ConsumptionType.BEVERAGE else ConsumptionType.FOOD,
            forcedAmount = safeAmount,
            dietTags = cleanModifiers
        )
    }

    private fun parseDishResponse(
        jsonString: String,
        coach: CoachPersona,
        fallbackDishName: String,
        forcedType: ConsumptionType,
        forcedAmount: Int?,
        dietTags: List<String>
    ): DishScanResult {
        if (jsonString.isBlank()) {
            throw IllegalStateException("CalorIA devolvió una respuesta vacía. Intenta de nuevo en unos segundos.")
        }

        val json = JSONObject(jsonString)
        val dishName = json.optString("dishName", fallbackDishName).trim().ifBlank { fallbackDishName }
        val isBeverage = when (forcedType) {
            ConsumptionType.BEVERAGE -> true
            ConsumptionType.FOOD -> false
            ConsumptionType.AUTO -> json.optBoolean("isBeverage", false)
        }
        val containerDescription = json.optString("containerDescription", "").trim().take(100)
        val ingredientsJson = json.optJSONArray("ingredients")
        val ingredients = buildList {
            if (ingredientsJson != null) {
                for (i in 0 until ingredientsJson.length()) {
                    val item = ingredientsJson.optString(i).trim()
                    if (item.isNotBlank()) add(item)
                }
            }
        }
        val calories = json.optInt("calories", 0).coerceIn(0, 10000)
        val rawPortionGrams = json.optInt("portionGrams", 0).coerceIn(0, 5000)
        val rawVolumeCm3 = json.optInt("volumeCm3", 0).coerceIn(0, 5000)

        val volumeCm3 = if (isBeverage) {
            when {
                forcedAmount != null -> forcedAmount.coerceIn(5, 5000)
                rawVolumeCm3 > 0 -> rawVolumeCm3
                rawPortionGrams > 0 -> rawPortionGrams
                else -> 200
            }
        } else {
            0
        }

        val portionGrams = if (!isBeverage) {
            when {
                forcedAmount != null -> forcedAmount.coerceIn(5, 5000)
                rawPortionGrams > 0 -> rawPortionGrams
                calories > 0 -> (calories * 0.55).roundToInt().coerceIn(50, 1200)
                else -> 0
            }
        } else {
            0
        }

        val proteinGrams = json.optInt("proteinGrams", 0).coerceIn(0, 500)
        val carbsGrams = json.optInt("carbsGrams", 0).coerceIn(0, 1000)
        val rawSatFat = json.optInt("saturatedFatGrams", -1)
        val rawUnsatFat = json.optInt("unsaturatedFatGrams", -1)
        val rawTotalFat = json.optInt("fatGrams", 0).coerceIn(0, 500)

        val satFat = when {
            rawSatFat >= 0 -> rawSatFat.coerceIn(0, 300)
            rawTotalFat > 0 -> (rawTotalFat * 0.35).roundToInt()
            else -> 0
        }
        val unsatFat = when {
            rawUnsatFat >= 0 -> rawUnsatFat.coerceIn(0, 300)
            rawTotalFat > 0 -> (rawTotalFat - satFat).coerceAtLeast(0).coerceIn(0, 300)
            else -> 0
        }
        val totalFat = maxOf(rawTotalFat, satFat + unsatFat).coerceIn(0, 500)

        val coachComment = json.optString("coachComment", "").trim()
        val healthTip = json.optString(
            "healthTip",
            if (isBeverage) {
                "Alternar tus infusiones o bebidas con agua fresca ayuda a mantener una hidratación óptima durante todo el día."
            } else {
                "Acompaña tu comida con un vaso de agua fresca y vegetales variados para favorecer la digestión y la saciedad."
            }
        ).trim()

        return DishScanResult(
            dishName = dishName.take(120),
            ingredients = ingredients.take(25),
            isBeverage = isBeverage,
            portionGrams = portionGrams,
            volumeCm3 = volumeCm3,
            containerDescription = containerDescription,
            dietTags = dietTags.take(8),
            calories = calories,
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = totalFat,
            saturatedFatGrams = satFat,
            unsaturatedFatGrams = unsatFat,
            coachComment = coachComment.take(500),
            healthTip = healthTip.take(400),
            coachPersona = coach
        )
    }

    private fun scaleBitmapForAi(source: Bitmap, maxDimension: Int): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxDimension) return source
        val scale = maxDimension.toFloat() / largest.toFloat()
        val newW = max(1, (source.width * scale).roundToInt())
        val newH = max(1, (source.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(source, newW, newH, true)
    }
}
