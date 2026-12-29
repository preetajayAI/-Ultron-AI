package com.ultron.ai.core

/** Simple commands that work without Gemini. Pure Kotlin so it can be tested on any JVM. */
sealed class LocalCommand {
    data class OpenApp(val name: String) : LocalCommand()
    data class YouTube(val query: String) : LocalCommand()
    data class Note(val text: String) : LocalCommand()
    data class Reminder(val text: String, val delayMillis: Long) : LocalCommand()
    data class Calculate(val expression: String) : LocalCommand()
    object Time : LocalCommand()
    object Date : LocalCommand()
    object Unknown : LocalCommand()
}

object CommandParser {
    private val wakeWord = Regex("^\\s*(hey\\s+|ok\\s+)?(ultron|अल्ट्रॉन|अल्ट्रोन)(\\s+ai)?[\\s,.:!]*", RegexOption.IGNORE_CASE)

    private val openPrefix = Regex("^(?:please\\s+)?(?:open|launch|start)\\s+(.+)$", RegexOption.IGNORE_CASE)
    private val openSuffix = Regex(
        "^(.+?)\\s+(?:kholo|khol do|kholiye|open karo|open kar do|open kar|chalu karo|ughad|ughada|खोलो|खोल दो|ओपन करो|उघड|उघडा|चालू करा)$",
        RegexOption.IGNORE_CASE
    )

    private val songWords = "(?:gana|gaana|gaane|song|songs|music|गाना|गाने|गाणं|गाणे)"
    private val playWords = "(?:chalao|chala do|bajao|baja do|sunao|play karo|lava|laav|चलाओ|बजाओ|सुनाओ|लावा|लाव)"
    private val songSuffix = Regex("^(.*?$songWords)\\s+$playWords$", RegexOption.IGNORE_CASE)
    private val playPrefix = Regex("^play\\s+(.+)$", RegexOption.IGNORE_CASE)
    private val youtubeSearch = Regex(
        "^(?:youtube\\s+(?:par|pe|pr|var)\\s+(.+?)\\s+(?:search karo|search kar|dhundo|shodha)|search\\s+(.+?)\\s+on\\s+youtube)$",
        RegexOption.IGNORE_CASE
    )

    private val note = Regex(
        "^(?:take a note|make a note|note down|note likho|note karo|नोट लिखो|नोंद करा|note)\\s*[:,-]?\\s+(.+)$",
        RegexOption.IGNORE_CASE
    )
    private val delay = Regex(
        "(\\d{1,5})\\s*(seconds?|sec|minutes?|mins?|hours?|ghante|ghanta|मिनट|मिनिट|मिनिटांनी|घंटे|तास|तासांनी)\\s*(?:baad|later|nantar|बाद|नंतर)?",
        RegexOption.IGNORE_CASE
    )
    private val remindWords = listOf("remind", "reminder", "yaad dila", "athvan", "याद दिला", "आठवण")

    fun stripWakeWord(input: String): String = wakeWord.replace(input.trim(), "").trim()

    fun parse(input: String): LocalCommand {
        val text = stripWakeWord(input).trim().trimEnd('.', '?', '!', '।').trim()
        if (text.isEmpty()) return LocalCommand.Unknown
        val lower = text.lowercase()

        if (remindWords.any { it in lower }) {
            val match = delay.find(lower) ?: return LocalCommand.Unknown
            val amount = match.groupValues[1].toLong()
            val unit = match.groupValues[2]
            val factor = when {
                unit.startsWith("sec") -> 1_000L
                unit.startsWith("min") || unit.startsWith("मिन") -> 60_000L
                else -> 3_600_000L
            }
            return LocalCommand.Reminder(text, amount * factor)
        }
        note.find(text)?.let { return LocalCommand.Note(it.groupValues[1].trim()) }

        youtubeSearch.find(text)?.let { m ->
            val query = m.groupValues[1].ifBlank { m.groupValues[2] }
            return LocalCommand.YouTube(query.trim())
        }
        songSuffix.find(text)?.let {
            val query = it.groupValues[1].replace(Regex("^(ek|एक|koi|कोई)\\s+", RegexOption.IGNORE_CASE), "")
            return LocalCommand.YouTube(query.trim())
        }
        playPrefix.find(text)?.let { return LocalCommand.YouTube(it.groupValues[1].trim()) }

        openPrefix.find(text)?.let { return LocalCommand.OpenApp(it.groupValues[1].trim()) }
        openSuffix.find(text)?.let { return LocalCommand.OpenApp(it.groupValues[1].trim()) }

        if (lower in setOf("time", "what time is it", "what is the time", "kitne baje hain", "time kya hai", "time batao", "समय क्या है", "किती वाजले")) {
            return LocalCommand.Time
        }
        if (lower in setOf("date", "what is the date", "what's the date", "aaj ki date", "aaj ki tarikh", "date batao", "आज की तारीख", "आजची तारीख")) {
            return LocalCommand.Date
        }
        if (text.any { it in "0123456789" } && MathEval.evaluate(text) != null) {
            return LocalCommand.Calculate(text)
        }
        return LocalCommand.Unknown
    }
}
