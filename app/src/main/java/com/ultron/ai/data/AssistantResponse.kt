package com.ultron.ai.data

import com.ultron.ai.core.stripCodeFence
import org.json.JSONObject

data class AssistantResponse(
    val action: String = "answer",
    val reply: String,
    val lang: String = "en-IN",
    val target: String = "",
    val body: String = "",
    val subject: String = "",
    val whenIso: String = "",
    val code: String = "",
    val codeLanguage: String = "",
    val remember: String = ""
) {
    companion object {
        fun parse(raw: String): AssistantResponse {
            val json = runCatching {
                JSONObject(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1))
            }.getOrNull() ?: return AssistantResponse(reply = raw.trim())

            fun text(name: String) = if (json.isNull(name)) "" else json.optString(name)
            return AssistantResponse(
                action = text("action").ifBlank { "answer" },
                reply = text("reply"),
                lang = text("lang").ifBlank { "en-IN" },
                target = text("target"),
                body = text("body"),
                subject = text("subject"),
                whenIso = text("when"),
                code = stripCodeFence(text("code")),
                codeLanguage = text("code_language"),
                remember = text("remember")
            )
        }
    }
}
