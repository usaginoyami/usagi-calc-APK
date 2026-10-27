package com.usaginoyami.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CalcEngineTest {

    private fun calc(expr: String, angle: AngleMode = AngleMode.DEG) =
        CalcEngine.format(CalcEngine.evaluate(expr, angle))

    @Test fun precedence() {
        assertEquals("14", calc("2+3×4"))
        assertEquals("20", calc("(2+3)×4"))
        assertEquals("2.5", calc("10÷4"))
    }

    @Test fun floatingPointNoise() {
        assertEquals("0.3", calc("0.1+0.2"))
    }

    @Test fun percent() {
        assertEquals("0.5", calc("50%"))
        assertEquals("20", calc("200×10%"))
    }

    @Test fun percentOfTheAmountWhenAddingOrSubtracting() {
        assertEquals("220", calc("200+10%"))
        assertEquals("180", calc("200−10%"))
        assertEquals("165", calc("100+50%+10%"))
        assertEquals("20", calc("200×10%"))
        assertEquals("1000", calc("2000÷200%"))
    }

    @Test fun scientificNotationCanBeReused() {
        assertEquals("2E+13", calc("1E+13×2"))
        assertEquals("3E-10", calc("1.5E-10×2"))
        // O resultado de format() sempre pode voltar para a expressão.
        val big = CalcEngine.format(CalcEngine.evaluate("10000000000000×15"))
        assertEquals("1.5E+14", big)
        assertEquals("1.5E+14", calc("$big×1"))
    }

    @Test fun power() {
        assertEquals("512", calc("2^3^2"))
        assertEquals("-4", calc("-2^2"))
    }

    @Test fun trigInDegrees() {
        assertEquals("0.5", calc("sin(30)"))
        assertEquals("0", calc("sin(180)"))
        assertEquals("0", calc("cos(90)"))
        assertEquals("45", calc("atan(1)"))
    }

    @Test fun trigInRadians() {
        assertEquals("1", calc("sin(π÷2)", AngleMode.RAD))
    }

    @Test fun logsAndRoots() {
        assertEquals("3", calc("log(1000)"))
        assertEquals("1", calc("ln(e)"))
        assertEquals("4", calc("sqrt(16)"))
        assertEquals("3", calc("√9"))
    }

    @Test fun factorialAndConstants() {
        assertEquals("120", calc("5!"))
        assertEquals(2 * Math.PI, CalcEngine.evaluate("2π"), 1e-9)
    }

    @Test fun implicitMultiplication() {
        assertEquals("6", calc("2(3)"))
    }

    @Test fun autoClosesParentheses() {
        assertEquals("0.5", calc("sin(30"))
    }

    @Test fun errors() {
        assertThrows(CalcException::class.java) { calc("5÷0") }
        assertThrows(CalcException::class.java) { calc("√(−4)") }
        assertThrows(CalcException::class.java) { calc("2+") }
        assertThrows(CalcException::class.java) { calc("") }
        assertThrows(CalcException::class.java) { calc("tan(90)") }
    }
}
