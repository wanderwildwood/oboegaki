package com.wanderwildwood.oboegaki.tasks

/** How often a repeat comes round: iCalendar's FREQ, the plain ones. */
enum class Every(val freq: String) { DAYS("DAILY"), WEEKS("WEEKLY"), MONTHS("MONTHLY"), YEARS("YEARLY") }

/**
 * A repeat as Memo's task page sets it: every [n] days, weeks, months or years. It is written as
 * a plain RRULE, FREQ and INTERVAL only, which [nextOccurrence] moves a ticked task on by and
 * which CalDAV servers, Tasks.org and OpenTasks all read.
 */
data class Repeat(val every: Every, val n: Int) {
    init {
        require(n in 1..MAX_INTERVAL)
    }

    /** The RRULE's value, as it goes after "RRULE:". */
    val rule: String get() = "FREQ=${every.freq};INTERVAL=$n"

    companion object {
        const val MAX_INTERVAL = 999

        /**
         * [rule] as a [Repeat], or null when there is none or it says more than "every n
         * units" (an end, a count, given weekdays): such a rule is shown as set elsewhere and
         * left as it is unless the reader sets a new one.
         */
        fun of(rule: String?): Repeat? {
            if (rule.isNullOrBlank()) return null
            val parts = rule.trim().removePrefix("RRULE:").split(';').filter { it.isNotBlank() }.map { p ->
                val kv = p.split('=', limit = 2)
                if (kv.size != 2) return null
                kv[0].trim().uppercase() to kv[1].trim()
            }
            val map = parts.toMap()
            if (map.size != parts.size || !map.keys.all { it in PLAIN }) return null
            val every = Every.entries.firstOrNull { it.freq == map["FREQ"]?.uppercase() } ?: return null
            val n = map["INTERVAL"]?.let { it.toIntOrNull() ?: return null } ?: 1
            if (n !in 1..MAX_INTERVAL) return null
            return Repeat(every, n)
        }

        private val PLAIN = setOf("FREQ", "INTERVAL", "WKST")
    }
}
