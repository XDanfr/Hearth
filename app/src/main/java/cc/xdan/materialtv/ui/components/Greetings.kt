package cc.xdan.materialtv.ui.components

import kotlin.random.Random

/** Home greeting: time-of-day lines with proper punctuation (? for questions, . for statements). */
object Greetings {
    private val morning = listOf("Good morning", "Morning", "Rise and shine", "Fresh start")
    private val earlyAfternoon = listOf("Good afternoon", "Afternoon", "Hope lunch was good")
    private val lateAfternoon = listOf(
        "Good afternoon",
        "Welcome back",
        "Ready to watch?",
        "What's on tonight?",
        "Kick back",
        "Popcorn time",
    )
    private val evening = listOf("Good evening", "Evening", "Time to unwind", "Settle in", "Movie night")
    private val night = listOf("Still up?", "Night owl mode", "One more episode?", "Late night cinema")

    fun forHour(hour: Int, seed: Long): String {
        val list = when (hour) {
            in 5..11 -> morning
            in 12..13 -> earlyAfternoon
            in 14..17 -> lateAfternoon
            in 18..21 -> evening
            else -> night
        }
        return list[Random(seed).nextInt(list.size)]
    }

    fun line(greeting: String, name: String?): String {
        val trimmed = greeting.trim()
        val punct = if (trimmed.endsWith("?") || trimmed.endsWith("!") || trimmed.endsWith(".")) trimmed.last() else '.'
        val body = trimmed.trimEnd('.', '?', '!')
        return if (name.isNullOrBlank()) "$body$punct" else "$body, ${name.trim()}$punct"
    }
}
