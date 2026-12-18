package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.CoachPersona
import com.example.model.DailyActivity
import com.example.model.DateKeys
import com.example.model.FitnessGoal
import com.example.model.MealEntry
import com.example.model.NutritionCalculator
import com.example.model.Somatotype
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MrCaloriasRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para guardar tus datos.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("La sesión cambió; operación cancelada.")
        }
        return uid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeMeals(userId: String): Flow<List<MealEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/meals"
        emitAll(
            db.collection("users").document(uid).collection("meals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MealEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeDailyActivities(userId: String): Flow<List<DailyActivity>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/dailyActivities"
        emitAll(
            db.collection("users").document(uid).collection("dailyActivities")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyActivity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        uid: String,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun ensureInitialProfile(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val defaultGoals = NutritionCalculator.calculateDailyGoals(
                    weightKg = 75.0,
                    heightCm = 175.0,
                    ageYears = 28,
                    somatotype = Somatotype.MESOMORFO,
                    goal = FitnessGoal.MANTENER
                )
                val payload = mapOf(
                    "userId" to uid,
                    "selectedCoach" to CoachPersona.DEFAULT.name,
                    "weightKg" to 75.0,
                    "heightCm" to 175.0,
                    "ageYears" to 28,
                    "somatotype" to Somatotype.MESOMORFO.name,
                    "goal" to FitnessGoal.MANTENER.name,
                    "dailyCalorieGoal" to defaultGoals.calories,
                    "dailyProteinGoal" to defaultGoals.proteinGrams,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCoachPersona(userId: String, coach: CoachPersona): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                ensureInitialProfile(uid).getOrThrow()
            }
            docRef.update(
                mapOf(
                    "selectedCoach" to coach.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBodyProfile(
        userId: String,
        coach: CoachPersona,
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        somatotype: Somatotype,
        goal: FitnessGoal
    ): Result<NutritionCalculator.DailyGoals> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeWeight = weightKg.coerceIn(30.0, 300.0)
            val safeHeight = heightCm.coerceIn(100.0, 250.0)
            val safeAge = ageYears.coerceIn(13, 110)
            val goals = NutritionCalculator.calculateDailyGoals(
                weightKg = safeWeight,
                heightCm = safeHeight,
                ageYears = safeAge,
                somatotype = somatotype,
                goal = goal
            )
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "selectedCoach" to coach.name,
                        "weightKg" to safeWeight,
                        "heightCm" to safeHeight,
                        "ageYears" to safeAge,
                        "somatotype" to somatotype.name,
                        "goal" to goal.name,
                        "dailyCalorieGoal" to goals.calories,
                        "dailyProteinGoal" to goals.proteinGrams,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "selectedCoach" to coach.name,
                        "weightKg" to safeWeight,
                        "heightCm" to safeHeight,
                        "ageYears" to safeAge,
                        "somatotype" to somatotype.name,
                        "goal" to goal.name,
                        "dailyCalorieGoal" to goals.calories,
                        "dailyProteinGoal" to goals.proteinGrams,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(goals)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addMeal(
        userId: String,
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
        coachPersona: CoachPersona,
        coachComment: String,
        healthTip: String = "",
        scannedWithAi: Boolean,
        photoBase64: String = "",
        dateKey: String = DateKeys.todayKey(),
        year: Int = DateKeys.currentYear()
    ): Result<Unit> {
        var docPath = "users/$userId/meals"
        return try {
            val uid = requireUserId(userId)
            val cleanDish = dishName.trim().ifBlank { if (isBeverage) "Bebida escaneada" else "Plato escaneado" }.take(120)
            val cleanIngredients = ingredients
                .map { it.trim().take(60) }
                .filter { it.isNotBlank() }
                .take(25)
            val cleanDietTags = dietTags
                .map { it.trim().take(40) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(8)
            val cleanComment = coachComment.trim().take(500)
            val cleanHealthTip = healthTip.trim().take(400)
            val safePhotoBase64 = photoBase64.takeIf { it.isNotBlank() && it.length <= 120_000 }
            val safePortionGrams = portionGrams.coerceIn(0, 5000)
            val safeVolumeCm3 = volumeCm3.coerceIn(0, 5000)
            val safeSatFat = saturatedFatGrams.coerceIn(0, 300)
            val safeUnsatFat = unsaturatedFatGrams.coerceIn(0, 300)
            val safeTotalFat = maxOf(fatGrams, safeSatFat + safeUnsatFat).coerceIn(0, 500)

            val docRef = db.collection("users").document(uid).collection("meals").document()
            docPath = docRef.path

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("dateKey", dateKey)
                put("year", year.coerceIn(2020, 2100))
                put("dishName", cleanDish)
                put("ingredients", cleanIngredients)
                put("isBeverage", isBeverage)
                put("portionGrams", safePortionGrams)
                put("volumeCm3", safeVolumeCm3)
                put("dietTags", cleanDietTags)
                put("calories", calories.coerceIn(0, 10000))
                put("proteinGrams", proteinGrams.coerceIn(0, 500))
                put("carbsGrams", carbsGrams.coerceIn(0, 1000))
                put("fatGrams", safeTotalFat)
                put("saturatedFatGrams", safeSatFat)
                put("unsaturatedFatGrams", safeUnsatFat)
                put("coachPersona", coachPersona.name)
                put("coachComment", cleanComment)
                put("healthTip", cleanHealthTip)
                put("scannedWithAi", scannedWithAi)
                if (safePhotoBase64 != null) {
                    put("photoBase64", safePhotoBase64)
                }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMeal(userId: String, mealId: String): Result<Unit> {
        val docPath = "users/$userId/meals/$mealId"
        return try {
            val uid = requireUserId(userId)
            require(mealId.isNotBlank()) { "El ID del plato no puede estar vacío." }
            db.collection("users").document(uid)
                .collection("meals").document(mealId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncDailyActivity(
        userId: String,
        dateKey: String,
        year: Int,
        steps: Int,
        bonusCalories: Int,
        activitySummary: String
    ): Result<Unit> {
        val docPath = "users/$userId/dailyActivities/$dateKey"
        return try {
            val uid = requireUserId(userId)
            val safeSteps = steps.coerceIn(0, 200_000)
            val safeBonus = bonusCalories.coerceIn(0, 5_000)
            val safeSummary = activitySummary.trim().take(160)
            val docRef = db.collection("users").document(uid)
                .collection("dailyActivities").document(dateKey)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "steps" to safeSteps,
                        "bonusCalories" to safeBonus,
                        "activitySummary" to safeSummary,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "year" to year.coerceIn(2020, 2100),
                        "steps" to safeSteps,
                        "bonusCalories" to safeBonus,
                        "activitySummary" to safeSummary,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
