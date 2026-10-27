package com.usaginoyami.calc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputRulesTest {
    @Test fun operatorsContinueTheResult() {
        listOf("+", "−", "×", "÷", "^", "%", "!").forEach { assertTrue(it, InputRules.continuesResult(it)) }
    }

    @Test fun numbersAndFunctionsStartANewExpression() {
        listOf("0", "7", ".", "π", "(", "sin(", "√(").forEach { assertFalse(it, InputRules.continuesResult(it)) }
    }
}
