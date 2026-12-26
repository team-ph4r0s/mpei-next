package kekmech.ru.feature_bars_shared

import kekmech.ru.lib_bars_parser.BarsActivity
import kekmech.ru.lib_bars_parser.BarsActivityType
import kekmech.ru.lib_bars_parser.BarsDiscipline
import kekmech.ru.lib_bars_parser.BarsMark
import kotlin.math.abs
import kotlin.math.roundToInt

/** Semantic severity level for a mark or score. */
enum class ScoreLevel { GOOD, WARN, DANGER, NEUTRAL }

private const val SCORE_SCALE = 100f
private const val SCORE_DIVISOR = 100L
private const val SCORE_FRAC_DIGITS = 2
private const val SCORE_GOOD_THRESHOLD = 4.0f
private const val SCORE_WARN_THRESHOLD = 3.0f

/** 5.0 -> "5", 2.66 -> "2,66": how BARS writes a mark, rounded to at most 2 decimals. */
fun formatScore(value: Float): String {
    if (!value.isFinite()) return "—"
    val scaled = (value * SCORE_SCALE).roundToInt()
    if (scaled == 0) return "0"
    val sign = if (scaled < 0) "-" else ""
    val absScaled = abs(scaled.toLong())
    val whole = absScaled / SCORE_DIVISOR
    val frac = absScaled % SCORE_DIVISOR
    if (frac == 0L) return "$sign$whole"
    val fracText = frac.toString().padStart(SCORE_FRAC_DIGITS, '0').trimEnd('0')
    return "$sign$whole,$fracText"
}

/**
 * Classifies [mark] into a semantic [ScoreLevel].
 * Failing verdicts ("не зач" / "неуд") and the "НД" tag take priority over numeric value.
 */
fun classifyMark(mark: BarsMark?): ScoreLevel {
    if (mark == null) return ScoreLevel.NEUTRAL
    val verdict = mark.verdict
    if (verdict != null && (verdict.contains("не зач", ignoreCase = true) || verdict.contains("неуд", ignoreCase = true))) {
        return ScoreLevel.DANGER
    }
    if (mark.tag?.trim()?.equals("НД", ignoreCase = true) == true) {
        return ScoreLevel.DANGER
    }
    val value = mark.value ?: return ScoreLevel.NEUTRAL
    return when {
        value >= SCORE_GOOD_THRESHOLD -> ScoreLevel.GOOD
        value >= SCORE_WARN_THRESHOLD -> ScoreLevel.WARN
        else -> ScoreLevel.DANGER
    }
}

/**
 * A mark cell for a line of a screen: "4", "2,66", "5 · зачтено", "3 (НД)", "—" for a cell without a mark.
 * What cannot be told as a number is shown as BARS wrote it.
 */
fun formatMark(mark: BarsMark?): String {
    if (mark == null) return "—"
    val value = mark.value ?: return mark.raw.ifBlank { "—" }
    return buildString {
        append(formatScore(value))
        mark.verdict?.let { append(" · ").append(it) }
        mark.tag?.let { append(" (").append(it).append(')') }
    }
}

/** The activities of a discipline that carry a mark of the semester as a whole: the score, the attestation, the final mark. */
val BarsDiscipline.summaryActivities: List<BarsActivity>
    get() = activities.filter { it.type != BarsActivityType.CONTROL_ACTIVITY && it.mark != null }

/** The final mark of a discipline, null while there is none. */
val BarsDiscipline.finalMark: BarsMark?
    get() = activities.firstOrNull { it.type == BarsActivityType.FINAL_MARK }?.mark

/** The current score of a discipline ("Балл текущего контроля"), null while there is none. */
val BarsDiscipline.currentScore: BarsMark?
    get() = activities.firstOrNull { it.type == BarsActivityType.CURRENT_SCORE }?.mark

/** The control events of a discipline: what the student gets the marks for. */
val BarsDiscipline.controlActivities: List<BarsActivity>
    get() = activities.filter { it.type == BarsActivityType.CONTROL_ACTIVITY }
