package com.auraisland.dynamic.engine

import com.auraisland.dynamic.model.IslandActivity
import com.auraisland.dynamic.model.PriorityCategory

/**
 * Ranks simultaneous Dynamic Island activities according to user-customizable
 * priority rules, recency, and manual swipe selection.
 */
class ActivityPriorityEngine {

    /**
     * Sorts activities from highest priority (index 0) to lowest priority.
     * Rules:
     * 1. Priority category rank from [priorityOrder] (lower index = higher priority).
     * 2. Within calls, INCOMING always beats ONGOING, which beats MISSED.
     * 3. Within media, actively playing beats paused.
     * 4. More recent timestamp wins ties.
     */
    fun sort(
        activities: List<IslandActivity>,
        priorityOrder: List<PriorityCategory>
    ): List<IslandActivity> {
        val rankMap = buildMap<PriorityCategory, Int> {
            priorityOrder.forEachIndexed { index, category -> put(category, index) }
            PriorityCategory.entries.forEach { category ->
                if (!containsKey(category)) put(category, priorityOrder.size + category.defaultRank)
            }
        }
        return activities.sortedWith { a, b ->
            val rankA = rankMap[a.category] ?: Int.MAX_VALUE
            val rankB = rankMap[b.category] ?: Int.MAX_VALUE
            if (rankA != rankB) return@sortedWith rankA.compareTo(rankB)

            if (a is IslandActivity.Call && b is IslandActivity.Call) {
                val stateCmp = callUrgency(a.state).compareTo(callUrgency(b.state))
                if (stateCmp != 0) return@sortedWith stateCmp
            }
            if (a is IslandActivity.Music && b is IslandActivity.Music) {
                if (a.isPlaying != b.isPlaying) {
                    return@sortedWith if (a.isPlaying) -1 else 1
                }
            }
            b.timestampMs.compareTo(a.timestampMs)
        }
    }

    /**
     * Selects the active activity, honoring a pinned/swiped ID if still present
     * unless a strictly higher-priority urgent event (like an incoming call) arrives.
     */
    fun selectActive(
        sorted: List<IslandActivity>,
        selectedId: String?
    ): IslandActivity? {
        if (sorted.isEmpty()) return null
        val top = sorted.first()
        if (top is IslandActivity.Call && top.state == IslandActivity.CallState.INCOMING) {
            return top
        }
        if (selectedId == null) return top
        return sorted.firstOrNull { it.id == selectedId } ?: top
    }

    /**
     * Cycles to the next (+1) or previous (-1) activity in the sorted list.
     */
    fun cycleSelection(
        sorted: List<IslandActivity>,
        currentId: String?,
        step: Int
    ): IslandActivity? {
        if (sorted.isEmpty()) return null
        if (sorted.size == 1) return sorted.first()
        val currentIdx = sorted.indexOfFirst { it.id == currentId }.let { if (it < 0) 0 else it }
        val nextIdx = ((currentIdx + step) % sorted.size + sorted.size) % sorted.size
        return sorted[nextIdx]
    }

    /**
     * Removes expired transient activities based on user auto-dismiss windows.
     */
    fun pruneExpired(
        activities: List<IslandActivity>,
        nowMs: Long,
        notificationTtlMs: Long,
        batteryTtlMs: Long,
        deviceTtlMs: Long = 5_000L
    ): List<IslandActivity> {
        return activities.filter { activity ->
            if (activity.isOngoing) return@filter true
            val age = nowMs - activity.timestampMs
            when (activity) {
                is IslandActivity.Battery -> age < batteryTtlMs
                is IslandActivity.DeviceStatus -> age < deviceTtlMs
                is IslandActivity.Call -> age < maxOf(notificationTtlMs, 10_000L)
                is IslandActivity.Notification -> age < notificationTtlMs
                is IslandActivity.Timer -> age < notificationTtlMs
                else -> true
            }
        }
    }

    private fun callUrgency(state: IslandActivity.CallState): Int = when (state) {
        IslandActivity.CallState.INCOMING -> 0
        IslandActivity.CallState.ONGOING -> 1
        IslandActivity.CallState.MISSED -> 2
    }
}
