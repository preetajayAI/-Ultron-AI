package com.ultron.ai.core

data class AppEntry(val label: String, val packageName: String)

object AppMatcher {
    private val aliases = mapOf(
        "यूट्यूब" to "youtube", "युट्यूब" to "youtube", "क्रोम" to "chrome",
        "व्हाट्सएप" to "whatsapp", "व्हॉट्सॲप" to "whatsapp", "व्हाट्सऐप" to "whatsapp",
        "कैमरा" to "camera", "कॅमेरा" to "camera", "गैलरी" to "gallery", "गॅलरी" to "gallery",
        "सेटिंग" to "settings", "सेटिंग्स" to "settings", "setting" to "settings",
        "कैलकुलेटर" to "calculator", "कॅल्क्युलेटर" to "calculator",
        "google chrome" to "chrome", "you tube" to "youtube", "whats app" to "whatsapp"
    )

    fun normalize(name: String): String {
        var n = name.lowercase().trim()
            .removePrefix("the ").removePrefix("my ")
            .removeSuffix(" app").removeSuffix(" application").removeSuffix(" ऐप").trim()
        n = aliases[n] ?: n
        return n.filter { it.isLetterOrDigit() || Character.getType(it).toByte() == Character.NON_SPACING_MARK }
    }

    /** Exact label first, then prefix, then contained text. */
    fun find(spoken: String, apps: List<AppEntry>): AppEntry? {
        val wanted = normalize(spoken)
        if (wanted.length < 2) return null
        val labelled = apps.map { it to normalize(it.label) }
        return labelled.firstOrNull { it.second == wanted }?.first
            ?: labelled.filter { it.second.startsWith(wanted) }.minByOrNull { it.second.length }?.first
            ?: if (wanted.length >= 4) labelled.filter { wanted in it.second }.minByOrNull { it.second.length }?.first else null
    }
}
