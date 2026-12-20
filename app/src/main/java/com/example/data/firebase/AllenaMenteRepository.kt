package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AGE_COHORTS
import com.example.data.model.AppTheme
import com.example.data.model.DailyStat
import com.example.data.model.FeedbackCategory
import com.example.data.model.GAMES_CATALOG
import com.example.data.model.MascotType
import com.example.data.model.SessionResult
import com.example.data.model.TrainingSession
import com.example.data.model.UserBadge
import com.example.data.model.UserProfile
import com.example.engine.AchievementBadge
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.Timestamp
import com.example.engine.ProgressionCalculator
import kotlinx.coroutines.withTimeoutOrNull
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AllenaMenteRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Utente non autenticato con Google." }
        return uid
    }

    fun todayDateKey(): String = ProgressionCalculator.dateKey()

    fun currentMonthKey(): String = ProgressionCalculator.monthKey()

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRecentSessions(userId: String, limitCount: Long = 40L): Flow<List<TrainingSession>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/sessions"
        emitAll(
            db.collection("users").document(userId).collection("sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limitCount)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TrainingSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeDailyStats(userId: String, limitDays: Long = 30L): Flow<List<DailyStat>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/dailyStats"
        emitAll(
            db.collection("users").document(userId).collection("dailyStats")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(limitDays)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyStat::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBadges(userId: String): Flow<List<UserBadge>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/badges"
        emitAll(
            db.collection("users").document(userId).collection("badges")
                .orderBy("unlockedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserBadge::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun unlockBadges(
        userId: String,
        badges: List<AchievementBadge>
    ): Result<List<String>> {
        if (badges.isEmpty()) return Result.success(emptyList())
        val path = "users/$userId/badges"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }

            val badgesCol = db.collection("users").document(uid).collection("badges")
            val existingIds = badgesCol.get().await().documents.map { it.id }.toSet()
            val toCreate = badges
                .distinctBy { it.id }
                .filter { badge ->
                    val cleanId = badge.id.trim()
                    cleanId.length in 2..40 &&
                        cleanId.matches(Regex("^[a-zA-Z0-9_\\-]+$")) &&
                        cleanId !in existingIds
                }

            if (toCreate.isEmpty()) return Result.success(emptyList())

            val batch = db.batch()
            val createdIds = mutableListOf<String>()
            for (badge in toCreate) {
                val badgeId = badge.id.trim()
                val docRef = badgesCol.document(badgeId)
                val payload = mapOf(
                    "userId" to uid,
                    "badgeId" to badgeId,
                    "titleIt" to badge.titleIt.trim().take(60).ifBlank { badgeId },
                    "tier" to badge.tier.name,
                    "category" to badge.category.name,
                    "milestoneValue" to badge.currentValue.coerceIn(0, 100000),
                    "unlockedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, payload)
                createdIds.add(badgeId)
            }
            batch.commit().await()
            Result.success(createdIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitFeedback(
        userId: String,
        displayName: String,
        category: FeedbackCategory,
        message: String,
        appVersion: String
    ): Result<String> {
        val path = "feedback"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }

            val cleanMessage = message.trim().take(1000)
            require(cleanMessage.length >= 5) {
                "Inserisci almeno 5 caratteri per descrivere il feedback."
            }
            val safeName = displayName.trim().take(50).ifBlank { "Esploratore" }
            val safeVersion = appVersion.trim().take(30).ifBlank { "1.0" }

            val docRef = db.collection("feedback").document()
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "category" to category.name,
                "message" to cleanMessage,
                "appVersion" to safeVersion,
                "status" to "NEW",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureProfileExists(userId: String, googleDisplayName: String?): Result<UserProfile> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) {
                    // Monthly Streak Freeze refill & midnight gap evaluation
                    val refilled = evaluateStreakFreezeRefill(uid, existing)
                    return Result.success(refilled)
                }
            }

            val cleanName = (googleDisplayName?.trim()?.take(50)).takeIf { !it.isNullOrBlank() } ?: "Esploratore"
            val monthKey = currentMonthKey()
            val initialLevels = GAMES_CATALOG.associate { it.id to 1L }
            val createPayload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "ageCohort" to "25-34",
                "termsAccepted" to false,
                "calibrationCompleted" to false,
                "selectedTheme" to AppTheme.ZEN_PEBBLE.name,
                "selectedMascot" to MascotType.OWL.name,
                "soundEnabled" to true,
                "zenFlowMode" to false,
                "reminderEnabled" to false,
                "reminderHour" to 9,
                "reminderMinute" to 0,
                "currentStreak" to 0,
                "bestStreak" to 0,
                "streakFreezesAvailable" to 1,
                "lastFreezeRefillMonth" to monthKey,
                "logicScore" to 50,
                "memoryScore" to 50,
                "reflexScore" to 50,
                "empathyScore" to 50,
                "speedIndex" to 500,
                "unlockedLevels" to initialLevels,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(createPayload).await()
            val created = UserProfile(
                id = uid,
                userId = uid,
                displayName = cleanName,
                lastFreezeRefillMonth = monthKey,
                unlockedLevels = initialLevels
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun evaluateStreakFreezeRefill(uid: String, profile: UserProfile): UserProfile {
        val refreshed = ProgressionCalculator.streakOnAppOpen(profile, todayDateKey(), currentMonthKey())
        if (refreshed == profile) return profile
        val updates = mapOf<String, Any?>(
            "currentStreak" to refreshed.currentStreak,
            "streakFreezesAvailable" to refreshed.streakFreezesAvailable,
            "lastFreezeUsedDate" to refreshed.lastFreezeUsedDate,
            "lastFreezeRefillMonth" to refreshed.lastFreezeRefillMonth,
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        val task = db.collection("users").document(uid).update(updates)
        withTimeoutOrNull(SERVER_ACK_TIMEOUT_MS) { task.await() }
        return refreshed
    }

    suspend fun acceptOnboarding(userId: String, displayName: String, ageCohort: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeName = displayName.trim().take(50).ifBlank { "Esploratore" }
            val safeCohort = if (ageCohort in AGE_COHORTS) ageCohort else "25-34"
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "ageCohort" to safeCohort,
                    "termsAccepted" to true,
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

    suspend fun completeCalibration(
        userId: String,
        logicScore: Int?,
        memoryScore: Int?,
        reflexScore: Int?,
        empathyScore: Int?,
        speedIndex: Int?
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val payload = mutableMapOf<String, Any>(
                "calibrationCompleted" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            logicScore?.let { payload["logicScore"] = it.coerceIn(0, 100) }
            memoryScore?.let { payload["memoryScore"] = it.coerceIn(0, 100) }
            reflexScore?.let { payload["reflexScore"] = it.coerceIn(0, 100) }
            empathyScore?.let { payload["empathyScore"] = it.coerceIn(0, 100) }
            speedIndex?.let { payload["speedIndex"] = it.coerceIn(0, 1000) }

            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        userId: String,
        theme: AppTheme? = null,
        mascot: MascotType? = null,
        soundEnabled: Boolean? = null,
        zenFlowMode: Boolean? = null,
        reminderEnabled: Boolean? = null,
        reminderHour: Int? = null,
        reminderMinute: Int? = null,
        displayName: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            theme?.let { updates["selectedTheme"] = it.name }
            mascot?.let { updates["selectedMascot"] = it.name }
            soundEnabled?.let { updates["soundEnabled"] = it }
            zenFlowMode?.let { updates["zenFlowMode"] = it }
            reminderEnabled?.let { updates["reminderEnabled"] = it }
            reminderHour?.let { updates["reminderHour"] = it.coerceIn(0, 23) }
            reminderMinute?.let { updates["reminderMinute"] = it.coerceIn(0, 59) }
            displayName?.trim()?.take(50)?.takeIf { it.isNotBlank() }?.let {
                updates["displayName"] = it
            }

            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Records an official session and the resulting progression in ONE atomic [WriteBatch]
     * (session + daily aggregate + profile). Firestore applies the batch to the local cache
     * immediately, so the UI updates offline too; the server acknowledgement is awaited only
     * briefly — when offline the batch stays queued and is synced automatically later.
     */
    suspend fun recordSessionAndProgress(
        userId: String,
        currentProfile: UserProfile,
        todayStat: DailyStat?,
        result: SessionResult,
        dateKey: String = todayDateKey()
    ): Result<ProgressionCalculator.Outcome> {
        val sessionPath = "users/$userId/sessions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }
            val userRef = db.collection("users").document(uid)
            val dailyRef = userRef.collection("dailyStats").document(dateKey)

            // Cache-first read: instant and offline-safe; the snapshot listener keeps it fresh.
            val cachedDaily = runCatching { dailyRef.get(Source.CACHE).await() }
                .getOrNull()
                ?.takeIf { it.exists() }
                ?.toObject(DailyStat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val previousDaily = cachedDaily ?: todayStat?.takeIf { it.dateKey == dateKey }
            val dailyExists = previousDaily != null

            val outcome = ProgressionCalculator.apply(currentProfile, previousDaily, result, dateKey)
            val daily = outcome.daily
            val p = outcome.profile

            val batch = db.batch()
            batch.set(
                userRef.collection("sessions").document(),
                mapOf<String, Any?>(
                    "userId" to uid,
                    "gameId" to result.gameId.take(40),
                    "pillar" to result.pillar.name,
                    "level" to result.level.coerceIn(1, 100),
                    "score" to result.score.coerceIn(0, 10000),
                    "accuracyPercent" to result.accuracyPercent.coerceIn(0, 100),
                    "avgReactionMs" to result.avgReactionMs.coerceIn(0, 60000),
                    "durationSec" to result.durationSec.coerceIn(0, 3600),
                    "zenModeUsed" to result.zenModeUsed,
                    "duelSeed" to result.duelSeed?.coerceAtLeast(0),
                    "dateKey" to dateKey,
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            )
            val dailyValues = mapOf<String, Any>(
                "sessionsCount" to daily.sessionsCount,
                "totalScore" to daily.totalScore,
                "logicCompleted" to daily.logicCompleted,
                "memoryCompleted" to daily.memoryCompleted,
                "reflexCompleted" to daily.reflexCompleted,
                "empathyCompleted" to daily.empathyCompleted,
                "avgAccuracy" to daily.avgAccuracy,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (dailyExists) {
                batch.update(dailyRef, dailyValues)
            } else {
                batch.set(
                    dailyRef,
                    dailyValues + mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                userRef,
                mapOf<String, Any?>(
                    "currentStreak" to p.currentStreak,
                    "bestStreak" to p.bestStreak,
                    "streakFreezesAvailable" to p.streakFreezesAvailable,
                    "lastWorkoutDate" to dateKey,
                    "lastFreezeUsedDate" to p.lastFreezeUsedDate,
                    "logicScore" to p.logicScore,
                    "memoryScore" to p.memoryScore,
                    "reflexScore" to p.reflexScore,
                    "empathyScore" to p.empathyScore,
                    "speedIndex" to p.speedIndex,
                    "unlockedLevels" to p.unlockedLevels,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            )

            val commit = batch.commit()
            commit.addOnFailureListener { e -> handleFirestoreError(e, OperationType.WRITE, sessionPath) }
            // Wait briefly for the server; offline the write remains queued in the local cache.
            withTimeoutOrNull(SERVER_ACK_TIMEOUT_MS) { commit.await() }
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, sessionPath)
            Result.failure(e)
        }
    }

    /**
     * Merges offline progress saved in [LocalProgressStore] into the signed-in user's Firestore
     * account using deterministic document IDs (`local_<id>`) so re-running is strictly idempotent.
     * Returns the count of newly imported sessions, daily stats, and badges.
     */
    suspend fun importLocalProgress(
        userId: String,
        cloudProfile: UserProfile,
        snapshot: com.example.data.local.LocalProgressStore.Snapshot
    ): Result<Int> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }
            val userRef = db.collection("users").document(uid)
            val existingDailyKeys = runCatching {
                userRef.collection("dailyStats").get().await().documents.map { it.id }.toSet()
            }.getOrDefault(emptySet())
            val existingBadgeIds = runCatching {
                userRef.collection("badges").get().await().documents.map { it.id }.toSet()
            }.getOrDefault(emptySet())

            val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
            var importedCount = 0

            val validIdRegex = Regex("^[a-zA-Z0-9_\\-]+$")
            for (s in snapshot.sessions.take(200)) {
                val cleanSuffix = s.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100).ifBlank { continue }
                val docId = "local_$cleanSuffix".take(128)
                val dateKey = s.dateKey.takeIf { it.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")) } ?: todayDateKey()
                val pillar = com.example.data.model.CognitivePillar.fromRaw(s.pillar).name
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "gameId" to s.gameId.take(40).ifBlank { "quick-math" },
                    "pillar" to pillar,
                    "level" to s.level.coerceIn(1, 100),
                    "score" to s.score.coerceIn(0, 10000),
                    "accuracyPercent" to s.accuracyPercent.coerceIn(0, 100),
                    "avgReactionMs" to s.avgReactionMs.coerceIn(0, 60000),
                    "durationSec" to s.durationSec.coerceIn(0, 3600),
                    "zenModeUsed" to s.zenModeUsed,
                    "duelSeed" to s.duelSeed?.coerceAtLeast(0),
                    "dateKey" to dateKey,
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                val ref = userRef.collection("sessions").document(docId)
                ops.add { batch -> batch.set(ref, payload) }
                importedCount++
            }

            for (d in snapshot.dailyStats.take(120)) {
                if (!d.dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) continue
                if (d.dateKey in existingDailyKeys) continue
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "dateKey" to d.dateKey,
                    "sessionsCount" to d.sessionsCount.coerceIn(0, 500),
                    "totalScore" to d.totalScore.coerceIn(0, 1_000_000),
                    "logicCompleted" to d.logicCompleted,
                    "memoryCompleted" to d.memoryCompleted,
                    "reflexCompleted" to d.reflexCompleted,
                    "empathyCompleted" to d.empathyCompleted,
                    "avgAccuracy" to d.avgAccuracy.coerceIn(0, 100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val ref = userRef.collection("dailyStats").document(d.dateKey)
                ops.add { batch -> batch.set(ref, payload) }
                importedCount++
            }

            for (b in snapshot.badges) {
                val bid = b.badgeId.trim()
                if (bid.length !in 2..40 || !validIdRegex.matches(bid) || bid in existingBadgeIds) continue
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "badgeId" to bid,
                    "titleIt" to b.titleIt.trim().take(60).ifBlank { bid },
                    "tier" to com.example.data.model.BadgeTier.fromRaw(b.tier).name,
                    "category" to com.example.data.model.BadgeCategory.fromRaw(b.category).name,
                    "milestoneValue" to b.milestoneValue.coerceIn(0, 100000),
                    "unlockedAt" to FieldValue.serverTimestamp()
                )
                val ref = userRef.collection("badges").document(bid)
                ops.add { batch -> batch.set(ref, payload) }
                importedCount++
            }

            snapshot.profile?.let { local ->
                val mergedLevels = cloudProfile.unlockedLevels.toMutableMap()
                local.unlockedLevels.forEach { (gameId, localLv) ->
                    val currentLv = mergedLevels[gameId] ?: 1L
                    mergedLevels[gameId] = maxOf(currentLv, localLv.coerceIn(1L, 100L))
                }
                val mergedBest = maxOf(cloudProfile.bestStreak, local.bestStreak).coerceIn(0, 100000)
                val localDate = local.lastWorkoutDate.orEmpty()
                val cloudDate = cloudProfile.lastWorkoutDate.orEmpty()
                val mergedStreak = when {
                    localDate > cloudDate -> local.currentStreak
                    localDate == cloudDate -> maxOf(cloudProfile.currentStreak, local.currentStreak)
                    else -> cloudProfile.currentStreak
                }.coerceIn(0, mergedBest)
                val lastWorkout = when {
                    localDate > cloudDate -> local.lastWorkoutDate
                    else -> cloudProfile.lastWorkoutDate
                }
                val useLocalRatings = !cloudProfile.calibrationCompleted && snapshot.sessions.isNotEmpty()
                val profileUpdates = mapOf<String, Any?>(
                    "calibrationCompleted" to (cloudProfile.calibrationCompleted || local.calibrationCompleted),
                    "currentStreak" to mergedStreak,
                    "bestStreak" to mergedBest,
                    "lastWorkoutDate" to lastWorkout,
                    "logicScore" to (if (useLocalRatings) local.logicScore else cloudProfile.logicScore).coerceIn(0, 100),
                    "memoryScore" to (if (useLocalRatings) local.memoryScore else cloudProfile.memoryScore).coerceIn(0, 100),
                    "reflexScore" to (if (useLocalRatings) local.reflexScore else cloudProfile.reflexScore).coerceIn(0, 100),
                    "empathyScore" to (if (useLocalRatings) local.empathyScore else cloudProfile.empathyScore).coerceIn(0, 100),
                    "speedIndex" to (if (useLocalRatings) local.speedIndex else cloudProfile.speedIndex).coerceIn(0, 1000),
                    "unlockedLevels" to mergedLevels,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ops.add { batch -> batch.update(userRef, profileUpdates) }
            }

            ops.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { apply -> apply(batch) }
                val commit = batch.commit()
                withTimeoutOrNull(SERVER_ACK_TIMEOUT_MS) { commit.await() }
            }
            Result.success(importedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun exportAllDataJson(userId: String): Result<String> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val profileSnap = db.collection("users").document(uid).get().await()
            val sessionsSnap = db.collection("users").document(uid).collection("sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .get()
                .await()
            val dailySnap = db.collection("users").document(uid).collection("dailyStats")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(90)
                .get()
                .await()
            val badgesSnap = db.collection("users").document(uid).collection("badges")
                .orderBy("unlockedAt", Query.Direction.DESCENDING)
                .get()
                .await()
            val feedbackSnap = db.collection("feedback")
                .whereEqualTo("userId", uid)
                .get()
                .await()

            val root = JSONObject().apply {
                put("app", "AllenaMente")
                put("exportedAt", formatUtcIso(Date()))
                put("userId", uid)
                put("profile", docToJson(profileSnap.data))
                put(
                    "sessions",
                    JSONArray().apply {
                        sessionsSnap.documents.forEach { doc ->
                            put(docToJson(doc.data))
                        }
                    }
                )
                put(
                    "dailyStats",
                    JSONArray().apply {
                        dailySnap.documents.forEach { doc ->
                            put(docToJson(doc.data))
                        }
                    }
                )
                put(
                    "badges",
                    JSONArray().apply {
                        badgesSnap.documents.forEach { doc ->
                            put(docToJson(doc.data))
                        }
                    }
                )
                put(
                    "feedback",
                    JSONArray().apply {
                        feedbackSnap.documents.forEach { doc ->
                            put(docToJson(doc.data))
                        }
                    }
                )
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            val refs = buildList {
                for (sub in listOf("sessions", "dailyStats", "badges")) {
                    addAll(userRef.collection(sub).get().await().documents.map { it.reference })
                }
                addAll(
                    db.collection("feedback").whereEqualTo("userId", uid).get().await()
                        .documents.map { it.reference }
                )
                add(userRef)
            }
            // Firestore batches hold at most 500 operations.
            refs.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            // Also remove the Firebase Auth account. This needs a recent sign-in: if it fails the
            // user is signed out anyway and every stored document is already gone.
            runCatching { auth.currentUser?.delete()?.await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        /** Max wait for a server ack before treating a write as queued offline. */
        const val SERVER_ACK_TIMEOUT_MS = 2_500L

        /** Formats a [Date] in UTC ISO-8601 format (`yyyy-MM-dd'T'HH:mm:ss'Z'`). */
        fun formatUtcIso(date: Date): String =
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                .format(date)

        /** Converts Firestore values (Timestamp, nested maps, lists) into JSON-friendly values. */
        fun toJsonValue(value: Any?): Any? = when (value) {
            null -> JSONObject.NULL
            is Timestamp -> formatUtcIso(value.toDate())
            is Map<*, *> -> JSONObject().apply { value.forEach { (k, v) -> put(k.toString(), toJsonValue(v)) } }
            is List<*> -> JSONArray().apply { value.forEach { put(toJsonValue(it)) } }
            else -> value
        }

        fun docToJson(data: Map<String, Any>?): JSONObject =
            toJsonValue(data ?: emptyMap<String, Any>()) as JSONObject
    }
}
