package kekmech.ru.feature_schedule_shared

private const val ACADEMIC_HOURS_PER_CLASS = 2

public data class WeeklyWorkloadSummary(
    val totalClasses: Int,
    val lectureCount: Int,
    val practiceCount: Int,
    val labCount: Int,
    val otherCount: Int,
    val totalAcademicHours: Int,
    val distinctGroups: List<String>,
    val busyDays: Int,
)

/** Computes weekly workload metrics (1 pair = 2 academic hours) across all days in [week]. */
public fun calculateWeeklyWorkload(week: Week): WeeklyWorkloadSummary {
    val allClasses = week.days.flatMap { it.classes }
    val totalClasses = allClasses.size
    var lectureCount = 0
    var practiceCount = 0
    var labCount = 0
    var otherCount = 0

    for (classes in allClasses) {
        when (classes.type) {
            ClassesType.LECTURE -> lectureCount++
            ClassesType.PRACTICE -> practiceCount++
            ClassesType.LAB -> labCount++
            ClassesType.COURSE,
            ClassesType.EXAM,
            ClassesType.CONSULTATION,
            ClassesType.UNDEFINED,
            -> otherCount++
        }
    }

    return WeeklyWorkloadSummary(
        totalClasses = totalClasses,
        lectureCount = lectureCount,
        practiceCount = practiceCount,
        labCount = labCount,
        otherCount = otherCount,
        totalAcademicHours = totalClasses * ACADEMIC_HOURS_PER_CLASS,
        distinctGroups = collectDistinctGroups(allClasses),
        busyDays = week.days.count { it.classes.isNotEmpty() },
    )
}

private fun collectDistinctGroups(allClasses: List<Classes>): List<String> =
    allClasses
        .asSequence()
        .flatMap { expandClassGroups(it).asSequence() }
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinctBy(String::lowercase)
        .sortedBy(String::lowercase)
        .toList()

private fun expandClassGroups(classes: Classes): List<String> {
    val fromList = classes.groupList.flatMap(::expandMpeiGroups)
    if (fromList.isNotEmpty()) return fromList
    return expandMpeiGroups(classes.groups)
}
