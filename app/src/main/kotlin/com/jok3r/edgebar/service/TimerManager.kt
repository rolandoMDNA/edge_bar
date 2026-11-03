package com.jok3r.edgebar.service

import kotlinx.coroutines.*

class TimerManager {
    private var job: Job? = null
    var remainingSeconds = 0
        private set
    var isPaused = false
        private set

    var onTimerUpdate: ((remainingSeconds: Int, isPaused: Boolean, isFinished: Boolean) -> Unit)? = null

    fun startTimer(seconds: Int, scope: CoroutineScope) {
        remainingSeconds = seconds
        isPaused = false
        job?.cancel()
        job = scope.launch(Dispatchers.Main) {
            while (remainingSeconds > 0) {
                onTimerUpdate?.invoke(remainingSeconds, false, false)
                delay(1000L)
                if (!isPaused) {
                    remainingSeconds--
                }
            }
            onTimerUpdate?.invoke(0, false, true)
        }
    }

    fun pauseResumeTimer() {
        isPaused = !isPaused
        onTimerUpdate?.invoke(remainingSeconds, isPaused, false)
    }

    fun stopTimer() {
        job?.cancel()
        remainingSeconds = 0
        isPaused = false
        onTimerUpdate?.invoke(0, false, true)
    }
}
