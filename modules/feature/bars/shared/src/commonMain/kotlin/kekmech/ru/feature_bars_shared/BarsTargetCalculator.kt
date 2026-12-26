package kekmech.ru.feature_bars_shared

import kekmech.ru.lib_bars_parser.BarsDiscipline
import kotlin.math.roundToInt

private const val MIN_SCORE = 0f
private const val MAX_SCORE = 5f
private const val PERCENT_SCALE = 100f
private const val MAX_PERCENT = 100
private const val MIN_REMAINING_WEIGHT = 0.001f
private const val FLOAT_EPSILON = 1e-4f

private const val TARGET_THREE = 3.0f
private const val TARGET_FOUR = 4.0f
private const val TARGET_FIVE = 4.5f

private val TARGET_GRADES = listOf(
    TARGET_THREE to "3",
    TARGET_FOUR to "4",
    TARGET_FIVE to "5",
)

private val UNITS_PATTERN = Regex("""^(\d+(?:[.,]\d+)?)\s*(?:[Зз][Ее]\.?)?$""")

sealed interface TargetGradeOutcome {
    data object Achieved : TargetGradeOutcome
    data class Reachable(val requiredAverage: Float) : TargetGradeOutcome
    data class Unreachable(val maxPossible: Float) : TargetGradeOutcome
}

data class TargetGradeEstimate(
    val targetScore: Float,
    val label: String,
    val outcome: TargetGradeOutcome,
)

data class DisciplineTargetForecast(
    val weightedCurrentScore: Float,
    val gradedWeightPercent: Int,
    val remainingWeightPercent: Int,
    val estimates: List<TargetGradeEstimate>,
)

private data class WeightedActivity(
    val weight: Float,
    val score: Float?,
)

private fun String.trimAllSpaces(): String =
    replace('\u00A0', ' ').trim()

/**
 * Parses a BARS control activity weight into a fraction in `(0f..1f]`.
 * Accepts `"25%"`, `"25,5%"`, `"0.25"`, `"25"`.
 * Rejects null, blank, non-finite, `<= 0`, or `> 100`.
 */
fun parseActivityWeightFraction(raw: String?): Float? {
    val trimmed = raw?.trimAllSpaces()?.takeIf { it.isNotEmpty() } ?: return null
    val hasPercentSign = trimmed.endsWith('%')
    val numberPart = if (hasPercentSign) trimmed.dropLast(1).trimAllSpaces() else trimmed
    val normalized = numberPart.replace(',', '.')
    val parsed = normalized.toFloatOrNull() ?: return null
    if (!parsed.isFinite() || parsed <= 0f || parsed > PERCENT_SCALE) return null
    val fraction = if (hasPercentSign || parsed > 1f) parsed / PERCENT_SCALE else parsed
    return if (fraction.isFinite() && fraction > 0f && fraction <= 1f) fraction else null
}

/**
 * Parses discipline credit units (ЗЕ), e.g. `"4ЗЕ"`, `"2,5 ЗЕ"`, `"3.5зе"`.
 * Returns a positive [Float], or `null` if missing or invalid.
 */
fun parseDisciplineUnits(raw: String?): Float? {
    val trimmed = raw?.trimAllSpaces()?.takeIf { it.isNotEmpty() } ?: return null
    val match = UNITS_PATTERN.matchEntire(trimmed) ?: return null
    val parsed = match.groupValues[1].replace(',', '.').toFloatOrNull() ?: return null
    return if (parsed.isFinite() && parsed > 0f) parsed else null
}

/**
 * Forecasts what average score is required on remaining ungraded control activities
 * to reach target final scores (3, 4, 5). Returns `null` when there are no valid weights,
 * nothing graded yet, or practically no remaining weight.
 */
fun calculateTargetForecast(discipline: BarsDiscipline): DisciplineTargetForecast? {
    val weighted = discipline.controlActivities.mapNotNull { activity ->
        val weight = parseActivityWeightFraction(activity.weight) ?: return@mapNotNull null
        val score = activity.mark?.value?.takeIf { it.isFinite() && it in MIN_SCORE..MAX_SCORE }
        WeightedActivity(weight = weight, score = score)
    }
    if (weighted.isEmpty()) return null

    val totalWeight = weighted.sumOf { it.weight.toDouble() }.toFloat()
    if (!totalWeight.isFinite() || totalWeight <= 0f) return null

    var gradedWeightSum = 0.0
    var weightedScoreSum = 0.0
    for (entry in weighted) {
        val score = entry.score ?: continue
        gradedWeightSum += entry.weight.toDouble()
        weightedScoreSum += score.toDouble() * entry.weight.toDouble()
    }

    val gradedWeight = gradedWeightSum.toFloat()
    val remainingWeight = totalWeight - gradedWeight
    if (gradedWeight <= 0f || remainingWeight <= MIN_REMAINING_WEIGHT) return null

    val remainingRatio = remainingWeight / totalWeight
    val currentContribution = (weightedScoreSum / totalWeight.toDouble()).toFloat()
    val weightedCurrentScore = (weightedScoreSum / gradedWeightSum).toFloat().coerceIn(MIN_SCORE, MAX_SCORE)
    val maxPossible = (currentContribution + MAX_SCORE * remainingRatio).coerceIn(MIN_SCORE, MAX_SCORE)
    val gradedWeightPercent = ((gradedWeight / totalWeight) * PERCENT_SCALE).roundToInt().coerceIn(0, MAX_PERCENT)
    val remainingWeightPercent = (MAX_PERCENT - gradedWeightPercent).coerceAtLeast(0)

    val estimates = TARGET_GRADES.map { (target, label) ->
        TargetGradeEstimate(
            targetScore = target,
            label = label,
            outcome = estimateOutcome(target, currentContribution, remainingRatio, maxPossible),
        )
    }

    return DisciplineTargetForecast(
        weightedCurrentScore = weightedCurrentScore,
        gradedWeightPercent = gradedWeightPercent,
        remainingWeightPercent = remainingWeightPercent,
        estimates = estimates,
    )
}

private fun estimateOutcome(
    target: Float,
    currentContribution: Float,
    remainingRatio: Float,
    maxPossible: Float,
): TargetGradeOutcome {
    if (currentContribution >= target - FLOAT_EPSILON) {
        return TargetGradeOutcome.Achieved
    }
    val required = (target - currentContribution) / remainingRatio
    return if (required <= MAX_SCORE + FLOAT_EPSILON) {
        TargetGradeOutcome.Reachable(required.coerceIn(MIN_SCORE, MAX_SCORE))
    } else {
        TargetGradeOutcome.Unreachable(maxPossible)
    }
}

/**
 * Calculates the credit-unit (ЗЕ) weighted GPA across disciplines that have
 * both a numeric score (`finalMark?.value ?: currentScore?.value`) in `0f..5f`
 * and positive parsed credit units.
 */
fun calculateWeightedGpa(disciplines: List<BarsDiscipline>): Float? {
    var weightedSum = 0.0
    var totalUnits = 0.0
    for (discipline in disciplines) {
        val units = parseDisciplineUnits(discipline.units) ?: continue
        val score = (discipline.finalMark?.value ?: discipline.currentScore?.value)
            ?.takeIf { it.isFinite() && it in MIN_SCORE..MAX_SCORE }
            ?: continue
        weightedSum += score.toDouble() * units.toDouble()
        totalUnits += units.toDouble()
    }
    if (totalUnits <= 0.0) return null
    return (weightedSum / totalUnits).toFloat()
}
