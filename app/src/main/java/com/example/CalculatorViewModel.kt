package com.example

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.max

class CalculatorViewModel : ViewModel() {
    private val _state = MutableStateFlow(CalculatorState())
    val state: StateFlow<CalculatorState> = _state.asStateFlow()

    fun updateCarbSource(source: CarbSource) {
        _state.update { it.copy(carbSource = source) }
    }

    fun updateRatioChoice(choice: String) {
        _state.update { it.copy(ratioChoice = choice) }
    }

    fun updateCustomRatio(ratio: Double) {
        val validated = if (ratio <= 0.0) 0.8 else ratio
        _state.update { it.copy(customRatio = validated) }
    }

    fun updateDoseMode(mode: DoseMode) {
        _state.update { it.copy(doseMode = mode) }
    }

    fun updateCarbRateChoice(choice: String) {
        _state.update { it.copy(carbRateChoice = choice) }
    }

    fun updateCustomCarbsPerHour(carbs: Double) {
        val validated = if (carbs <= 0.0) 80.0 else carbs
        _state.update { it.copy(customCarbsPerHour = validated) }
    }

    fun incrementCustomCarbs() {
        _state.update {
            val current = if (it.carbRateChoice == "custom") it.customCarbsPerHour else 80.0
            it.copy(customCarbsPerHour = current + 1.0, carbRateChoice = "custom")
        }
    }

    fun decrementCustomCarbs() {
        _state.update {
            val current = if (it.carbRateChoice == "custom") it.customCarbsPerHour else 80.0
            val next = max(1.0, current - 1.0)
            it.copy(customCarbsPerHour = next, carbRateChoice = "custom")
        }
    }

    fun updateServings(servings: Double) {
        val validated = if (servings < 1.0) 1.0 else servings
        _state.update { it.copy(servings = validated) }
    }

    fun incrementServings() {
        _state.update { it.copy(servings = it.servings + 1.0) }
    }

    fun decrementServings() {
        _state.update { it.copy(servings = max(1.0, it.servings - 1.0)) }
    }

    fun updateRuntime(hours: Int, minutes: Int) {
        val totalMinutes = max(15, hours * 60 + minutes)
        val finalHours = totalMinutes / 60
        val finalMinutes = totalMinutes % 60
        _state.update { it.copy(runHours = finalHours, runMinutes = finalMinutes) }
    }

    fun adjustRuntimeHours(deltaHours: Int) {
        _state.update {
            val totalMinutes = max(15, (it.runHours + deltaHours) * 60 + it.runMinutes)
            it.copy(runHours = totalMinutes / 60, runMinutes = totalMinutes % 60)
        }
    }

    fun adjustRuntimeMinutes(deltaMinutes: Int) {
        _state.update {
            val totalMinutes = max(15, it.runHours * 1)
            val currentTotal = it.runHours * 60 + it.runMinutes + deltaMinutes
            val totalClamped = max(15, currentTotal)
            it.copy(runHours = totalClamped / 60, runMinutes = totalClamped % 60)
        }
    }

    fun updateHydrogelMode(enabled: Boolean) {
        _state.update { it.copy(hydrogelMode = enabled) }
    }
}
