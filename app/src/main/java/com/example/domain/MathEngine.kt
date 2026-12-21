package com.example.domain

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.E
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class AngleUnit {
    DEG,
    RAD,
}

enum class MathErrorType {
    DIVIDE_BY_ZERO,
    NEGATIVE_SQRT,
    INVALID_DOMAIN,
    INVALID_FACTORIAL,
    OVERFLOW,
    SYNTAX_ERROR,
}

sealed interface CalculationResult {
    data class Success(
        val value: BigDecimal,
        val formatted: String,
        val rawPlain: String,
    ) : CalculationResult

    data class Error(val type: MathErrorType) : CalculationResult
}

private class EvalException(val errorType: MathErrorType) : RuntimeException()

/**
 * High-precision recursive-descent expression parser and evaluator.
 *
 * Uses [MathContext.DECIMAL128] (34 significant decimal digits) for exact arithmetic
 * operations (+, -, ×, ÷, %, integer powers, BigDecimal sqrt, BigInteger factorial)
 * and carefully guarded IEEE-754 math with DEG special-angle snapping for transcendental
 * functions (sin, cos, tan, asin, acos, atan, ln, log).
 */
object MathEngine {

    private val MC = MathContext(34, RoundingMode.HALF_UP)
    private val DISPLAY_MC = MathContext(15, RoundingMode.HALF_UP)
    private val HUNDRED = BigDecimal(100)
    private val TWO = BigDecimal(2)
    private val PI_DECIMAL = BigDecimal("3.141592653589793238462643383279503")
    private val E_DECIMAL = BigDecimal("2.718281828459045235360287471352662")
    private val MAX_SCI_THRESHOLD = BigDecimal("1E15")
    private val MIN_SCI_THRESHOLD = BigDecimal("1E-10")
    private const val MAX_FACTORIAL = 1000
    private const val MAX_EXPONENT = 10_000

    fun evaluate(
        expression: String,
        angleUnit: AngleUnit = AngleUnit.DEG,
        autoCloseParentheses: Boolean = true,
    ): CalculationResult {
        val cleaned = normalizeExpression(expression, autoCloseParentheses)
        if (cleaned.isEmpty()) return CalculationResult.Error(MathErrorType.SYNTAX_ERROR)

        return try {
            val tokens = tokenize(cleaned)
            if (tokens.isEmpty()) return CalculationResult.Error(MathErrorType.SYNTAX_ERROR)
            val parser = Parser(tokens, angleUnit)
            val result = parser.parse()
            val formatted = formatForDisplay(result)
            val rawPlain = formatRawPlain(result)
            CalculationResult.Success(
                value = result,
                formatted = formatted,
                rawPlain = rawPlain,
            )
        } catch (e: EvalException) {
            CalculationResult.Error(e.errorType)
        } catch (_: ArithmeticException) {
            CalculationResult.Error(MathErrorType.OVERFLOW)
        } catch (_: NumberFormatException) {
            CalculationResult.Error(MathErrorType.SYNTAX_ERROR)
        }
    }

    /**
     * Returns true if the expression contains at least one operator, function, or constant
     * worth showing a live preview for (avoids repeating a plain literal like "42" -> "42").
     */
    fun shouldShowLiveResult(expression: String): Boolean {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return false
        val stripped = trimmed.replace(",", "")
        // Plain number (optionally negative or decimal) needs no redundant preview
        return !Regex("^[+-]?\\d*\\.?\\d+$").matches(stripped)
    }

