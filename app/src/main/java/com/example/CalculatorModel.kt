package com.example

import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.floor

// Target Constants
const val BASELINE_CARBS = 80.0
const val BASELINE_VOLUME_ML = 500.0
const val CALORIES_PER_CARB_GRAM = 4.0
const val HYDROCOLLOID_GRAMS_PER_80G_CARBS = 2.25
const val STARTER_CARB_SHARE = 25.0 / 80.0

val HYDROCOLLOIDS = listOf(
    Hydrocolloid(name = "Pectin", gramsPer80gCarbs = 1.25),
    Hydrocolloid(name = "Sodium alginate", gramsPer80gCarbs = 1.0)
)

data class Ingredient(
    val name: String,
    val grams: Double
)

data class Hydrocolloid(
    val name: String,
    val gramsPer80gCarbs: Double
)

enum class CarbSource {
    Sucrose,
    Fructose
}

enum class DoseMode {
    Servings,
    RunTime
}

data class CalculatorState(
    val servings: Double = 1.0,
    val runHours: Int = 1,
    val runMinutes: Int = 0,
    val carbSource: CarbSource = CarbSource.Sucrose,
    val doseMode: DoseMode = DoseMode.Servings,
    val carbRateChoice: String = "80",
    val customCarbsPerHour: Double = 80.0,
    val ratioChoice: String = "0.8",
    val customRatio: Double = 0.8,
    val hydrogelMode: Boolean = true
)

data class CalculatorResults(
    val carbsPerHour: Double,
    val ratio: Double,
    val ratioLabel: String,
    val subtitle: String,
    val totalCarbs: Double,
    val calories: Int,
    val finalVolumeMl: Double,
    val totalDryMix: Double,
    val starterCarbs: Double,
    val dryIngredients: List<Ingredient>,
    val flaskNoteTitle: String?,
    val flaskNoteBody: String?
)

// Helper Functions
fun roundToStep(value: Double, step: Double): Double {
    return round(value / step) * step
}

fun roundCarbIngredient(value: Double): Double {
    return roundToStep(value, 1.0)
}

fun formatNumber(value: Double): String {
    val rounded = round(value * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        rounded.toString().trimEnd('0').trimEnd('.')
    }
}

fun formatGrams(value: Double): String {
    return "${formatNumber(value)} g"
}

fun formatMl(value: Double): String {
    return "${round(value).toInt()} ml"
}

fun getRatioLabel(ratio: Double): String {
    return "${formatNumber(ratio)} : 1"
}

// Nutrition Carb Ingredient Logic
fun buildCarbIngredients(
    carbSource: CarbSource,
    totalCarbs: Double,
    ratio: Double
): List<Ingredient> {
    val roundedTotalCarbs = roundToStep(totalCarbs, 1.0)
    val fructoseGrams = (totalCarbs * ratio) / (1.0 + ratio)
    val glucoseGrams = totalCarbs / (1.0 + ratio)

    if (carbSource == CarbSource.Fructose) {
        val fructose = roundCarbIngredient(fructoseGrams)
        return listOf(
            Ingredient("Fructose", fructose),
            Ingredient("Maltodextrin", max(0.0, roundedTotalCarbs - fructose))
        )
    }

    if (ratio <= 1.0) {
        val sucrose = roundCarbIngredient(fructoseGrams * 2.0)
        return listOf(
            Ingredient("Sucrose", sucrose),
            Ingredient("Maltodextrin", max(0.0, roundedTotalCarbs - sucrose))
        ).filter { it.grams > 0.005 }
    }

    val sucrose = roundCarbIngredient(glucoseGrams * 2.0)
    return listOf(
        Ingredient("Sucrose", sucrose),
        Ingredient("Fructose", max(0.0, roundedTotalCarbs - sucrose))
    ).filter { it.grams > 0.005 }
}

