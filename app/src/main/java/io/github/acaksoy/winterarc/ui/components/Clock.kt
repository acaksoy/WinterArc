package io.github.acaksoy.winterarc.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay

/** Wall-clock time that updates every [periodMs] while composed. */
@Composable
fun rememberNow(periodMs: Long = 1000): State<Long> = produceState(System.currentTimeMillis()) {
    while (true) {
        value = System.currentTimeMillis()
        delay(periodMs - value % periodMs)
    }
}
