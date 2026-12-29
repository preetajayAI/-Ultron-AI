package com.ultron.ai.core

import kotlin.math.*

/** Small recursive-descent calculator. Returns null for anything it cannot evaluate. */
object MathEval {
    fun evaluate(expression: String): Double? = try {
        val cleaned = expression.lowercase()
            .replace("×", "*").replace("÷", "/").replace("−", "-")
            .replace(Regex("\\s+"), "")
        val parser = Parser(cleaned)
        val value = parser.expression()
        if (parser.done() && value.isFinite()) value else null
    } catch (e: IllegalArgumentException) {
        null
    }

    fun format(value: Double): String =
        if (value == floor(value) && abs(value) < 1e15) value.toLong().toString()
        else java.math.BigDecimal(value).round(java.math.MathContext(12)).stripTrailingZeros().toPlainString()

    private class Parser(private val s: String) {
        private var pos = 0
        private var depth = 0

        fun done() = pos == s.length

        private fun eat(c: Char): Boolean {
            if (pos < s.length && s[pos] == c) {
                pos++
                return true
            }
            return false
        }

        fun expression(): Double {
            var v = term()
            while (true) {
                v = when {
                    eat('+') -> v + term()
                    eat('-') -> v - term()
                    else -> return v
                }
            }
        }

        private fun term(): Double {
            var v = unary()
            while (true) {
                v = when {
                    eat('*') -> v * unary()
                    eat('/') -> v / unary()
                    eat('%') -> v % unary()
                    else -> return v
                }
            }
        }

        private fun unary(): Double {
            require(++depth < 200) { "too deep" }
            val v = when {
                eat('-') -> -unary()
                eat('+') -> unary()
                else -> power()
            }
            depth--
            return v
        }

        private fun power(): Double {
            val base = atom()
            return if (eat('^')) base.pow(unary()) else base
        }

        private fun atom(): Double {
            if (eat('(')) {
                val v = expression()
                require(eat(')')) { "missing )" }
                return v
            }
            val start = pos
            if (pos < s.length && s[pos] in 'a'..'z') {
                while (pos < s.length && s[pos] in 'a'..'z') pos++
                return when (val name = s.substring(start, pos)) {
                    "pi" -> PI
                    "e" -> E
                    else -> {
                        require(eat('(')) { "missing (" }
                        val a = expression()
                        require(eat(')')) { "missing )" }
                        when (name) {
                            "sqrt" -> sqrt(a)
                            "sin" -> sin(Math.toRadians(a))
                            "cos" -> cos(Math.toRadians(a))
                            "tan" -> tan(Math.toRadians(a))
                            "log" -> log10(a)
                            "ln" -> ln(a)
                            "abs" -> abs(a)
                            else -> throw IllegalArgumentException("unknown function")
                        }
                    }
                }
            }
            while (pos < s.length && (s[pos] in '0'..'9' || s[pos] == '.')) pos++
            require(pos > start) { "number expected" }
            return s.substring(start, pos).toDouble()
        }
    }
}
