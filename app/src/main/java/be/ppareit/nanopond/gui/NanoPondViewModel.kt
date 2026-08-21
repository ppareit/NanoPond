package be.ppareit.nanopond.gui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import be.ppareit.nanopond.core.NanoPond

class NanoPondViewModel : ViewModel() {

    val nanoPond = NanoPond()

    var isRunning by mutableStateOf(true)
        private set

    init {
        nanoPond.run()
    }

    fun toggleRunning() {
        val running = !isRunning
        if (running) nanoPond.run() else nanoPond.pauze()
        isRunning = running
    }

    override fun onCleared() {
        nanoPond.pauze()
    }
}
