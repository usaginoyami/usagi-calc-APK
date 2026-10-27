package com.usaginoyami.calc

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.E
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

class CalcException(message: String) : Exception(message)

enum class AngleMode { DEG, RAD }

/**
 * Motor de cálculo: interpreta a expressão digitada (+ − × ÷ ^ % ! ( ), funções
 * científicas, π e e) respeitando a precedência. Fecha parênteses faltando no fim.
 */
object CalcEngine {

    /** Um número seguido de % (ex.: "10%"), sem mais nada no termo. */
    private val PLAIN_PERCENT = Regex("[0-9.]+%")

    fun evaluate(input: String, angle: AngleMode = AngleMode.DEG): Double =
        Parser(input, angle).parse()

    /** Formata com até 12 dígitos significativos, sem ruído de ponto flutuante (0.1+0.2 → 0.3). */
    fun format(value: Double): String {
        if (value.isNaN() || value.isInfinite()) throw CalcException("Resultado inválido")
        if (value == 0.0) return "0"
        val rounded = BigDecimal(value).round(MathContext(12)).stripTrailingZeros()
        val magnitude = abs(value)
        return if (magnitude >= 1e12 || magnitude < 1e-9) rounded.toString() else rounded.toPlainString()
    }

    private class Parser(source: String, private val angle: AngleMode) {
        private val s = source
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(" ", "")
            .replace(",", ".")
        private var pos = 0

        fun parse(): Double {
            if (s.isEmpty()) throw CalcException("Expressão vazia")
            val value = expr()
            if (pos < s.length) throw CalcException("Símbolo inesperado '${s[pos]}'")
            return value
        }

        private fun peek(): Char? = s.getOrNull(pos)

        private fun eat(c: Char): Boolean {
            if (peek() == c) {
                pos++
                return true
            }
            return false
        }

        private fun closeParen() {
            // No fim da expressão o parêntese é fechado automaticamente.
            if (!eat(')') && pos < s.length) throw CalcException("Falta fechar ')'")
        }

        // expr := term (('+' | '-') term)*
        // "200+10%" soma 10% *de 200* (220), como nas calculadoras de celular.
        // Em × e ÷ o % continua sendo só ÷100 ("200×10%" = 20).
        private fun expr(): Double {
            var v = term()
            while (true) {
                val sign = when {
                    eat('+') -> 1.0
                    eat('-') -> -1.0
                    else -> return v
                }
                val start = pos
                val t = term()
                val plainPercent = PLAIN_PERCENT.matches(s.substring(start, pos))
                v += sign * (if (plainPercent) v * t else t)
            }
        }

        // term := unary (('*' | '/' | multiplicação implícita) ...)*
        private fun term(): Double {
            var v = unary()
            while (true) {
                val c = peek()
                when {
                    eat('*') -> v *= unary()
                    eat('/') -> {
                        val d = unary()
                        if (d == 0.0) throw CalcException("Divisão por zero")
                        v /= d
                    }
                    c != null && (c == '(' || c == 'π' || c == '√' || c.isLetter()) -> v *= power()
                    else -> return v
                }
            }
        }

        // unary := ('-' | '+') unary | power
        private fun unary(): Double = when {
            eat('-') -> -unary()
            eat('+') -> unary()
            else -> power()
        }

        // power := postfix ('^' unary)?   (associa à direita; -2^2 = -4)
        private fun power(): Double {
            val base = postfix()
            return if (eat('^')) base.pow(unary()) else base
        }

        // postfix := primary ('%' | '!')*
        private fun postfix(): Double {
            var v = primary()
            while (true) {
                when {
                    eat('%') -> v /= 100.0
                    eat('!') -> v = factorial(v)
                    else -> return v
                }
            }
        }

        private fun primary(): Double {
            val c = peek() ?: throw CalcException("Expressão incompleta")
            return when {
                c.isDigit() || c == '.' -> number()
                c == '(' -> {
                    pos++
                    val v = expr()
                    closeParen()
                    v
                }
                c == 'π' -> {
                    pos++
                    PI
                }
                c == '√' -> {
                    pos++
                    squareRoot(unary())
                }
                c.isLetter() -> identifier()
                else -> throw CalcException("Símbolo inesperado '$c'")
            }
        }

        private fun number(): Double {
            val start = pos
            var dot = false
            while (pos < s.length && (s[pos].isDigit() || (s[pos] == '.' && !dot))) {
                if (s[pos] == '.') dot = true
                pos++
            }
            // Notação científica gerada por format(), ex.: 1.5E+13 ou 2E-10 (assim o resultado pode ser reaproveitado).
            if (peek() == 'E') {
                var p = pos + 1
                if (s.getOrNull(p) == '+' || s.getOrNull(p) == '-') p++
                if (s.getOrNull(p)?.isDigit() == true) {
                    while (s.getOrNull(p)?.isDigit() == true) p++
                    pos = p
                }
            }
            return s.substring(start, pos).toDoubleOrNull() ?: throw CalcException("Número inválido")
        }

        private fun identifier(): Double {
            val start = pos
            while (pos < s.length && s[pos].isLetter()) pos++
            val name = s.substring(start, pos)
            if (name == "e") return E
            if (name == "pi") return PI
            if (!eat('(')) throw CalcException("Função desconhecida '$name'")
            val arg = expr()
            closeParen()
            return applyFunction(name, arg)
        }

        private fun applyFunction(name: String, x: Double): Double = when (name) {
            "sin" -> clean(sin(toRadians(x)))
            "cos" -> clean(cos(toRadians(x)))
            "tan" -> {
                if (angle == AngleMode.DEG && Math.floorMod(x.toLong(), 180L) == 90L && x == floor(x)) {
                    throw CalcException("tan indefinida")
                }
                clean(tan(toRadians(x)))
            }
            "asin" -> {
                if (x < -1 || x > 1) throw CalcException("Fora do domínio")
                fromRadians(asin(x))
            }
            "acos" -> {
                if (x < -1 || x > 1) throw CalcException("Fora do domínio")
                fromRadians(acos(x))
            }
            "atan" -> fromRadians(atan(x))
            "log" -> {
                if (x <= 0) throw CalcException("Fora do domínio")
                log10(x)
            }
            "ln" -> {
                if (x <= 0) throw CalcException("Fora do domínio")
                ln(x)
            }
            "sqrt" -> squareRoot(x)
            "abs" -> abs(x)
            else -> throw CalcException("Função desconhecida '$name'")
        }

        private fun toRadians(x: Double) = if (angle == AngleMode.DEG) Math.toRadians(x) else x
        private fun fromRadians(x: Double) = if (angle == AngleMode.DEG) Math.toDegrees(x) else x

        /** sin(180°) dá 1.2e-16 em ponto flutuante; tratamos como zero. */
        private fun clean(x: Double) = if (abs(x) < 1e-12) 0.0 else x

        private fun squareRoot(x: Double): Double {
            if (x < 0) throw CalcException("Raiz de número negativo")
            return sqrt(x)
        }

        private fun factorial(x: Double): Double {
            if (x < 0 || x != floor(x) || x > 170) throw CalcException("Fatorial inválido")
            var r = 1.0
            for (i in 2..x.toInt()) r *= i
            return r
        }
    }
}