    fun formatForDisplay(rawValue: BigDecimal): String {
        val normalized = cleanNearZero(rawValue).stripTrailingZeros()
        if (normalized.compareTo(BigDecimal.ZERO) == 0) return "0"

        val rounded = roundForDisplay(normalized)
        val clean = if (rounded.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else rounded
        if (clean.compareTo(BigDecimal.ZERO) == 0) return "0"

        val absVal = clean.abs()
        return if (absVal >= MAX_SCI_THRESHOLD || absVal < MIN_SCI_THRESHOLD) {
            formatScientific(clean)
        } else {
            val plain = clean.toPlainString()
            addGroupingSeparators(plain)
        }
    }

    fun formatRawPlain(rawValue: BigDecimal): String {
        val normalized = cleanNearZero(rawValue).stripTrailingZeros()
        if (normalized.compareTo(BigDecimal.ZERO) == 0) return "0"
        val rounded = roundForDisplay(normalized)
        if (rounded.compareTo(BigDecimal.ZERO) == 0) return "0"
        val absVal = rounded.abs()
        return if (absVal >= MAX_SCI_THRESHOLD || absVal < MIN_SCI_THRESHOLD) {
            formatScientific(rounded)
        } else {
            rounded.toPlainString()
        }
    }

    fun formatExpressionDisplay(expression: String): String {
        // Insert grouping commas inside plain numeric tokens for easy scanning of large numbers
        val sb = StringBuilder()
        var i = 0
        while (i < expression.length) {
            val ch = expression[i]
            if (ch.isDigit()) {
                val start = i
                while (i < expression.length && (expression[i].isDigit() || expression[i] == '.')) {
                    i++
                }
                val numToken = expression.substring(start, i)
                // Don't group exponents like 1E10
                val prevChar = if (start > 0) expression[start - 1] else null
                if (prevChar == 'E' || prevChar == 'e') {
                    sb.append(numToken)
                } else {
                    sb.append(addGroupingSeparators(numToken))
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    private fun roundForDisplay(value: BigDecimal): BigDecimal {
        val rounded = value.round(DISPLAY_MC).stripTrailingZeros()
        // Snap values within 1e-12 of an integer (clears trig/log floating dust like 0.49999999999999994)
        val nearestInt = rounded.setScale(0, RoundingMode.HALF_UP)
        val diff = rounded.subtract(nearestInt).abs()
        val tolerance = BigDecimal("1E-12").multiply(
            BigDecimal.ONE.max(nearestInt.abs())
        )
        return if (diff <= tolerance && diff > BigDecimal.ZERO && nearestInt.abs() < MAX_SCI_THRESHOLD) {
            nearestInt.stripTrailingZeros()
        } else {
            rounded
        }
    }

    private fun cleanNearZero(value: BigDecimal): BigDecimal {
        return if (value.abs() < BigDecimal("1E-28")) BigDecimal.ZERO else value
    }

    private fun formatScientific(value: BigDecimal): String {
        val rounded = value.round(MathContext(10, RoundingMode.HALF_UP)).stripTrailingZeros()
        val sign = if (rounded.signum() < 0) "-" else ""
        val absVal = rounded.abs()
        val exponent = absVal.precision() - absVal.scale() - 1
        val mantissa = absVal.movePointLeft(exponent).stripTrailingZeros().toPlainString()
        val expSign = if (exponent >= 0) "+" else ""
        return "${sign}${mantissa}×10^${expSign}$exponent"
    }

    private fun addGroupingSeparators(plainNumber: String): String {
        val isNegative = plainNumber.startsWith("-")
        val body = if (isNegative) plainNumber.substring(1) else plainNumber
        val parts = body.split('.')
        val intPart = parts[0]
        val grouped = buildString {
            for (idx in intPart.indices) {
                if (idx > 0 && (intPart.length - idx) % 3 == 0) {
                    append(',')
                }
                append(intPart[idx])
            }
        }
        return buildString {
            if (isNegative) append('-')
            append(grouped)
            if (parts.size > 1) {
                append('.')
                append(parts[1])
            }
        }
    }

    private fun normalizeExpression(input: String, autoCloseParentheses: Boolean): String {
        var expr = input
            .replace(",", "")
            .replace(" ", "")
            .replace("×", "*")
            .replace("·", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("–", "-")
            .replace("²", "^2")
            .replace("³", "^3")
            .replace("asin(", "asin(")
            .replace("sin⁻¹(", "asin(")
            .replace("cos⁻¹(", "acos(")
            .replace("tan⁻¹(", "atan(")
            .replace("E+", "E")

        // Support replacing scientific display notation if recalled from history
        expr = expr.replace("*10^+", "*10^")

        if (autoCloseParentheses) {
            val openCount = expr.count { it == '(' }
            val closeCount = expr.count { it == ')' }
            if (openCount > closeCount) {
                expr += ")".repeat(openCount - closeCount)
            }
        }
        return expr
    }

    private sealed interface Token {
        data class Number(val value: BigDecimal) : Token
        data class Constant(val name: String) : Token // pi, e
        data class Function(val name: String) : Token // sin, cos, tan, asin, acos, atan, ln, log, sqrt, abs
        data class Operator(val symbol: Char) : Token // + - * / ^
        data object Percent : Token
        data object Factorial : Token
        data object LParen : Token
        data object RParen : Token
    }

    private fun tokenize(expr: String): List<Token> {
        val raw = mutableListOf<Token>()
        var i = 0
        while (i < expr.length) {
            val ch = expr[i]
            when {
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var seenDot = false
                    while (i < expr.length && (expr[i].isDigit() || (expr[i] == '.' && !seenDot))) {
                        if (expr[i] == '.') seenDot = true
                        i++
                    }
                    // Handle scientific notation literal e.g. 1.2E-5 or 1.2E+5
                    if (i < expr.length && expr[i] == 'E') {
                        val nextIdx = i + 1
                        val hasSign = nextIdx < expr.length && (expr[nextIdx] == '+' || expr[nextIdx] == '-')
                        val digitStart = if (hasSign) nextIdx + 1 else nextIdx
                        if (digitStart < expr.length && expr[digitStart].isDigit()) {
                            i = digitStart
                            while (i < expr.length && expr[i].isDigit()) i++
                        }
                    }
                    val numStr = expr.substring(start, i)
                    if (numStr == "." || numStr.isEmpty()) throw EvalException(MathErrorType.SYNTAX_ERROR)
                    raw.add(Token.Number(BigDecimal(numStr, MC)))
                }

                ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '^' -> {
                    raw.add(Token.Operator(ch))
                    i++
                }

                ch == '%' -> {
                    raw.add(Token.Percent)
                    i++
                }

                ch == '!' -> {
                    raw.add(Token.Factorial)
                    i++
                }

                ch == '(' -> {
                    raw.add(Token.LParen)
                    i++
                }

                ch == ')' -> {
                    raw.add(Token.RParen)
                    i++
                }

                ch == 'π' -> {
                    raw.add(Token.Constant("pi"))
                    i++
                }

                ch == '√' -> {
                    raw.add(Token.Function("sqrt"))
                    i++
                }

                ch == 'e' -> {
                    raw.add(Token.Constant("e"))
                    i++
                }

                ch.isLetter() -> {
                    val start = i
                    while (i < expr.length && expr[i].isLetter()) i++
                    val word = expr.substring(start, i).lowercase()
                    when (word) {
                        "pi" -> raw.add(Token.Constant("pi"))
                        "e" -> raw.add(Token.Constant("e"))
                        "sin", "cos", "tan", "asin", "acos", "atan", "ln", "log", "sqrt", "abs" -> {
                            raw.add(Token.Function(word))
                        }
                        else -> throw EvalException(MathErrorType.SYNTAX_ERROR)
                    }
                }

                else -> throw EvalException(MathErrorType.SYNTAX_ERROR)
            }
        }

        // Insert implicit multiplication tokens where natural (e.g. 2π, 2(3), (2)(3), 3sin(30), 3√9)
        val result = mutableListOf<Token>()
        for (idx in raw.indices) {
            val current = raw[idx]
            if (idx > 0) {
                val prev = raw[idx - 1]
                if (needsImplicitMultiply(prev, current)) {
                    result.add(Token.Operator('*'))
                }
            }
            result.add(current)
        }
        return result
    }

    private fun needsImplicitMultiply(prev: Token, next: Token): Boolean {
        val prevIsValue = prev is Token.Number ||
            prev is Token.Constant ||
            prev is Token.RParen ||
            prev is Token.Percent ||
            prev is Token.Factorial

        val nextStartsValue = next is Token.Number ||
            next is Token.Constant ||
            next is Token.Function ||
            next is Token.LParen

        return prevIsValue && nextStartsValue
    }

    private class Parser(
        private val tokens: List<Token>,
        private val angleUnit: AngleUnit,
    ) {
        private var pos = 0

        fun parse(): BigDecimal {
            val value = parseExpression()
            if (pos != tokens.size) throw EvalException(MathErrorType.SYNTAX_ERROR)
            return value
        }

        private fun peek(): Token? = if (pos < tokens.size) tokens[pos] else null
        private fun consume(): Token = tokens[pos++]

        private data class TermResult(val value: BigDecimal, val isPercent: Boolean)

        // Expression := Term ( ('+' | '-') Term )*
        private fun parseExpression(): BigDecimal {
            var left = parseTerm().value
            while (true) {
                val token = peek()
                if (token is Token.Operator && (token.symbol == '+' || token.symbol == '-')) {
                    consume()
                    val right = parseTerm()
                    val rhs = if (right.isPercent) {
                        // Calculator semantics: 200 + 10% => 200 + (200 * 0.10)
                        left.multiply(right.value, MC)
                    } else {
                        right.value
                    }
                    left = if (token.symbol == '+') {
                        left.add(rhs, MC)
                    } else {
                        left.subtract(rhs, MC)
                    }
                } else {
                    break
                }
            }
            return left
        }

        // Term := Unary ( ('*' | '/') Unary )*
        private fun parseTerm(): TermResult {
            var left = parsePower()
            var isTopLevelPercent = left.isPercent
            var hasMulDiv = false
            while (true) {
                val token = peek()
                if (token is Token.Operator && (token.symbol == '*' || token.symbol == '/')) {
                    consume()
                    hasMulDiv = true
                    val right = parsePower()
                    left = TermResult(
                        value = if (token.symbol == '*') {
                            left.value.multiply(right.value, MC)
                        } else {
                            if (right.value.compareTo(BigDecimal.ZERO) == 0) {
                                throw EvalException(MathErrorType.DIVIDE_BY_ZERO)
                            }
                            left.value.divide(right.value, MC)
                        },
                        isPercent = false,
                    )
                } else {
                    break
                }
            }
            return if (hasMulDiv) TermResult(left.value, false) else TermResult(left.value, isTopLevelPercent)
        }

        // Power := Unary ('^' Power)?  (right-associative: 2^3^2 = 2^(3^2))
        private fun parsePower(): TermResult {
            val base = parseUnary()
            val token = peek()
            return if (token is Token.Operator && token.symbol == '^') {
                consume()
                val exp = parsePower()
                TermResult(pow(base.value, exp.value), false)
            } else {
                base
            }
        }

        // Unary := ('+' | '-') Unary | Postfix
        private fun parseUnary(): TermResult {
            val token = peek()
            return when {
                token is Token.Operator && token.symbol == '+' -> {
                    consume()
                    parseUnary()
                }
                token is Token.Operator && token.symbol == '-' -> {
                    consume()
                    // Special case: -x^y parses as -(x^y) just like standard mathematics
                    val operand = parsePower()
                    TermResult(operand.value.negate(), operand.isPercent)
                }
                else -> parsePostfix()
            }
        }

        // Postfix := Primary ('%' | '!')*
        private fun parsePostfix(): TermResult {
            var current = parsePrimary()
            var markedPercent = false
            while (true) {
                when (peek()) {
                    is Token.Percent -> {
                        consume()
                        current = current.divide(HUNDRED, MC)
                        markedPercent = true
                    }
                    is Token.Factorial -> {
                        consume()
                        current = factorial(current)
                        markedPercent = false
                    }
                    else -> break
                }
            }
            return TermResult(current, markedPercent)
        }

        // Primary := Number | Constant | Function Primary/Paren | '(' Expression ')'
        private fun parsePrimary(): BigDecimal {
            val token = peek() ?: throw EvalException(MathErrorType.SYNTAX_ERROR)
            return when (token) {
                is Token.Number -> {
                    consume()
                    token.value
                }
                is Token.Constant -> {
                    consume()
                    when (token.name) {
                        "pi" -> PI_DECIMAL
                        "e" -> E_DECIMAL
                        else -> throw EvalException(MathErrorType.SYNTAX_ERROR)
                    }
                }
                is Token.LParen -> {
                    consume()
                    val inner = parseExpression()
                    val next = peek()
                    if (next is Token.RParen) {
                        consume()
                    } else {
                        throw EvalException(MathErrorType.SYNTAX_ERROR)
                    }
                    inner
                }
                is Token.Function -> {
                    consume()
                    val arg = if (peek() is Token.LParen) {
                        consume()
                        val inner = parseExpression()
                        if (peek() is Token.RParen) consume() else throw EvalException(MathErrorType.SYNTAX_ERROR)
                        inner
                    } else {
                        parseUnary().value
                    }
                    applyFunction(token.name, arg)
                }
                else -> throw EvalException(MathErrorType.SYNTAX_ERROR)
            }
        }

        private fun applyFunction(name: String, arg: BigDecimal): BigDecimal {
            return when (name) {
                "sqrt" -> bigDecimalSqrt(arg)
                "abs" -> arg.abs()
                "ln" -> {
                    if (arg <= BigDecimal.ZERO) throw EvalException(MathErrorType.INVALID_DOMAIN)
                    val d = arg.toDouble()
                    if (!d.isFinite() || d <= 0.0) throw EvalException(MathErrorType.INVALID_DOMAIN)
                    BigDecimal.valueOf(ln(d)).round(MC)
                }
                "log" -> {
                    if (arg <= BigDecimal.ZERO) throw EvalException(MathErrorType.INVALID_DOMAIN)
                    val d = arg.toDouble()
                    if (!d.isFinite() || d <= 0.0) throw EvalException(MathErrorType.INVALID_DOMAIN)
                    BigDecimal.valueOf(log10(d)).round(MC)
                }
                "sin" -> evalSin(arg)
                "cos" -> evalCos(arg)
                "tan" -> evalTan(arg)
                "asin" -> {
                    val d = arg.toDouble()
                    if (d < -1.0 || d > 1.0) throw EvalException(MathErrorType.INVALID_DOMAIN)
                    val rad = asin(d)
                    val out = if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad
                    BigDecimal.valueOf(out).round(MC)
                }
                "acos" -> {
                    val d = arg.toDouble()
                    if (d < -1.0 || d > 1.0) throw EvalException(MathErrorType.INVALID_DOMAIN)
                    val rad = acos(d)
                    val out = if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad
                    BigDecimal.valueOf(out).round(MC)
                }
                "atan" -> {
                    val d = arg.toDouble()
                    val rad = atan(d)
                    val out = if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad
                    BigDecimal.valueOf(out).round(MC)
                }
                else -> throw EvalException(MathErrorType.SYNTAX_ERROR)
            }
        }

        private fun evalSin(arg: BigDecimal): BigDecimal {
            val d = arg.toDouble()
            if (!d.isFinite()) throw EvalException(MathErrorType.OVERFLOW)
            if (angleUnit == AngleUnit.DEG) {
                val mod = ((d % 360.0) + 360.0) % 360.0
                if (abs(mod - 0.0) < 1e-12 || abs(mod - 180.0) < 1e-12 || abs(mod - 360.0) < 1e-12) {
                    return BigDecimal.ZERO
                }
                if (abs(mod - 30.0) < 1e-12 || abs(mod - 150.0) < 1e-12) {
                    return BigDecimal("0.5")
                }
                if (abs(mod - 210.0) < 1e-12 || abs(mod - 330.0) < 1e-12) {
                    return BigDecimal("-0.5")
                }
                if (abs(mod - 90.0) < 1e-12) return BigDecimal.ONE
                if (abs(mod - 270.0) < 1e-12) return BigDecimal.ONE.negate()
                return BigDecimal.valueOf(sin(Math.toRadians(mod))).round(MC)
            }
            return BigDecimal.valueOf(sin(d)).round(MC)
        }

        private fun evalCos(arg: BigDecimal): BigDecimal {
            val d = arg.toDouble()
            if (!d.isFinite()) throw EvalException(MathErrorType.OVERFLOW)
            if (angleUnit == AngleUnit.DEG) {
                val mod = ((d % 360.0) + 360.0) % 360.0
                if (abs(mod - 90.0) < 1e-12 || abs(mod - 270.0) < 1e-12) {
                    return BigDecimal.ZERO
                }
                if (abs(mod - 60.0) < 1e-12 || abs(mod - 300.0) < 1e-12) {
                    return BigDecimal("0.5")
                }
                if (abs(mod - 120.0) < 1e-12 || abs(mod - 240.0) < 1e-12) {
                    return BigDecimal("-0.5")
                }
                if (abs(mod - 0.0) < 1e-12 || abs(mod - 360.0) < 1e-12) return BigDecimal.ONE
                if (abs(mod - 180.0) < 1e-12) return BigDecimal.ONE.negate()
                return BigDecimal.valueOf(cos(Math.toRadians(mod))).round(MC)
            }
            return BigDecimal.valueOf(cos(d)).round(MC)
        }

        private fun evalTan(arg: BigDecimal): BigDecimal {
            val d = arg.toDouble()
            if (!d.isFinite()) throw EvalException(MathErrorType.OVERFLOW)
            if (angleUnit == AngleUnit.DEG) {
                val mod = ((d % 360.0) + 360.0) % 360.0
                if (abs(mod - 90.0) < 1e-12 || abs(mod - 270.0) < 1e-12) {
                    throw EvalException(MathErrorType.INVALID_DOMAIN)
                }
                if (abs(mod - 0.0) < 1e-12 || abs(mod - 180.0) < 1e-12 || abs(mod - 360.0) < 1e-12) {
                    return BigDecimal.ZERO
                }
                if (abs(mod - 45.0) < 1e-12 || abs(mod - 225.0) < 1e-12) return BigDecimal.ONE
                if (abs(mod - 135.0) < 1e-12 || abs(mod - 315.0) < 1e-12) return BigDecimal.ONE.negate()
                return BigDecimal.valueOf(tan(Math.toRadians(mod))).round(MC)
            }
            val cosVal = cos(d)
            if (abs(cosVal) < 1e-14) throw EvalException(MathErrorType.INVALID_DOMAIN)
            return BigDecimal.valueOf(tan(d)).round(MC)
        }
    }

    private fun bigDecimalSqrt(value: BigDecimal): BigDecimal {
        if (value.signum() < 0) throw EvalException(MathErrorType.NEGATIVE_SQRT)
        if (value.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO

        // Fast exact-precision Newton-Raphson (works on API 24+, since BigDecimal.sqrt is API 33+)
        val asDouble = value.toDouble()
        var guess: BigDecimal = if (asDouble.isFinite() && asDouble > 0.0) {
            BigDecimal.valueOf(sqrt(asDouble))
        } else {
            val exp = (value.precision() - value.scale() - 1) / 2
            BigDecimal.ONE.movePointRight(exp)
        }
        val workMc = MathContext(40, RoundingMode.HALF_UP)
        repeat(16) {
            val next = guess.add(value.divide(guess, workMc), workMc).divide(TWO, workMc)
            if (next.compareTo(guess) == 0) {
                return next.round(MC)
            }
            guess = next
        }
        return guess.round(MC)
    }

    private fun pow(base: BigDecimal, exponent: BigDecimal): BigDecimal {
        if (base.compareTo(BigDecimal.ZERO) == 0 && exponent.signum() < 0) {
            throw EvalException(MathErrorType.DIVIDE_BY_ZERO)
        }
        if (base.compareTo(BigDecimal.ZERO) == 0 && exponent.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ONE
        }
        val strippedExp = exponent.stripTrailingZeros()
        if (strippedExp.scale() <= 0) {
            // Exact integer exponent using BigDecimal.pow
            val intExp = try {
                strippedExp.intValueExact()
            } catch (_: ArithmeticException) {
                throw EvalException(MathErrorType.OVERFLOW)
            }
            if (abs(intExp) > MAX_EXPONENT) throw EvalException(MathErrorType.OVERFLOW)
            return if (intExp >= 0) {
                base.pow(intExp, MC)
            } else {
                val denom = base.pow(-intExp, MC)
                if (denom.compareTo(BigDecimal.ZERO) == 0) throw EvalException(MathErrorType.DIVIDE_BY_ZERO)
                BigDecimal.ONE.divide(denom, MC)
            }
        }
        // Fractional exponent
        val b = base.toDouble()
        val e = exponent.toDouble()
        if (b < 0.0) throw EvalException(MathErrorType.INVALID_DOMAIN)
        val res = b.pow(e)
        if (!res.isFinite()) throw EvalException(MathErrorType.OVERFLOW)
        return BigDecimal.valueOf(res).round(MC)
    }

    private fun factorial(value: BigDecimal): BigDecimal {
        val stripped = value.stripTrailingZeros()
        if (stripped.signum() < 0 || stripped.scale() > 0) {
            throw EvalException(MathErrorType.INVALID_FACTORIAL)
        }
        val n = try {
            stripped.intValueExact()
        } catch (_: ArithmeticException) {
            throw EvalException(MathErrorType.OVERFLOW)
        }
        if (n > MAX_FACTORIAL) throw EvalException(MathErrorType.OVERFLOW)
        var acc = BigInteger.ONE
        for (i in 2..n) {
            acc = acc.multiply(BigInteger.valueOf(i.toLong()))
        }
        return BigDecimal(acc, MC)
    }
}
