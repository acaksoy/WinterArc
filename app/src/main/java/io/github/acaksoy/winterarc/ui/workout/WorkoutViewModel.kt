package io.github.acaksoy.winterarc.ui.workout

import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.acaksoy.winterarc.AppContainer
import io.github.acaksoy.winterarc.data.db.SessionFull
import io.github.acaksoy.winterarc.data.db.SessionSetEntity
import io.github.acaksoy.winterarc.data.repo.loggedSets
import io.github.acaksoy.winterarc.domain.Kg
import io.github.acaksoy.winterarc.domain.RecordKind
import io.github.acaksoy.winterarc.domain.Reps
import io.github.acaksoy.winterarc.domain.SessionRecords
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface WorkoutState {
    data object Loading : WorkoutState
    data object None : WorkoutState
    data class Active(val full: SessionFull, val records: Map<Long, Set<RecordKind>> = emptyMap()) : WorkoutState
}

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutViewModel(private val c: AppContainer) : ViewModel() {
    private val workouts = c.workouts

    val state: StateFlow<WorkoutState> = workouts.active
        .map { it?.id }.distinctUntilChanged()
        .flatMapLatest<Long?, WorkoutState> { id ->
            if (id == null) flowOf(WorkoutState.None)
            else combine(workouts.observe(id), workouts.priorBests(id)) { full, priors ->
                if (full == null || full.session.endedAt != null) WorkoutState.None
                else WorkoutState.Active(full, SessionRecords.recordSets(full.loggedSets(), priors))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkoutState.Loading)

    /** Best earlier set per exercise, for "Best 60 kg × 10". */
    val bests = mutableStateMapOf<Long, SessionSetEntity?>()

    fun loadBest(exerciseId: Long) {
        if (bests.containsKey(exerciseId)) return
        bests[exerciseId] = null
        viewModelScope.launch { bests[exerciseId] = workouts.bestSet(exerciseId) }
    }

    fun setWeight(setId: Long, text: String) {
        val g = Kg.parse(text) ?: return
        viewModelScope.launch { workouts.updateSet(setId, weightG = g) }
    }

    fun setReps(setId: Long, text: String) {
        val r = Reps.parse(text) ?: return
        viewModelScope.launch { workouts.updateSet(setId, reps = r) }
    }

    fun toggle(setId: Long) = viewModelScope.launch {
        c.celebrate(workouts.toggleSet(setId))
    }

    fun addSet(sessionExerciseId: Long) = viewModelScope.launch { workouts.addSet(sessionExerciseId) }
    fun removeSet(setId: Long) = viewModelScope.launch { workouts.removeSet(setId) }
    fun cycleRest(sessionExerciseId: Long) = viewModelScope.launch { workouts.cycleExerciseRest(sessionExerciseId) }
    fun setNote(exerciseId: Long, note: String) = viewModelScope.launch { c.plans.setNote(exerciseId, note) }
    fun addExercises(sessionId: Long, ids: List<Long>) = viewModelScope.launch { workouts.addExercises(sessionId, ids) }
    fun reorder(sessionId: Long, orderedIds: List<Long>) = viewModelScope.launch { workouts.reorder(sessionId, orderedIds) }
    fun skipRest(sessionId: Long) = viewModelScope.launch { workouts.skipRest(sessionId) }
    fun extendRest(sessionId: Long) = viewModelScope.launch { workouts.extendRest(sessionId, 30) }

    fun finish(sessionId: Long, onDone: (Long) -> Unit) = viewModelScope.launch {
        val hits = withContext(NonCancellable) { workouts.finish(sessionId) }
        c.celebrate(hits)
        onDone(sessionId)
    }

    fun delete(sessionId: Long, onDone: () -> Unit) = viewModelScope.launch {
        withContext(NonCancellable) { workouts.delete(sessionId) }
        onDone()
    }
}
