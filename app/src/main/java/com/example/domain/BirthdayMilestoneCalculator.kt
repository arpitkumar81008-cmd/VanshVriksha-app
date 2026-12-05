package com.example.domain

import java.util.Calendar
import java.util.concurrent.TimeUnit

enum class MilestoneKind {
    BIRTHDAY,
    ANNIVERSARY
}

data class UpcomingMilestone(
    val memberId: String,
    val memberName: String,
    val memberNameHi: String,
    val partnerName: String?,
    val partnerNameHi: String?,
    val photoBase64: String,
    val gender: String,
    val kind: MilestoneKind,
    val month: Int, // 1..12
    val day: Int,   // 1..31
    val originYear: Int?,
    val daysUntil: Int,
    val yearsTurning: Int?
) {
    fun displayTitle(lang: AppLanguage): String {
        val primary = if (lang == AppLanguage.HI && memberNameHi.isNotBlank()) memberNameHi else memberName
        return if (kind == MilestoneKind.ANNIVERSARY && !partnerName.isNullOrBlank()) {
            val partner = if (lang == AppLanguage.HI && !partnerNameHi.isNullOrBlank()) partnerNameHi else partnerName
            "$primary & $partner"
        } else {
            primary
        }
    }

    fun formattedDate(lang: AppLanguage): String {
        val enMonths = listOf("", "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val hiMonths = listOf("", "जन", "फ़र", "मार्च", "अप्रै", "मई", "जून", "जुल", "अग", "सित", "अक्टू", "नवं", "दिस")
        val mStr = if (lang == AppLanguage.HI) hiMonths.getOrElse(month) { "" } else enMonths.getOrElse(month) { "" }
        return "$day $mStr"
    }
}

/**
 * Computes upcoming family birthdays & wedding anniversaries using Calendar (API 24+ safe).
 */
object BirthdayMilestoneCalculator {

    fun computeUpcoming(members: List<FamilyMember>): List<UpcomingMilestone> {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val currentYear = today.get(Calendar.YEAR)
        val byId = members.associateBy { it.id }
        val result = mutableListOf<UpcomingMilestone>()
        val seenAnniversaries = mutableSetOf<String>()

        for (m in members) {
            // Birthdays (for living members, or memorial birthdates)
            parseDate(m.birthDate)?.let { (year, month, day) ->
                val (daysUntil, nextYear) = computeDaysUntil(today, currentYear, month, day)
                result.add(
                    UpcomingMilestone(
                        memberId = m.id,
                        memberName = m.name,
                        memberNameHi = m.nameHi,
                        partnerName = null,
                        partnerNameHi = null,
                        photoBase64 = m.photoBase64,
                        gender = m.gender,
                        kind = MilestoneKind.BIRTHDAY,
                        month = month,
                        day = day,
                        originYear = year,
                        daysUntil = daysUntil,
                        yearsTurning = year?.let { (nextYear - it).coerceAtLeast(0) }
                    )
                )
            }

            // Anniversaries (deduplicated per couple)
            parseDate(m.anniversaryDate)?.let { (year, month, day) ->
                val spouse = m.spouseIds.firstOrNull()?.let { byId[it] }
                val coupleKey = if (spouse != null) {
                    listOf(m.id, spouse.id).sorted().joinToString("|") + "|$month-$day"
                } else {
                    "${m.id}|$month-$day"
                }
                if (coupleKey !in seenAnniversaries) {
                    seenAnniversaries.add(coupleKey)
                    val (daysUntil, nextYear) = computeDaysUntil(today, currentYear, month, day)
                    result.add(
                        UpcomingMilestone(
                            memberId = m.id,
                            memberName = m.name,
                            memberNameHi = m.nameHi,
                            partnerName = spouse?.name,
                            partnerNameHi = spouse?.nameHi,
                            photoBase64 = m.photoBase64,
                            gender = m.gender,
                            kind = MilestoneKind.ANNIVERSARY,
                            month = month,
                            day = day,
                            originYear = year,
                            daysUntil = daysUntil,
                            yearsTurning = year?.let { (nextYear - it).coerceAtLeast(0) }
                        )
                    )
                }
            }
        }

        return result.sortedBy { it.daysUntil }
    }

    private fun parseDate(raw: String): Triple<Int?, Int, Int>? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        val parts = clean.split("-", "/").mapNotNull { it.toIntOrNull() }
        return when {
            parts.size == 3 && parts[0] > 1000 && parts[1] in 1..12 && parts[2] in 1..31 ->
                Triple(parts[0], parts[1], parts[2])
            parts.size == 2 && parts[0] in 1..12 && parts[1] in 1..31 ->
                Triple(null, parts[0], parts[1])
            else -> null
        }
    }

    private fun computeDaysUntil(
        today: Calendar,
        currentYear: Int,
        month: Int,
        day: Int
    ): Pair<Int, Int> {
        val target = Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day.coerceAtMost(28.coerceAtLeast(getActualMaximum(Calendar.DAY_OF_MONTH))))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        var targetYear = currentYear
        if (target.before(today)) {
            targetYear = currentYear + 1
            target.set(Calendar.YEAR, targetYear)
        }
        val diffMillis = target.timeInMillis - today.timeInMillis
        val days = TimeUnit.MILLISECONDS.toDays(diffMillis).toInt().coerceAtLeast(0)
        return days to targetYear
    }
}
