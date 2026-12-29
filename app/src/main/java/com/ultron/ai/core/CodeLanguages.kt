package com.ultron.ai.core

enum class CodeLanguage(val display: String, val extension: String) {
    PYTHON("Python", "py"), JAVA("Java", "java"), KOTLIN("Kotlin", "kt"), HTML("HTML", "html"),
    CSS("CSS", "css"), JAVASCRIPT("JavaScript", "js"), C("C", "c"), CPP("C++", "cpp"),
    SQL("SQL", "sql"), PHP("PHP", "php"), XML("XML", "xml"), TEXT("Text", "txt");

    companion object {
        fun from(name: String?): CodeLanguage {
            val n = name?.trim()?.lowercase() ?: return TEXT
            return entries.firstOrNull { it.display.lowercase() == n || it.extension == n || it.name.lowercase() == n }
                ?: TEXT
        }
    }
}

/** Removes a surrounding Markdown fence if the model added one. */
fun stripCodeFence(code: String): String {
    val trimmed = code.trim()
    if (!trimmed.startsWith("```") || !trimmed.endsWith("```") || trimmed.length < 6) return code.trim('\n')
    return trimmed.substringAfter('\n', "").removeSuffix("```").trimEnd()
}
