package com.omersusin.ruta.data

/**
 * Local achievements ("badges") and the freeze-aware streak — the whole
 * gamification core is pure functions over stored totals: no server, no
 * account, nothing leaves the phone. Badge definitions mirror the proven
 * private-app kit (Stride-style list), expressed in Ruta's own words.
 */
object Achievements {

    enum class BadgeIcon { STEP, WALK, DISTANCE, DAY, STREAK, ROUTE, BREAK, CAMERA, MOON }

    data class Badge(
        val id: String,
        val title: String,
        val subtitle: String,
        val icon: BadgeIcon,
        /** Short glyph drawn inside the badge circle. */
        val glyph: String,
        val tintHex: Long,
    )

    /** Inputs evaluated from Room aggregates (see StatsRepository). */
    data class Inputs(
        val totalSteps: Long,
        val totalDistanceKm: Double,
        val bestDaySteps: Long,
        val workoutCount: Int,
        val longestWorkoutMeters: Double,
        val streakDays: Int,
        val breakCount: Int,
        val photoMarkerCount: Int,
        val hasNightWalk: Boolean,
    )

    val allBadges: List<Badge> = listOf(
        Badge("first_steps", "İlk Adımlar", "İlk adımın kaydedildi", BadgeIcon.STEP, "1", 0xFFE8502F),
        Badge("first_walk", "İlk Yürüyüş", "İlk GPS yürüyüşün bitti", BadgeIcon.WALK, "1", 0xFF2FA84F),
        Badge("km_10", "10 Kilometre", "Toplam 10 km yürüdün", BadgeIcon.DISTANCE, "10", 0xFFE9A13B),
        Badge("km_100", "100 Kilometre", "Toplam 100 km yürüdün", BadgeIcon.ROUTE, "100", 0xFF2456C8),
        Badge("km_500", "500 Kilometre", "Toplam 500 km yürüdün", BadgeIcon.ROUTE, "500", 0xFF7C3AED),
        Badge("day_10k", "10K'lık Gün", "Bir günde 10.000 adım", BadgeIcon.DAY, "10K", 0xFFE8502F),
        Badge("day_20k", "20K'lık Gün", "Bir günde 20.000 adım", BadgeIcon.DAY, "20K", 0xFFE9A13B),
        Badge("day_30k", "Ultra Gün", "Bir günde 30.000 adım", BadgeIcon.DAY, "30K", 0xFF7C3AED),
        Badge("streak_7", "7 Gün Seri", "Hedefine 7 gün üst üste ulaştın", BadgeIcon.STREAK, "7", 0xFFE8502F),
        Badge("streak_30", "30 Gün Seri", "Hedefine 30 gün üst üste ulaştın", BadgeIcon.STREAK, "30", 0xFF2456C8),
        Badge("walks_10", "10 Yürüyüş", "10 GPS yürüyüşü kaydettin", BadgeIcon.WALK, "10", 0xFF2FA84F),
        Badge("walks_50", "50 Yürüyüş", "50 GPS yürüyüşü kaydettin", BadgeIcon.WALK, "50", 0xFF0E7C66),
        Badge("long_walk", "10K Yürüyüşü", "Tek seferde 10 km yürüdün", BadgeIcon.ROUTE, "10K", 0xFFE9A13B),
        Badge("breaks_10", "Mola Ustası", "10 mola noktası işaretlendi", BadgeIcon.BREAK, "10", 0xFF0E7C66),
        Badge("photo_first", "Fotoğraflı Nokta", "İlk fotoğraflı marker'ın", BadgeIcon.CAMERA, "◎", 0xFF7C3AED),
        Badge("night_owl", "Gece Yürüyüşçüsü", "Gece yarısı yürüyüşü yaptın", BadgeIcon.MOON, "☾", 0xFF2456C8),
    )

    fun earnedBadges(input: Inputs): Set<String> {
        val earned = mutableSetOf<String>()
        if (input.totalSteps > 0) earned += "first_steps"
        if (input.workoutCount >= 1) earned += "first_walk"
        if (input.totalDistanceKm >= 10.0) earned += "km_10"
        if (input.totalDistanceKm >= 100.0) earned += "km_100"
        if (input.totalDistanceKm >= 500.0) earned += "km_500"
        if (input.bestDaySteps >= 10_000) earned += "day_10k"
        if (input.bestDaySteps >= 20_000) earned += "day_20k"
        if (input.bestDaySteps >= 30_000) earned += "day_30k"
        if (input.streakDays >= 7) earned += "streak_7"
        if (input.streakDays >= 30) earned += "streak_30"
        if (input.workoutCount >= 10) earned += "walks_10"
        if (input.workoutCount >= 50) earned += "walks_50"
        if (input.longestWorkoutMeters >= 10_000.0) earned += "long_walk"
        if (input.breakCount >= 10) earned += "breaks_10"
        if (input.photoMarkerCount >= 1) earned += "photo_first"
        if (input.hasNightWalk) earned += "night_owl"
        return earned
    }
}

/**
 * Current goal streak with freeze days: one missed day per week (by
 * epoch-day/7 block) keeps the streak alive instead of resetting it —
 * rest days are a feature, not a failure.
 */
object StreakCalculator {

    fun currentStreak(
        stepsByDay: Map<Long, Long>,
        todayEpochDay: Long,
        goalSteps: Int,
        freezesPerWeek: Int = 1,
        restDays: Set<Long> = emptySet(),
    ): Int {
        fun isGoalDay(epochDay: Long): Boolean =
            (stepsByDay[epochDay] ?: 0L) >= goalSteps.toLong()

        var day = todayEpochDay
        // Today not completed yet doesn't break the streak (a goal-met
        // rest day still counts via the loop below).
        if (!isGoalDay(day)) day -= 1

        var streak = 0
        val frozenWeeks = mutableSetOf<Long>()
        while (true) {
            when {
                isGoalDay(day) -> {
                    streak++
                    day -= 1
                }
                day in restDays -> {
                    // Declared rest (sick/break mode): bridges like a
                    // freeze but never consumes the weekly freeze.
                    // No streak>0 requirement: a rest head must not
                    // break an otherwise intact streak either.
                    day -= 1
                }
                streak > 0 && frozenWeeks.count { it == Math.floorDiv(day, 7L) } < freezesPerWeek &&
                    Math.floorDiv(day, 7L) !in frozenWeeks -> {
                    // Freeze bridges the gap: streak continues but the
                    // frozen day itself does not increment the count.
                    frozenWeeks += Math.floorDiv(day, 7L)
                    day -= 1
                }
                else -> break
            }
        }
        return streak
    }
}
