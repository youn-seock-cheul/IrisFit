package com.example.myapplication.session

import java.util.UUID

class WorkoutCompletion(private val repository: CompletionRepository) {
    data class Result(val records: List<CompletionRecord>, val newlySaved: Boolean)
    private var activeId: String? = null
    private var routine: String? = null
    private var pending: CompletionRecord? = null
    private var saved = false

    @Synchronized fun start(routineId: String): String {
        require(routineId == "eye_gym" || routineId == "smooth_pursuit")
        return UUID.randomUUID().toString().also {
            activeId = it
            routine = routineId
            pending = null
            saved = false
        }
    }

    @Synchronized fun save(
        id: String,
        routineId: String,
        completedAt: Long,
        localDate: String,
        plannedDurationSeconds: Int = 20
    ): kotlin.Result<Result> {
        return try {
            require(routineId == "eye_gym" || routineId == "smooth_pursuit")
            require(UUID.fromString(id).toString() == id)
            val currentRecords = repository.records()
            val persisted = currentRecords.firstOrNull { it.sessionId == id }
            if (persisted != null) {
                require(persisted.routineId == routineId) { "Workout ID is already recorded for another routine." }
                return kotlin.Result.success(Result(currentRecords, false))
            }
            if (activeId == null) {
                activeId = id
                routine = routineId
            }
            require(id == activeId && routineId == routine) { "Workout session is no longer active." }
            val safeDuration = if (plannedDurationSeconds in setOf(20, 40, 60)) plannedDurationSeconds else 20
            val record = pending ?: CompletionRecord(
                id, completedAt, localDate, requireNotNull(routine), 1, safeDuration
            ).also { pending = it }
            val alreadySaved = currentRecords.any { it.sessionId == id }

            val saveResult = repository.save(record)
            if (saveResult.isFailure) {
                return kotlin.Result.failure(saveResult.exceptionOrNull() ?: IllegalStateException("Unknown save error"))
            }
            val records = saveResult.getOrThrow()
            saved = true
            kotlin.Result.success(Result(records, !alreadySaved))
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }

    @Synchronized fun isSaved(id: String): Boolean = id == activeId && saved
}
