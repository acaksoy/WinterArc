package io.github.acaksoy.winterarc.ui.plans

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import io.github.acaksoy.winterarc.AppContainer
import io.github.acaksoy.winterarc.data.db.ExerciseEntity
import io.github.acaksoy.winterarc.data.db.PlanFull
import io.github.acaksoy.winterarc.data.db.SessionEntity
import io.github.acaksoy.winterarc.data.repo.PlanCard
import io.github.acaksoy.winterarc.data.repo.toDraft
import io.github.acaksoy.winterarc.domain.SetShape
import io.github.acaksoy.winterarc.ui.PlanDetailRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlansViewModel(c: AppContainer) : ViewModel() {
    val plans: StateFlow<List<PlanCard>?> = c.plans.planCards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val active: StateFlow<SessionEntity?> = c.workouts.active
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}

/** Shared bits of creating and editing a plan. */
abstract class PlanEditingViewModel(protected val c: AppContainer) : ViewModel() {
    val muscles: StateFlow<MuscleMap> = c.plans.muscles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val notes: StateFlow<Map<Long, String>> = c.plans.library()
        .map { list -> list.associate { it.id to it.note } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    abstract val draft: PlanDraft

    /** New exercises start as 3 sets at the last weight × reps you did, or 0 kg × 10. */
    fun addExercises(picked: List<ExerciseEntity>) = viewModelScope.launch {
        picked.forEach { ex ->
            val last = c.db.lastSetDao().lastDoneSet(ex.id)
            draft.add(ex, if (last != null) SetShape(last.weightG, last.reps) else SetShape(0, 10))
        }
    }

    fun setNote(exerciseId: Long, note: String) = viewModelScope.launch { c.plans.setNote(exerciseId, note) }
}

class NewPlanViewModel(c: AppContainer) : PlanEditingViewModel(c) {
    override val draft = PlanDraft()

    fun save(onSaved: (Long) -> Unit) = viewModelScope.launch {
        if (!draft.canSave) return@launch
        onSaved(c.plans.save(null, draft.name, draft.items.toList()))
    }
}

class PlanDetailViewModel(c: AppContainer, handle: SavedStateHandle) : PlanEditingViewModel(c) {
    val planId = handle.toRoute<PlanDetailRoute>().planId

    val plan: StateFlow<PlanFull?> = c.plans.plan(planId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val active: StateFlow<SessionEntity?> = c.workouts.active
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    var editing by mutableStateOf(false)
        private set
    override var draft = PlanDraft()
        private set

    fun startEditing() {
        val p = plan.value ?: return
        draft = PlanDraft(p.plan.name, p.toDraft())
        editing = true
    }

    fun cancelEditing() {
        editing = false
    }

    fun saveEdits() = viewModelScope.launch {
        if (!draft.canSave) return@launch
        c.plans.save(planId, draft.name, draft.items.toList())
        editing = false
    }

    fun delete(onDeleted: () -> Unit) = viewModelScope.launch {
        c.plans.delete(planId)
        onDeleted()
    }

    fun startWorkout(onStarted: () -> Unit) = viewModelScope.launch {
        c.workouts.start(planId)
        onStarted()
    }
}
