package com.example

import com.example.domain.AngleUnit
import com.example.domain.CalculationResult
import com.example.domain.MathEngine
import com.example.domain.MathErrorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MathEngineTest {

    private fun expectSuccess(expr: String, unit: AngleUnit = AngleUnit.DEG): String {
        val result = MathEngine.evaluate(expr, unit)
        assertTrue("Expected success for '$expr' but got $result", result is CalculationResult.Success)
        return (result as CalculationResult.Success).rawPlain
    }

    private fun expectFormatted(expr: String, unit: AngleUnit = AngleUnit.DEG): String {
        val result = MathEngine.evaluate(expr, unit)
        assertTrue("Expected success for '$expr' but got $result", result is CalculationResult.Success)
        return (result as CalculationResult.Success).formatted
    }

    private fun expectError(expr: String, expected: MathErrorType, unit: AngleUnit = AngleUnit.DEG) {
        val result = MathEngine.evaluate(expr, unit)
        assertTrue("Expected error for '$expr' but got $result", result is CalculationResult.Error)
        assertEquals(expected, (result as CalculationResult.Error).type)
    }

    @Test
    fun basicArithmetic_isExact() {
        assertEquals("15", expectSuccess("7+8"))
        assertEquals("4", expectSuccess("12−8"))
        assertEquals("56", expectSuccess("7×8"))
        assertEquals("3.5", expectSuccess("7÷2"))
        // Classic IEEE-754 floating point pitfall check:
        assertEquals("0.3", expectSuccess("0.1+0.2"))
        assertEquals("0.1", expectSuccess("0.3−0.2"))
        // Operator precedence check:
        assertEquals("14", expectSuccess("2+3×4"))
        assertEquals("20", expectSuccess("(2+3)×4"))
    }

    @Test
    fun percentages_followRealCalculatorSemantics() {
        assertEquals("0.5", expectSuccess("50%"))
        assertEquals("220", expectSuccess("200+10%"))
        assertEquals("170", expectSuccess("200−15%"))
        assertEquals("20", expectSuccess("200×10%"))
        assertEquals("400", expectSuccess("100÷25%"))
    }

    @Test
    fun powersRootsAndDecimals_areAccurate() {
        assertEquals("81", expectSuccess("9²"))
        assertEquals("27", expectSuccess("3³"))
        assertEquals("1024", expectSuccess("2^10"))
        assertEquals("512", expectSuccess("2^3^2")) // right-associative
        assertEquals("12", expectSuccess("√(144)"))
        assertEquals("5", expectSuccess("√(9+16)"))
        assertEquals("3", expectSuccess("9^0.5"))
        assertEquals("-25", expectSuccess("−5²"))
        assertEquals("25", expectSuccess("(−5)²"))
        assertEquals("0.25", expectSuccess("2^(−2)"))
    }

    @Test
    fun largeNumbers_preservePrecisionAndFormatProperly() {
        assertEquals("1,000,000", expectFormatted("1000×1000"))
        assertEquals("1000000000000", expectSuccess("1000000×1000000"))
        assertEquals("1×10^+18", expectFormatted("1000000000×1000000000"))
        assertEquals("1234567890", expectSuccess("1234567889+1"))
    }

    @Test
    fun implicitMultiplication_worksNaturally() {
        assertEquals("14", expectSuccess("2(3+4)"))
        assertEquals("45", expectSuccess("(2+3)(4+5)"))
        assertEquals("9", expectSuccess("3√(9)"))
    }

    @Test
    fun scientificFunctions_areAccurate() {
        assertEquals("0.5", expectSuccess("sin(30)", AngleUnit.DEG))
        assertEquals("0.5", expectSuccess("cos(60)", AngleUnit.DEG))
        assertEquals("1", expectSuccess("tan(45)", AngleUnit.DEG))
        assertEquals("0", expectSuccess("sin(180)", AngleUnit.DEG))
        assertEquals("0", expectSuccess("cos(90)", AngleUnit.DEG))
        assertEquals("30", expectSuccess("asin(0.5)", AngleUnit.DEG))
        assertEquals("60", expectSuccess("acos(0.5)", AngleUnit.DEG))
        assertEquals("45", expectSuccess("atan(1)", AngleUnit.DEG))
        assertEquals("2", expectSuccess("log(100)"))
        assertEquals("1", expectSuccess("ln(e)"))
        assertEquals("120", expectSuccess("5!"))
        assertEquals("1", expectSuccess("0!"))
        assertEquals("7", expectSuccess("abs(−7)"))
        assertEquals("0", expectSuccess("sin(π)", AngleUnit.RAD))
        assertEquals("-1", expectSuccess("cos(π)", AngleUnit.RAD))
    }

    @Test
    fun invalidCalculations_returnProperErrors() {
        expectError("5÷0", MathErrorType.DIVIDE_BY_ZERO)
        expectError("0^(−1)", MathErrorType.DIVIDE_BY_ZERO)
        expectError("√(−9)", MathErrorType.NEGATIVE_SQRT)
        expectError("tan(90)", MathErrorType.INVALID_DOMAIN, AngleUnit.DEG)
        expectError("ln(0)", MathErrorType.INVALID_DOMAIN)
        expectError("ln(−5)", MathErrorType.INVALID_DOMAIN)
        expectError("log(−1)", MathErrorType.INVALID_DOMAIN)
        expectError("asin(2)", MathErrorType.INVALID_DOMAIN)
        expectError("2.5!", MathErrorType.INVALID_FACTORIAL)
        expectError("(−3)!", MathErrorType.INVALID_FACTORIAL)
    }

    @Test
    fun autoCloseParentheses_handlesLiveInput() {
        assertEquals("0.5", expectSuccess("sin(30", AngleUnit.DEG))
        assertEquals("20", expectSuccess("4×(2+3"))
    }
}
