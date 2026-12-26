package kekmech.ru.feature_bars_shared

import kekmech.ru.lib_bars_parser.BarsActivity
import kekmech.ru.lib_bars_parser.BarsActivityType
import kekmech.ru.lib_bars_parser.BarsDiscipline
import kekmech.ru.lib_bars_parser.BarsMark
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class BarsTargetCalculatorTest {

    // region: parseActivityWeightFraction

    @Test
    fun `parseActivityWeightFraction parses percentages decimals and bare integers`() {
        assertFloatEquals(0.25f, parseActivityWeightFraction("25%"))
        assertFloatEquals(0.255f, parseActivityWeightFraction(" 25,5% "))
        assertFloatEquals(0.255f, parseActivityWeightFraction("25.5 %"))
        assertFloatEquals(0.25f, parseActivityWeightFraction("0.25"))
        assertFloatEquals(0.25f, parseActivityWeightFraction("0,25"))
        assertFloatEquals(0.25f, parseActivityWeightFraction("25"))
        assertFloatEquals(0.01f, parseActivityWeightFraction("1%"))
        assertFloatEquals(0.005f, parseActivityWeightFraction("0.5%"))
        assertFloatEquals(1.0f, parseActivityWeightFraction("1"))
        assertFloatEquals(1.0f, parseActivityWeightFraction("100%"))
        assertFloatEquals(1.0f, parseActivityWeightFraction("100"))
        assertFloatEquals(0.3f, parseActivityWeightFraction("\u00A030%\u00A0"))
    }

    @Test
    fun `parseActivityWeightFraction rejects null blank non-finite and out of range values`() {
        assertNull(parseActivityWeightFraction(null))
        assertNull(parseActivityWeightFraction(""))
        assertNull(parseActivityWeightFraction("   "))
        assertNull(parseActivityWeightFraction("0"))
        assertNull(parseActivityWeightFraction("0%"))
        assertNull(parseActivityWeightFraction("-5%"))
        assertNull(parseActivityWeightFraction("-0.25"))
        assertNull(parseActivityWeightFraction("100.1%"))
        assertNull(parseActivityWeightFraction("101"))
        assertNull(parseActivityWeightFraction("NaN"))
        assertNull(parseActivityWeightFraction("Infinity"))
        assertNull(parseActivityWeightFraction("-Infinity"))
        assertNull(parseActivityWeightFraction("%"))
        assertNull(parseActivityWeightFraction("abc"))
        assertNull(parseActivityWeightFraction("25%%"))
    }

    // endregion

    // region: parseDisciplineUnits

    @Test
    fun `parseDisciplineUnits parses valid credit units ignoring case and spaces`() {
        assertFloatEquals(4.0f, parseDisciplineUnits("4ЗЕ"))
        assertFloatEquals(2.5f, parseDisciplineUnits("2,5 ЗЕ"))
        assertFloatEquals(3.5f, parseDisciplineUnits("3.5зе"))
        assertFloatEquals(3.0f, parseDisciplineUnits(" 3 Зе. "))
        assertFloatEquals(4.0f, parseDisciplineUnits("4"))
        assertFloatEquals(1.5f, parseDisciplineUnits("\u00A01,5\u00A0ЗЕ\u00A0"))
    }

    @Test
    fun `parseDisciplineUnits rejects null blank non-positive and malformed values`() {
        assertNull(parseDisciplineUnits(null))
        assertNull(parseDisciplineUnits(""))
        assertNull(parseDisciplineUnits("   "))
        assertNull(parseDisciplineUnits("0ЗЕ"))
        assertNull(parseDisciplineUnits("0"))
        assertNull(parseDisciplineUnits("-2ЗЕ"))
        assertNull(parseDisciplineUnits("ЗЕ"))
        assertNull(parseDisciplineUnits("4 ч"))
        assertNull(parseDisciplineUnits("abc"))
        assertNull(parseDisciplineUnits("NaN"))
    }

    // endregion

    // region: calculateTargetForecast

    @Test
    fun `calculateTargetForecast returns null when no valid weights or nothing graded or all graded`() {
        assertNull(calculateTargetForecast(disciplineOf(emptyList())))

        val noWeights = disciplineOf(
            listOf(
                control("КМ 1", weight = null, score = 4.0f),
                control("КМ 2", weight = "", score = null),
            ),
        )
        assertNull(calculateTargetForecast(noWeights))

        val nothingGraded = disciplineOf(
            listOf(
                control("КМ 1", weight = "50%", score = null),
                control("КМ 2", weight = "50%", raw = "н/я", score = null),
            ),
        )
        assertNull(calculateTargetForecast(nothingGraded))

        val allGraded = disciplineOf(
            listOf(
                control("КМ 1", weight = "50%", score = 4.0f),
                control("КМ 2", weight = "50%", score = 5.0f),
            ),
        )
        assertNull(calculateTargetForecast(allGraded))

        val tinyRemaining = disciplineOf(
            listOf(
                control("КМ 1", weight = "99.9%", score = 4.0f),
                control("КМ 2", weight = "0.1%", score = null),
            ),
        )
        assertNull(calculateTargetForecast(tinyRemaining))
    }

    @Test
    fun `calculateTargetForecast computes reachable targets and weighted average`() {
        val discipline = disciplineOf(
            listOf(
                control("КМ 1", weight = "20%", score = 2.0f),
                control("КМ 2", weight = "30%", score = 4.0f),
                control("КМ 3", weight = "50%", score = null),
            ),
        )

        val forecast = assertNotNull(calculateTargetForecast(discipline))
        // Weighted average of graded KMs: (2*0.2 + 4*0.3) / 0.5 = 3.2
        assertFloatEquals(3.2f, forecast.weightedCurrentScore)
        assertEquals(50, forecast.gradedWeightPercent)
        assertEquals(50, forecast.remainingWeightPercent)
        assertEquals(listOf("3", "4", "5"), forecast.estimates.map { it.label })
        assertEquals(listOf(3.0f, 4.0f, 4.5f), forecast.estimates.map { it.targetScore })

        // currentContribution = 1.6, remainingRatio = 0.5
        val target3 = assertIs<TargetGradeOutcome.Reachable>(forecast.estimates[0].outcome)
        assertFloatEquals(2.8f, target3.requiredAverage)

        val target4 = assertIs<TargetGradeOutcome.Reachable>(forecast.estimates[1].outcome)
        assertFloatEquals(4.8f, target4.requiredAverage)

        val target5 = assertIs<TargetGradeOutcome.Unreachable>(forecast.estimates[2].outcome)
        assertFloatEquals(4.1f, target5.maxPossible)
    }

    @Test
    fun `calculateTargetForecast marks achieved when current contribution meets target`() {
        val discipline = disciplineOf(
            listOf(
                control("КМ 1", weight = "30%", score = 5.0f),
                control("КМ 2", weight = "30%", score = 5.0f),
                control("КМ 3", weight = "40%", score = null),
            ),
        )

        val forecast = assertNotNull(calculateTargetForecast(discipline))
        assertFloatEquals(5.0f, forecast.weightedCurrentScore)
        assertEquals(60, forecast.gradedWeightPercent)
        assertEquals(40, forecast.remainingWeightPercent)

        assertIs<TargetGradeOutcome.Achieved>(forecast.estimates[0].outcome)
        val target4 = assertIs<TargetGradeOutcome.Reachable>(forecast.estimates[1].outcome)
        assertFloatEquals(2.5f, target4.requiredAverage)
        val target5 = assertIs<TargetGradeOutcome.Reachable>(forecast.estimates[2].outcome)
        assertFloatEquals(3.75f, target5.requiredAverage)
    }

    @Test
    fun `calculateTargetForecast handles zero score as graded and returns unreachable`() {
        val discipline = disciplineOf(
            listOf(
                control("КМ 1", weight = "50%", score = 0.0f),
                control("КМ 2", weight = "50%", score = null),
            ),
        )

        val forecast = assertNotNull(calculateTargetForecast(discipline))
        assertFloatEquals(0.0f, forecast.weightedCurrentScore)
        assertEquals(50, forecast.gradedWeightPercent)
        assertEquals(50, forecast.remainingWeightPercent)

        forecast.estimates.forEach { estimate ->
            val outcome = assertIs<TargetGradeOutcome.Unreachable>(estimate.outcome)
            assertFloatEquals(2.5f, outcome.maxPossible)
        }
    }

    @Test
    fun `calculateTargetForecast normalizes weights not summing to 100 and ignores invalid marks`() {
        val discipline = disciplineOf(
            listOf(
                control("КМ 1", weight = "20%", score = 4.0f),
                control("КМ 2", weight = "20%", score = 6.0f),
                control("КМ 3", weight = null, score = 5.0f),
                summaryActivity(BarsActivityType.CURRENT_SCORE, 4.0f),
            ),
        )

        val forecast = assertNotNull(calculateTargetForecast(discipline))
        assertFloatEquals(4.0f, forecast.weightedCurrentScore)
        assertEquals(50, forecast.gradedWeightPercent)
        assertEquals(50, forecast.remainingWeightPercent)

        val target3 = assertIs<TargetGradeOutcome.Reachable>(forecast.estimates[0].outcome)
        assertFloatEquals(2.0f, target3.requiredAverage)
        val target4 = assertIs<TargetGradeOutcome.Reachable>(forecast.estimates[1].outcome)
        assertFloatEquals(4.0f, target4.requiredAverage)
        val target5 = assertIs<TargetGradeOutcome.Reachable>(forecast.estimates[2].outcome)
        assertFloatEquals(5.0f, target5.requiredAverage)
    }

    // endregion

    // region: calculateWeightedGpa

    @Test
    fun `calculateWeightedGpa returns null when no valid weighted entries exist`() {
        assertNull(calculateWeightedGpa(emptyList()))

        val invalid = listOf(
            disciplineOf(listOf(summaryActivity(BarsActivityType.FINAL_MARK, 5.0f)), units = ""),
            disciplineOf(listOf(summaryActivity(BarsActivityType.FINAL_MARK, 4.0f)), units = "0ЗЕ"),
            disciplineOf(listOf(summaryActivity(BarsActivityType.FINAL_MARK, null, raw = "зачтено")), units = "3ЗЕ"),
            disciplineOf(listOf(summaryActivity(BarsActivityType.CURRENT_SCORE, 6.0f)), units = "2ЗЕ"),
            disciplineOf(listOf(summaryActivity(BarsActivityType.CURRENT_SCORE, -1.0f)), units = "2ЗЕ"),
        )
        assertNull(calculateWeightedGpa(invalid))
    }

    @Test
    fun `calculateWeightedGpa prefers finalMark falls back to currentScore and weights by units`() {
        val disciplines = listOf(
            disciplineOf(
                activities = listOf(
                    summaryActivity(BarsActivityType.CURRENT_SCORE, 3.0f),
                    summaryActivity(BarsActivityType.FINAL_MARK, 5.0f),
                ),
                units = "4ЗЕ",
            ),
            disciplineOf(
                activities = listOf(
                    summaryActivity(BarsActivityType.FINAL_MARK, null, raw = "зачтено"),
                    summaryActivity(BarsActivityType.CURRENT_SCORE, 3.5f),
                ),
                units = "2,5 ЗЕ",
            ),
            disciplineOf(
                activities = listOf(
                    summaryActivity(BarsActivityType.CURRENT_SCORE, 0.0f),
                ),
                units = "1.5зе",
            ),
            disciplineOf(
                activities = listOf(
                    summaryActivity(BarsActivityType.FINAL_MARK, 5.0f),
                ),
                units = "invalid",
            ),
        )

        // (5.0*4 + 3.5*2.5 + 0.0*1.5) / (4 + 2.5 + 1.5) = 28.75 / 8.0 = 3.59375
        assertFloatEquals(3.59375f, calculateWeightedGpa(disciplines))
    }

    // endregion

    private fun assertFloatEquals(expected: Float, actual: Float?, tolerance: Float = 1e-4f) {
        val nonNullActual = assertNotNull(actual)
        assertEquals(expected, nonNullActual, tolerance)
    }

    private fun control(
        name: String,
        weight: String?,
        score: Float?,
        raw: String = score?.toString().orEmpty(),
    ) = BarsActivity(
        type = BarsActivityType.CONTROL_ACTIVITY,
        name = name,
        weight = weight,
        weekNum = null,
        mark = if (score != null || raw.isNotEmpty()) markOf(score, raw) else null,
        criteria = null,
    )

    private fun summaryActivity(
        type: BarsActivityType,
        score: Float?,
        raw: String = score?.toString().orEmpty(),
    ) = BarsActivity(
        type = type,
        name = type.name,
        weight = null,
        weekNum = null,
        mark = markOf(score, raw),
        criteria = null,
    )

    private fun markOf(value: Float?, raw: String) = BarsMark(
        raw = raw,
        value = value,
        date = null,
        retakenFrom = null,
        retakenDate = null,
        note = null,
    )

    private fun disciplineOf(
        activities: List<BarsActivity>,
        units: String = "3ЗЕ",
    ) = BarsDiscipline(
        name = "Физика",
        person = "Иванов И.И.",
        assessmentType = "экзамен",
        units = units,
        deadline = null,
        notes = emptyList(),
        activities = activities,
    )
}
