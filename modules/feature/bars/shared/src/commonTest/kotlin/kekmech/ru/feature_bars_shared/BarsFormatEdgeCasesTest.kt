package kekmech.ru.feature_bars_shared

import kekmech.ru.lib_bars_parser.BarsActivity
import kekmech.ru.lib_bars_parser.BarsActivityType
import kekmech.ru.lib_bars_parser.BarsAttendanceRecord
import kekmech.ru.lib_bars_parser.BarsAttendanceStatus
import kekmech.ru.lib_bars_parser.BarsDiscipline
import kekmech.ru.lib_bars_parser.BarsMark
import kekmech.ru.lib_bars_parser.parseBarsMark
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BarsFormatEdgeCasesTest {

    private var nextId = 0

    // region: formatScore and formatMark

    @Test
    fun `formatScore handles zero integer negative and fractional values`() {
        assertEquals("0", formatScore(0.0f))
        assertEquals("0", formatScore(-0.0f))
        assertEquals("5", formatScore(5.0f))
        assertEquals("4,5", formatScore(4.5f))
        assertEquals("-1", formatScore(-1.0f))
        assertEquals("-1,5", formatScore(-1.5f))
        assertEquals("2,25", formatScore(2.25f))
    }

    @Test
    fun `formatMark handles null empty input and boundary numeric values`() {
        assertEquals("—", formatMark(null))
        assertEquals("—", formatMark(parseBarsMark("")))
        assertEquals("—", formatMark(parseBarsMark("   ")))
        assertEquals("0", formatMark(markOf(raw = "0", value = 0.0f)))
        assertEquals("5", formatMark(markOf(raw = "5", value = 5.0f)))
        assertEquals("4,5", formatMark(markOf(raw = "4,5", value = 4.5f)))
        assertEquals("-1", formatMark(markOf(raw = "-1", value = -1.0f)))
    }

    @Test
    fun `formatScore rounds float drift to at most two decimals`() {
        assertEquals("2,66", formatScore(2.6600001f))
        assertEquals("2,66", formatScore(2.664f))
        assertEquals("2,67", formatScore(2.666f))
        assertEquals("2,05", formatScore(2.05f))
        assertEquals("2,5", formatScore(2.50f))
        assertEquals("4", formatScore(3.999f))
        assertEquals("-0,5", formatScore(-0.5f))
        assertEquals("0", formatScore(-0.001f))
        assertEquals("—", formatScore(Float.NaN))
        assertEquals("—", formatScore(Float.POSITIVE_INFINITY))
    }

    @Test
    fun `classifyMark checks failing verdict and ND tag before numeric value`() {
        assertEquals(ScoreLevel.NEUTRAL, classifyMark(null))
        assertEquals(ScoreLevel.DANGER, classifyMark(markOf("5/не зачтено", 5.0f, verdict = "не зачтено")))
        assertEquals(ScoreLevel.DANGER, classifyMark(markOf("5/НЕ ЗАЧ", 5.0f, verdict = "НЕ ЗАЧ")))
        assertEquals(ScoreLevel.DANGER, classifyMark(markOf("4,5/неуд", 4.5f, verdict = "неуд")))
        assertEquals(ScoreLevel.DANGER, classifyMark(markOf("4/Неуд.", 4.0f, verdict = "Неуд.")))
        assertEquals(ScoreLevel.DANGER, classifyMark(markOf("5/зачтено (НД)", 5.0f, verdict = "зачтено", tag = "НД")))
        assertEquals(ScoreLevel.DANGER, classifyMark(markOf("4 (нд)", 4.0f, tag = "нд")))
        assertEquals(ScoreLevel.DANGER, classifyMark(markOf("3,5 ( НД )", 3.5f, tag = " НД ")))
        assertEquals(ScoreLevel.DANGER, classifyMark(markOf("не зачтено", null, verdict = "не зачтено")))
        assertEquals(ScoreLevel.DANGER, classifyMark(markOf("неуд", null, verdict = "неуд")))
        assertEquals(ScoreLevel.DANGER, classifyMark(markOf("НД", null, tag = "НД")))
        assertEquals(ScoreLevel.NEUTRAL, classifyMark(markOf("зачтено", null, verdict = "зачтено")))
        assertEquals(ScoreLevel.NEUTRAL, classifyMark(markOf("н/я", null)))
        assertEquals(ScoreLevel.GOOD, classifyMark(markOf("5", 5.0f)))
        assertEquals(ScoreLevel.GOOD, classifyMark(markOf("4", 4.0f)))
        assertEquals(ScoreLevel.WARN, classifyMark(markOf("3,99", 3.99f)))
        assertEquals(ScoreLevel.WARN, classifyMark(markOf("3", 3.0f)))
        assertEquals(ScoreLevel.DANGER, classifyMark(markOf("2,99", 2.99f)))
        assertEquals(ScoreLevel.DANGER, classifyMark(markOf("2", 2.0f)))
        assertEquals(ScoreLevel.DANGER, classifyMark(markOf("0", 0.0f)))
    }

    @Test
    fun `formatMark handles raw text without numeric value`() {
        assertEquals("н/я", formatMark(markOf(raw = "н/я", value = null)))
        assertEquals("—", formatMark(markOf(raw = "", value = null)))
        assertEquals("—", formatMark(markOf(raw = "   ", value = null)))
        assertEquals("зачтено (12.05.26)", formatMark(parseBarsMark("зачтено (12.05.26)")))
    }

    @Test
    fun `formatMark combines numeric value verdict and tag`() {
        assertEquals(
            "5 · зачтено (НД)",
            formatMark(markOf(raw = "5/зачтено (НД, 01.06.26)", value = 5.0f, verdict = "зачтено", tag = "НД")),
        )
        assertEquals(
            "2 · не зачтено",
            formatMark(markOf(raw = "2/не зачтено", value = 2.0f, verdict = "не зачтено")),
        )
        assertEquals(
            "3 (не уч.)",
            formatMark(markOf(raw = "3 (не уч., 01.06.26)", value = 3.0f, tag = "не уч.")),
        )
    }

    // endregion

    // region: BarsDiscipline activity projections

    @Test
    fun `discipline projections handle empty activities list`() {
        val discipline = disciplineOf(emptyList())

        assertNull(discipline.currentScore)
        assertNull(discipline.finalMark)
        assertTrue(discipline.controlActivities.isEmpty())
        assertTrue(discipline.summaryActivities.isEmpty())
    }

    @Test
    fun `discipline projections handle missing weights and mixed activities`() {
        val activities = listOf(
            activity(BarsActivityType.CONTROL_ACTIVITY, "КМ 1", mark = parseBarsMark("4,5"), weight = null),
            activity(BarsActivityType.CONTROL_ACTIVITY, "КМ 2", mark = null, weight = null),
            activity(BarsActivityType.CONTROL_ACTIVITY, "КМ 3", mark = parseBarsMark("0"), weight = "20"),
            activity(BarsActivityType.CURRENT_SCORE, "Балл текущего контроля", mark = parseBarsMark("3,25"), weight = null),
            activity(BarsActivityType.CONTROL_WEEK, "Контрольная неделя №1", mark = null, weight = null),
            activity(BarsActivityType.CONTROL_WEEK, "Контрольная неделя №2", mark = parseBarsMark("5"), weight = null),
            activity(BarsActivityType.INTERMEDIATE_MARK, "ПА", mark = parseBarsMark("4"), weight = null),
            activity(BarsActivityType.UNDEFINED, "Доп. запись", mark = parseBarsMark("зачтено"), weight = null),
            activity(BarsActivityType.FINAL_MARK, "Итоговая оценка", mark = parseBarsMark("5"), weight = null),
        )
        val discipline = disciplineOf(activities)

        assertEquals(listOf("КМ 1", "КМ 2", "КМ 3"), discipline.controlActivities.map { it.name })
        assertEquals("3,25", formatMark(discipline.currentScore))
        assertEquals("5", formatMark(discipline.finalMark))
        assertEquals(
            listOf(
                BarsActivityType.CURRENT_SCORE,
                BarsActivityType.CONTROL_WEEK,
                BarsActivityType.INTERMEDIATE_MARK,
                BarsActivityType.UNDEFINED,
                BarsActivityType.FINAL_MARK,
            ),
            discipline.summaryActivities.map { it.type },
        )
    }

    @Test
    fun `discipline projections isolate control only and summary only lists`() {
        val controlOnly = disciplineOf(
            listOf(
                activity(BarsActivityType.CONTROL_ACTIVITY, "КМ 1", mark = parseBarsMark("5"), weight = null),
                activity(BarsActivityType.CONTROL_ACTIVITY, "КМ 2", mark = null, weight = null),
            ),
        )
        assertEquals(2, controlOnly.controlActivities.size)
        assertTrue(controlOnly.summaryActivities.isEmpty())
        assertNull(controlOnly.currentScore)
        assertNull(controlOnly.finalMark)

        val summaryOnly = disciplineOf(
            listOf(
                activity(BarsActivityType.CURRENT_SCORE, "Балл", mark = null, weight = null),
                activity(BarsActivityType.FINAL_MARK, "Итог", mark = parseBarsMark("4"), weight = null),
            ),
        )
        assertTrue(summaryOnly.controlActivities.isEmpty())
        assertNull(summaryOnly.currentScore)
        assertEquals("4", formatMark(summaryOnly.finalMark))
        assertEquals(listOf(BarsActivityType.FINAL_MARK), summaryOnly.summaryActivities.map { it.type })
    }

    @Test
    fun `finalMark and currentScore use the first matching activity even when its mark is null`() {
        val discipline = disciplineOf(
            listOf(
                activity(BarsActivityType.CURRENT_SCORE, "Балл 1", mark = null, weight = null),
                activity(BarsActivityType.CURRENT_SCORE, "Балл 2", mark = parseBarsMark("4"), weight = null),
                activity(BarsActivityType.FINAL_MARK, "Итог 1", mark = null, weight = null),
                activity(BarsActivityType.FINAL_MARK, "Итог 2", mark = parseBarsMark("5"), weight = null),
            ),
        )

        assertNull(discipline.currentScore)
        assertNull(discipline.finalMark)
        assertEquals(2, discipline.summaryActivities.size)
    }

    // endregion

    // region: AttendanceAnalysis edge cases

    @Test
    fun `attendance analysis handles zero total classes without division by zero or NaN`() {
        val emptySummary = analyzeAttendance(emptyList())
        assertEquals(0, emptySummary.total)
        assertEquals(0, emptySummary.present)
        assertEquals(0, emptySummary.excused)
        assertEquals(0, emptySummary.absent)
        assertEquals(100, emptySummary.percent)
        assertFalse(emptySummary.hasRecords)
        assertTrue(emptySummary.disciplines.isEmpty())

        val unknownOnly = analyzeAttendance(
            listOf(
                attendanceRecord("Физика", BarsAttendanceStatus.UNKNOWN, date = "01.10.26"),
                attendanceRecord("Физика", BarsAttendanceStatus.UNKNOWN, date = "02.10.26"),
            ),
        )
        assertEquals(0, unknownOnly.total)
        assertEquals(100, unknownOnly.percent)
        assertFalse(unknownOnly.hasRecords)
        assertTrue(unknownOnly.disciplines.isEmpty())

        val emptyDiscipline = DisciplineAttendance(
            name = "Физика",
            assessmentType = null,
            records = emptyList(),
            present = 0,
            excused = 0,
            absent = 0,
            longestSkipStreak = 0,
            currentSkipStreak = 0,
            risk = AttendanceRisk.OK,
        )
        assertEquals(0, emptyDiscipline.total)
        assertEquals(100, emptyDiscipline.percent)
        assertFalse(emptyDiscipline.skipShare.isNaN())
        assertTrue(emptyDiscipline.skipShare.isFinite())
        assertEquals(0.0, emptyDiscipline.skipShare)
    }

    @Test
    fun `attendance analysis handles all absences across threshold boundaries`() {
        val singleAbsent = analyzeAttendance(days("Физика", BarsAttendanceStatus.ABSENT))
        assertEquals(0, singleAbsent.percent)
        assertTrue(singleAbsent.hasRecords)
        val oneDiscipline = singleAbsent.disciplines.single()
        assertEquals(1, oneDiscipline.total)
        assertEquals(0, oneDiscipline.percent)
        assertEquals(1.0, oneDiscipline.skipShare)
        assertTrue(oneDiscipline.skipShare.isFinite())
        assertEquals(1, oneDiscipline.longestSkipStreak)
        assertEquals(1, oneDiscipline.currentSkipStreak)
        assertEquals(AttendanceRisk.WARNING, oneDiscipline.risk)

        val threeAbsent = analyzeAttendance(
            days(
                "Физика",
                BarsAttendanceStatus.ABSENT,
                BarsAttendanceStatus.ABSENT,
                BarsAttendanceStatus.ABSENT,
            ),
        )
        val threeDiscipline = threeAbsent.disciplines.single()
        assertEquals(0, threeAbsent.percent)
        assertEquals(0, threeDiscipline.percent)
        assertEquals(1.0, threeDiscipline.skipShare)
        assertEquals(3, threeDiscipline.longestSkipStreak)
        assertEquals(3, threeDiscipline.currentSkipStreak)
        assertEquals(AttendanceRisk.CRITICAL, threeDiscipline.risk)

        val fourAbsent = analyzeAttendance(
            days(
                "Физика",
                BarsAttendanceStatus.ABSENT,
                BarsAttendanceStatus.ABSENT,
                BarsAttendanceStatus.ABSENT,
                BarsAttendanceStatus.ABSENT,
            ),
        )
        assertEquals(0, fourAbsent.percent)
        assertEquals(1.0, fourAbsent.disciplines.single().skipShare)
        assertEquals(AttendanceRisk.CRITICAL, fourAbsent.disciplines.single().risk)
    }

    @Test
    fun `attendance analysis handles excused only skips as full ok attendance`() {
        val summary = analyzeAttendance(
            days(
                "Математика",
                BarsAttendanceStatus.EXCUSED,
                BarsAttendanceStatus.EXCUSED,
                BarsAttendanceStatus.EXCUSED,
                BarsAttendanceStatus.EXCUSED,
            ),
        )

        assertTrue(summary.hasRecords)
        assertEquals(0, summary.present)
        assertEquals(4, summary.excused)
        assertEquals(0, summary.absent)
        assertEquals(4, summary.total)
        assertEquals(100, summary.percent)

        val math = summary.disciplines.single()
        assertEquals(100, math.percent)
        assertEquals(0.0, math.skipShare)
        assertEquals(0, math.longestSkipStreak)
        assertEquals(0, math.currentSkipStreak)
        assertEquals(AttendanceRisk.OK, math.risk)
    }

    @Test
    fun `attendance analysis handles mixed statuses and excused break of absent streak`() {
        val records = listOf(
            attendanceRecord("Физика", BarsAttendanceStatus.ABSENT, date = "01.10.26", assessmentType = null),
            attendanceRecord("Физика", BarsAttendanceStatus.ABSENT, date = "02.10.26", assessmentType = "экзамен"),
            attendanceRecord("Физика", BarsAttendanceStatus.EXCUSED, date = "03.10.26", assessmentType = null),
            attendanceRecord("Физика", BarsAttendanceStatus.ABSENT, date = "04.10.26", assessmentType = null),
            attendanceRecord("Физика", BarsAttendanceStatus.PRESENT, date = "05.10.26", assessmentType = null),
            attendanceRecord("Физика", BarsAttendanceStatus.PRESENT, date = "06.10.26", assessmentType = null),
            attendanceRecord("Физика", BarsAttendanceStatus.UNKNOWN, date = "07.10.26", assessmentType = null),
        )

        val summary = analyzeAttendance(records)
        assertEquals(2, summary.present)
        assertEquals(1, summary.excused)
        assertEquals(3, summary.absent)
        assertEquals(6, summary.total)
        // (present + excused) / total = 3 / 6 = 50%
        assertEquals(50, summary.percent)

        val physics = summary.disciplines.single()
        assertEquals("экзамен", physics.assessmentType)
        assertEquals(0.5, physics.skipShare)
        assertEquals(2, physics.longestSkipStreak)
        assertEquals(0, physics.currentSkipStreak)
        assertEquals(AttendanceRisk.CRITICAL, physics.risk)
        // Newest known record first (UNKNOWN on 07.10.26 excluded)
        assertEquals("06.10.26", physics.records.first().date)
        assertEquals(6, physics.records.size)
    }

    @Test
    fun `attendance analysis sorts tied disciplines alphabetically and rounds percent`() {
        val records = days("Химия", BarsAttendanceStatus.PRESENT, BarsAttendanceStatus.PRESENT, BarsAttendanceStatus.ABSENT) +
            days("Алгебра", BarsAttendanceStatus.EXCUSED, BarsAttendanceStatus.PRESENT, BarsAttendanceStatus.ABSENT)

        val summary = analyzeAttendance(records)

        assertEquals(listOf("Алгебра", "Химия"), summary.disciplines.map { it.name })
        // 4 of 6 -> 67%
        assertEquals(67, summary.percent)
        val algebra = summary.disciplines.first()
        assertEquals(67, algebra.percent)
        assertEquals(AttendanceRisk.WARNING, algebra.risk)
    }

    // endregion

    private fun markOf(
        raw: String,
        value: Float?,
        verdict: String? = null,
        tag: String? = null,
    ) = BarsMark(
        raw = raw,
        value = value,
        date = null,
        retakenFrom = null,
        retakenDate = null,
        note = null,
        tag = tag,
        verdict = verdict,
    )

    private fun activity(
        type: BarsActivityType,
        name: String,
        mark: BarsMark?,
        weight: String?,
    ) = BarsActivity(
        type = type,
        name = name,
        weight = weight,
        weekNum = null,
        mark = mark,
        criteria = null,
    )

    private fun disciplineOf(activities: List<BarsActivity>) = BarsDiscipline(
        name = "Физика",
        person = "Иванов И.И.",
        assessmentType = "экзамен",
        units = "3ЗЕ",
        deadline = null,
        notes = emptyList(),
        activities = activities,
    )

    private fun days(discipline: String, vararg statuses: BarsAttendanceStatus) =
        statuses.mapIndexed { index, status ->
            attendanceRecord(
                discipline = discipline,
                status = status,
                date = "${(index + 1).toString().padStart(2, '0')}.10.26",
            )
        }

    private fun attendanceRecord(
        discipline: String,
        status: BarsAttendanceStatus,
        date: String,
        pair: Int = 1,
        assessmentType: String? = "экзамен",
    ) = BarsAttendanceRecord(
        id = (++nextId).toString(),
        date = date,
        pair = pair,
        timeStart = null,
        timeEnd = null,
        kind = "лекция",
        teacher = "Петров П.П.",
        discipline = discipline,
        assessmentType = assessmentType,
        group = "А-01-26",
        status = status,
        badges = emptyList(),
        raw = "",
    )
}
