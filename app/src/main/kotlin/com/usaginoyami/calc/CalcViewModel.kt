package com.usaginoyami.calc

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.app.Application
import androidx.lifecycle.AndroidViewModel

class CalcViewModel(app: Application) : AndroidViewModel(app) {

    private val store = CalcStore(app)

    var expression by mutableStateOf("")
        private set
    var preview by mutableStateOf("")
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var scientific by mutableStateOf(store.scientific)
        private set
    var angle by mutableStateOf(if (store.radians) AngleMode.RAD else AngleMode.DEG)
        private set

    val history = mutableStateListOf<HistoryItem>().also { it.addAll(store.loadHistory()) }

    // Do mais longo para o mais curto: "asin(" precisa ser testado antes de "sin(".
    private val functionTokens = listOf("asin(", "acos(", "atan(", "sin(", "cos(", "tan(", "log(", "ln(", "√(")

    /** true logo após "=" (ou ao reaproveitar do histórico): número novo começa outra conta. */
    private var startsFresh = false

    fun input(token: String) {
        error = null
        if (startsFresh && !InputRules.continuesResult(token)) expression = ""
        startsFresh = false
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
        startsFresh = false
        val token = functionTokens.firstOrNull { expression.endsWith(it) }
        expression = expression.dropLast(token?.length ?: 1)
        updatePreview()
    }

    fun clear() {
        startsFresh = false
        expression = ""
        preview = ""
        error = null
    }

    fun calculate() {
        if (expression.isEmpty()) return
        try {
            val result = CalcEngine.format(CalcEngine.evaluate(expression, angle))
            history.add(0, HistoryItem(expression, result))
            while (history.size > HistoryCodec.MAX_ITEMS) history.removeAt(history.size - 1)
            store.saveHistory(history)
            expression = result
            startsFresh = true
            preview = ""
            error = null
        } catch (e: CalcException) {
            error = e.message
        }
    }

    fun reuse(item: HistoryItem) {
        expression = item.result
        startsFresh = true
        updatePreview()
    }

    fun clearHistory() {
        history.clear()
        store.saveHistory(history)
    }

    fun toggleScientific() {
        scientific = !scientific
        store.scientific = scientific
    }

    fun toggleAngle() {
        angle = if (angle == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
        store.radians = angle == AngleMode.RAD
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
