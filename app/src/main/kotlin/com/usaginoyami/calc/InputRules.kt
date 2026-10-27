package com.usaginoyami.calc

/** Regras de digitação (Kotlin puro, testável). */
object InputRules {
    private val operators = setOf("+", "−", "×", "÷", "^", "%", "!")

    /**
     * Depois de um "=" (ou de reaproveitar um resultado do histórico):
     * operadores continuam a conta; número, vírgula, π, função ou "(" começam uma conta nova.
     */
    fun continuesResult(token: String): Boolean = token in operators
}
