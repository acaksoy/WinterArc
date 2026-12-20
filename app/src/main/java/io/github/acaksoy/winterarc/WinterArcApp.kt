package io.github.acaksoy.winterarc

import android.app.Application
import android.content.Context
import io.github.acaksoy.winterarc.data.db.WinterArcDatabase
import io.github.acaksoy.winterarc.data.repo.PlanRepository
import io.github.acaksoy.winterarc.data.repo.StatsRepository
import io.github.acaksoy.winterarc.data.repo.WorkoutRepository
import io.github.acaksoy.winterarc.domain.RecordHit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

class WinterArcApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, WinterArcDatabase.create(this))
    }
}

/** Hand-wired dependencies. */
class AppContainer(val context: Context, val db: WinterArcDatabase) {
    val plans = PlanRepository(db)
    val workouts = WorkoutRepository(db, plans)
    val stats = StatsRepository(db)

    /** Work that must finish even if the screen that started it goes away. */
    val appScope = CoroutineScope(SupervisorJob())

    private val _celebrations = MutableSharedFlow<List<RecordHit>>(extraBufferCapacity = 8)
    val celebrations: SharedFlow<List<RecordHit>> = _celebrations
    fun celebrate(hits: List<RecordHit>) {
        if (hits.isNotEmpty()) _celebrations.tryEmit(hits)
    }
}

val Context.container: AppContainer get() = (applicationContext as WinterArcApp).container