// Master Calculator Implementation
fun calculateResults(state: CalculatorState): CalculatorResults {
    val totalRunMinutes = state.runHours * 60 + state.runMinutes
    val runTimeHours = totalRunMinutes / 60.0

    val carbsPerHour = if (state.carbRateChoice == "custom") {
        state.customCarbsPerHour
    } else {
        state.carbRateChoice.toDoubleOrNull() ?: 80.0
    }

    val ratio = if (state.ratioChoice == "custom") {
        state.customRatio
    } else {
        state.ratioChoice.toDoubleOrNull() ?: 0.8
    }

    val totalCarbs = if (state.doseMode == DoseMode.RunTime) {
        runTimeHours * carbsPerHour
    } else {
        state.servings * carbsPerHour
    }

    val doseUnits = if (state.doseMode == DoseMode.RunTime) {
        runTimeHours
    } else {
        state.servings
    }

    val carbScale = totalCarbs / BASELINE_CARBS

    val hydrogelWeight = if (state.hydrogelMode) {
        HYDROCOLLOID_GRAMS_PER_80G_CARBS * carbScale
    } else {
        0.0
    }

    val totalDryMix = totalCarbs + hydrogelWeight
    val finalVolumeMl = round(doseUnits * BASELINE_VOLUME_ML)
    val calories = round(totalCarbs * CALORIES_PER_CARB_GRAM).toInt()
    val starterCarbs = min(totalCarbs * STARTER_CARB_SHARE, totalCarbs)

    // Build dry ingredients list
    val dryIngredients = buildList {
        addAll(buildCarbIngredients(state.carbSource, totalCarbs, ratio))
        if (state.hydrogelMode) {
            HYDROCOLLOIDS.forEach { hydrocolloid ->
                add(
                    Ingredient(
                        name = hydrocolloid.name,
                        grams = hydrocolloid.gramsPer80gCarbs * carbScale
                    )
                )
            }
        }
    }

    // Subtitle text
    val subtitle = if (state.doseMode == DoseMode.RunTime) {
        "One hour = ${formatGrams(carbsPerHour)} carbs in one 500 ml flask."
    } else {
        "One serving = ${formatGrams(carbsPerHour)} carbs in one 500 ml flask."
    }

    // Flask-split instructions when volume > 500.0 ml
    val flaskNoteTitle: String?
    val flaskNoteBody: String?
    if (finalVolumeMl > 500.0) {
        val fullFlasks = floor(finalVolumeMl / BASELINE_VOLUME_ML).toInt()
        val partialFlaskMl = finalVolumeMl % BASELINE_VOLUME_ML
        val totalFlaskCount = finalVolumeMl / BASELINE_VOLUME_ML
        
        val divisor = if (finalVolumeMl > 0.0) finalVolumeMl else 500.0
        val dryMixPerFullFlask = totalDryMix * (BASELINE_VOLUME_ML / divisor)
        val dryMixForPartialFlask = totalDryMix * (partialFlaskMl / divisor)

        flaskNoteTitle = "${formatMl(finalVolumeMl)} total = ${formatNumber(totalFlaskCount)} x 500 ml flasks."
        flaskNoteBody = if (partialFlaskMl > 0.0) {
            "Fill $fullFlasks full ${if (fullFlasks == 1) "flask" else "flasks"} with about ${formatGrams(dryMixPerFullFlask)} dry mix each, then put the remaining ${formatGrams(dryMixForPartialFlask)} in a partial flask and top it to ${formatMl(partialFlaskMl)}."
        } else {
            "Fill $fullFlasks full ${if (fullFlasks == 1) "flask" else "flasks"} with about ${formatGrams(dryMixPerFullFlask)} dry mix each."
        }
    } else {
        flaskNoteTitle = null
        flaskNoteBody = null
    }

    return CalculatorResults(
        carbsPerHour = carbsPerHour,
        ratio = ratio,
        ratioLabel = getRatioLabel(ratio),
        subtitle = subtitle,
        totalCarbs = totalCarbs,
        calories = calories,
        finalVolumeMl = finalVolumeMl,
        totalDryMix = totalDryMix,
        starterCarbs = starterCarbs,
        dryIngredients = dryIngredients,
        flaskNoteTitle = flaskNoteTitle,
        flaskNoteBody = flaskNoteBody
    )
}
