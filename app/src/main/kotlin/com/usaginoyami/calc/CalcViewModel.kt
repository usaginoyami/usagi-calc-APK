package com.usaginoyami.calc

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

data class HistoryItem(val expression: String, val result: String)

class CalcViewModel : ViewModel() {

    var expression by mutableStateOf("")
        private set
    var preview by mutableStateOf("")
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var scientific by mutableStateOf(false)
        private set
    var angle by mutableStateOf(AngleMode.DEG)
        private set

    val history = mutableStateListOf<HistoryItem>()

    // Do mais longo para o mais curto: "asin(" precisa ser testado antes de "sin(".
    private val functionTokens = listOf("asin(", "acos(", "atan(", "sin(", "cos(", "tan(", "log(", "ln(", "√(")

    fun input(token: String) {
        error = null
        expression += token
        updatePreview()
    }

    fun parenthesis() {
        val open = expression.count { it == '(' }
        val close = expression.count { it == ')' }
        val last = expression.lastOrNull()
        val canClose = open > close && last != null && (last.isDigit() || last == ')' || last == '%' || last == '!' || last == 'π')
        input(if (canClose) ")" else "(")
    }

    fun backspace() {
        error = null
        val token = functionTokens.firstOrNull { expression.endsWith(it) }
        expression = expression.dropLast(token?.length ?: 1)
        updatePreview()
    }

    fun clear() {
        expression = ""
        preview = ""
        error = null
    }

    fun calculate() {
        if (expression.isEmpty()) return
        try {
            val result = CalcEngine.format(CalcEngine.evaluate(expression, angle))
            history.add(0, HistoryItem(expression, result))
            expression = result
            preview = ""
            error = null
        } catch (e: CalcException) {
            error = e.message
        }
    }

    fun reuse(item: HistoryItem) {
        expression = item.result
        updatePreview()
    }

    fun clearHistory() = history.clear()

    fun toggleScientific() {
        scientific = !scientific
    }

    fun toggleAngle() {
        angle = if (angle == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
        updatePreview()
    }

    private fun updatePreview() {
        preview = try {
            val result = CalcEngine.format(CalcEngine.evaluate(expression, angle))
            if (result == expression) "" else result
        } catch (e: CalcException) {
            ""
        }
    }
}
