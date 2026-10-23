package com.kana.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class OutputStateHolder {
    private val _outputState = MutableStateFlow<OutputState>(OutputState.NoDac)
    val outputState: StateFlow<OutputState> = _outputState.asStateFlow()

    fun update(newState: OutputState) {
        _outputState.value = newState
    }
}
