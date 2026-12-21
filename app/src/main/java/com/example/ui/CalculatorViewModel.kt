package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalculationRecord
import com.example.data.CalculatorDatabase
import com.example.data.CalculatorRepository
import com.example.data.PreferencesStore
import com.example.data.ThemeMode
import com.example.domain.AngleUnit
import com.example.domain.CalculationResult
import com.example.domain.MathEngine
import com.example.domain.MathErrorType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CalculatorUiState(
    val expression: String = "",
    val formattedExpression: String = "",
    val liveResult: String = "",
    val liveResultRaw: String = "",
    val errorType: MathErrorType? = null,
    val isEvaluated: Boolean = false,
    val lastExpressionHeader: String = "",
    val isScientificMode: Boolean = false,
    val isInverseMode: Boolean = false,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val historySearchQuery: String = "",
)

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesStore(application)
    private val repository = CalculatorRepository(
        CalculatorDatabase.getInstance(application).calculationDao()
    )

    private val _uiState = MutableStateFlow(
        CalculatorUiState(
            isScientificMode = prefs.isScientificMode(),
            angleUnit = prefs.getAngleUnit(),
            themeMode = prefs.getThemeMode(),
        )
    )
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")

    val historyRecords: StateFlow<List<CalculationRecord>> = repository.history
        .combine(_searchQuery) { records, query ->
            val trimmed = query.trim()
            if (trimmed.isEmpty()) {
                records
            } else {
                records.filter {
                    it.expression.contains(trimmed, ignoreCase = true) ||
                        it.resultFormatted.contains(trimmed, ignoreCase = true) ||
                        it.resultRaw.contains(trimmed, ignoreCase = true)
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val functionTokens = listOf(
        "asin(", "acos(", "atan(", "sqrt(", "abs(",
        "sin(", "cos(", "tan(", "log(", "ln(",
    )

    fun onDigit(digit: String) {
        _uiState.update { state ->
            val base = if (state.isEvaluated || state.errorType != null) "" else state.expression
            val updated = base + digit
            recalculate(state.copy(expression = updated, isEvaluated = false, errorType = null))
        }
    }

    fun onDecimal() {
        _uiState.update { state ->
            val base = if (state.isEvaluated || state.errorType != null) "" else state.expression
            val currentSegment = extractTrailingNumberSegment(base)
            if (currentSegment.contains('.')) return@update state

            val lastChar = base.lastOrNull()
            val needsZeroPrefix = lastChar == null || lastChar in listOf('+', '−', '×', '÷', '^', '(')
            val prefix = if (needsZeroPrefix) "0." else "."
            val updated = base + prefix
            recalculate(state.copy(expression = updated, isEvaluated = false, errorType = null))
        }
    }

    fun onOperator(op: String) {
        _uiState.update { state ->
            if (state.errorType != null && state.expression.isEmpty()) return@update state
            val base = if (state.isEvaluated && state.liveResultRaw.isNotEmpty() && state.errorType == null) {
                state.liveResultRaw
            } else {
                state.expression
            }

            if (base.isEmpty()) {
                return@update if (op == "−") {
                    recalculate(state.copy(expression = "−", isEvaluated = false, errorType = null))
                } else {
                    state
                }
            }

            val operators = setOf('+', '−', '×', '÷', '^')
            val lastChar = base.last()
            val updated = when {
                lastChar == '(' && op == "−" -> base + "−"
                lastChar == '(' -> base
                lastChar in operators -> {
                    // Allow negative exponent or negative factor after ×/÷/^
                    if (op == "−" && lastChar in setOf('×', '÷', '^')) {
                        base + "−"
                    } else {
                        // Replace trailing operator(s)
                        val trimmed = base.trimEnd { it in operators }
                        if (trimmed.isEmpty() && op != "−") return@update state
                        trimmed + op
                    }
                }
                else -> base + op
            }
            recalculate(state.copy(expression = updated, isEvaluated = false, errorType = null))
        }
    }

    fun onPercent() {
        _uiState.update { state ->
            val base = if (state.isEvaluated && state.liveResultRaw.isNotEmpty() && state.errorType == null) {
                state.liveResultRaw
            } else {
                state.expression
            }
            if (base.isEmpty()) return@update state
            val last = base.last()
            if (last in listOf('+', '−', '×', '÷', '^', '(')) return@update state
            val updated = "$base%"
            recalculate(state.copy(expression = updated, isEvaluated = false, errorType = null))
        }
    }

    fun onSquareRoot() {
        _uiState.update { state ->
            val base = if (state.isEvaluated) "" else state.expression
            val updated = base + "√("
            recalculate(state.copy(expression = updated, isEvaluated = false, errorType = null))
        }
    }

    fun onSquare() {
        appendPower("²")
    }

    fun onCube() {
        appendPower("³")
    }

    fun onPower() {
        onOperator("^")
    }

    private fun appendPower(suffix: String) {
        _uiState.update { state ->
            val base = if (state.isEvaluated && state.liveResultRaw.isNotEmpty() && state.errorType == null) {
                wrapIfNegative(state.liveResultRaw)
            } else {
                state.expression
            }
            if (base.isEmpty()) return@update state
            val last = base.last()
            if (last in listOf('+', '−', '×', '÷', '^', '(')) return@update state
            val updated = base + suffix
            recalculate(state.copy(expression = updated, isEvaluated = false, errorType = null))
        }
    }

    fun onToggleSign() {
        _uiState.update { state ->
            val expr = if (state.isEvaluated && state.liveResultRaw.isNotEmpty() && state.errorType == null) {
                state.liveResultRaw
            } else {
                state.expression
            }
            if (expr.isEmpty()) {
                return@update recalculate(state.copy(expression = "−", isEvaluated = false, errorType = null))
            }

            // Toggle leading sign if entire expression is a single number
            if (Regex("^[−-]?\\d*\\.?\\d+$").matches(expr)) {
                val toggled = if (expr.startsWith("−") || expr.startsWith("-")) {
                    expr.drop(1)
                } else {
                    "−$expr"
                }
                return@update recalculate(state.copy(expression = toggled, isEvaluated = false, errorType = null))
            }

            // Otherwise wrap or unwrap trailing number in (−x)
            val wrappedRegex = Regex("\\(−(\\d*\\.?\\d+)\\)$")
            val matchWrapped = wrappedRegex.find(expr)
            if (matchWrapped != null) {
                val unwrapped = expr.removeRange(matchWrapped.range) + matchWrapped.groupValues[1]
                return@update recalculate(state.copy(expression = unwrapped, isEvaluated = false, errorType = null))
            }

            val trailingNum = Regex("(\\d*\\.?\\d+)$").find(expr)
            if (trailingNum != null) {
                val updated = expr.removeRange(trailingNum.range) + "(−${trailingNum.value})"
                return@update recalculate(state.copy(expression = updated, isEvaluated = false, errorType = null))
            }

            state
        }
    }

    fun onOpenParen() {
        _uiState.update { state ->
            val base = if (state.isEvaluated) "" else state.expression
            recalculate(state.copy(expression = "$base(", isEvaluated = false, errorType = null))
        }
    }

    fun onCloseParen() {
        _uiState.update { state ->
            if (state.isEvaluated || state.expression.isEmpty()) return@update state
            val openCount = state.expression.count { it == '(' }
            val closeCount = state.expression.count { it == ')' }
            if (openCount <= closeCount) return@update state
            recalculate(state.copy(expression = "${state.expression})", isEvaluated = false, errorType = null))
        }
    }

    fun onFunction(name: String) {
        _uiState.update { state ->
            val base = if (state.isEvaluated) "" else state.expression
            val token = when {
                name == "sin" && state.isInverseMode -> "asin("
                name == "cos" && state.isInverseMode -> "acos("
                name == "tan" && state.isInverseMode -> "atan("
                name == "log" && state.isInverseMode -> "10^("
                name == "ln" && state.isInverseMode -> "e^("
                else -> "$name("
            }
            recalculate(state.copy(expression = base + token, isEvaluated = false, errorType = null))
        }
    }

    fun onConstant(constant: String) {
        _uiState.update { state ->
            val base = if (state.isEvaluated) "" else state.expression
            recalculate(state.copy(expression = base + constant, isEvaluated = false, errorType = null))
        }
    }

    fun onFactorial() {
        _uiState.update { state ->
            val base = if (state.isEvaluated && state.liveResultRaw.isNotEmpty() && state.errorType == null) {
                state.liveResultRaw
            } else {
                state.expression
            }
            if (base.isEmpty()) return@update state
            val last = base.last()
            if (last in listOf('+', '−', '×', '÷', '^', '(')) return@update state
            recalculate(state.copy(expression = "$base!", isEvaluated = false, errorType = null))
        }
    }

    fun onReciprocal() {
        _uiState.update { state ->
            val base = if (state.isEvaluated && state.liveResultRaw.isNotEmpty() && state.errorType == null) {
                state.liveResultRaw
            } else {
                state.expression
            }
            val updated = if (base.isEmpty()) "1÷(" else "1÷($base)"
            recalculate(state.copy(expression = updated, isEvaluated = false, errorType = null))
        }
    }

    fun onClearAll() {
        _uiState.update { state ->
            state.copy(
                expression = "",
                formattedExpression = "",
                liveResult = "",
                liveResultRaw = "",
                errorType = null,
                isEvaluated = false,
                lastExpressionHeader = "",
            )
        }
    }

    fun onDelete() {
        _uiState.update { state ->
            if (state.expression.isEmpty()) {
                return@update state.copy(liveResult = "", liveResultRaw = "", errorType = null)
            }
            if (state.isEvaluated) {
                // Step back into editing mode on the expression
                return@update recalculate(state.copy(isEvaluated = false, errorType = null, lastExpressionHeader = ""))
            }
            val expr = state.expression
            val matchedFn = functionTokens.firstOrNull { expr.endsWith(it) }
            val updated = if (matchedFn != null) {
                expr.dropLast(matchedFn.length)
            } else if (expr.endsWith("√(")) {
                expr.dropLast(2)
            } else {
                expr.dropLast(1)
            }
            recalculate(state.copy(expression = updated, isEvaluated = false, errorType = null))
        }
    }

    fun onEquals() {
        val snapshot = _uiState.value
        val expr = snapshot.expression.trim()
        if (expr.isEmpty()) return

        when (val result = MathEngine.evaluate(expr, snapshot.angleUnit, autoCloseParentheses = true)) {
            is CalculationResult.Success -> {
                val formattedExpr = MathEngine.formatExpressionDisplay(expr)
                // Avoid spamming identical consecutive records if user taps '=' twice
                if (!snapshot.isEvaluated) {
                    viewModelScope.launch {
                        repository.saveCalculation(
                            expression = formattedExpr,
                            resultFormatted = result.formatted,
                            resultRaw = result.rawPlain,
                            isScientific = snapshot.isScientificMode,
                            angleUnit = snapshot.angleUnit.name,
                        )
                    }
                }
                _uiState.update { state ->
                    state.copy(
                        expression = result.rawPlain.replace("-", "−").replace("×10^+", "E").replace("×10^", "E"),
                        formattedExpression = result.formatted,
                        liveResult = result.formatted,
                        liveResultRaw = result.rawPlain,
                        lastExpressionHeader = "$formattedExpr =",
                        errorType = null,
                        isEvaluated = true,
                    )
                }
            }
            is CalculationResult.Error -> {
                _uiState.update { state ->
                    state.copy(
                        errorType = result.type,
                        liveResult = "",
                        liveResultRaw = "",
                        isEvaluated = false,
                    )
                }
            }
        }
    }

    fun onToggleScientificMode() {
        _uiState.update { state ->
            val next = !state.isScientificMode
            prefs.setScientificMode(next)
            state.copy(isScientificMode = next)
        }
    }

    fun onToggleInverseMode() {
        _uiState.update { state -> state.copy(isInverseMode = !state.isInverseMode) }
    }

    fun onToggleAngleUnit() {
        _uiState.update { state ->
            val next = if (state.angleUnit == AngleUnit.DEG) AngleUnit.RAD else AngleUnit.DEG
            prefs.setAngleUnit(next)
            recalculate(state.copy(angleUnit = next))
        }
    }

    fun onToggleTheme(currentlyDark: Boolean) {
        val nextMode = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        prefs.setThemeMode(nextMode)
        _uiState.update { state -> state.copy(themeMode = nextMode) }
    }

    fun onRecallHistory(record: CalculationRecord) {
        _uiState.update { state ->
            val recalled = record.resultRaw.replace("-", "−").replace("×10^+", "E").replace("×10^", "E")
            val nextUnit = AngleUnit.entries.firstOrNull { it.name == record.angleUnit } ?: state.angleUnit
            recalculate(
                state.copy(
                    expression = recalled,
                    lastExpressionHeader = "${record.expression} =",
                    isEvaluated = true,
                    errorType = null,
                    angleUnit = nextUnit,
                )
            )
        }
    }

    fun onRecallHistoryExpression(record: CalculationRecord) {
        _uiState.update { state ->
            val cleanExpr = record.expression.replace(",", "")
            recalculate(
                state.copy(
                    expression = cleanExpr,
                    lastExpressionHeader = "",
                    isEvaluated = false,
                    errorType = null,
                )
            )
        }
    }

    fun onHistorySearchChange(query: String) {
        _searchQuery.value = query
        _uiState.update { it.copy(historySearchQuery = query) }
    }

    fun onDeleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteRecord(id)
        }
    }

    fun onClearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    fun getCopyableText(): String? {
        val state = _uiState.value
        if (state.errorType != null) return null
        return when {
            state.liveResultRaw.isNotEmpty() -> state.liveResultRaw
            state.expression.isNotEmpty() -> {
                val clean = state.expression.replace("−", "-").replace(",", "")
                clean
            }
            else -> null
        }
    }

    private fun recalculate(state: CalculatorUiState): CalculatorUiState {
        val expr = state.expression
        val formattedExpr = if (expr.isEmpty()) "" else MathEngine.formatExpressionDisplay(expr)
        if (expr.isEmpty()) {
            return state.copy(
                formattedExpression = "",
                liveResult = "",
                liveResultRaw = "",
                errorType = null,
            )
        }

        if (!MathEngine.shouldShowLiveResult(expr) && !state.isEvaluated) {
            return state.copy(
                formattedExpression = formattedExpr,
                liveResult = "",
                liveResultRaw = "",
                errorType = null,
            )
        }

        return when (val result = MathEngine.evaluate(expr, state.angleUnit, autoCloseParentheses = true)) {
            is CalculationResult.Success -> state.copy(
                formattedExpression = formattedExpr,
                liveResult = result.formatted,
                liveResultRaw = result.rawPlain,
                errorType = null,
            )
            is CalculationResult.Error -> {
                // Suppress transient syntax errors while user is mid-typing (e.g., "12 +")
                val shouldSurfaceError = result.type == MathErrorType.DIVIDE_BY_ZERO ||
                    result.type == MathErrorType.NEGATIVE_SQRT ||
                    result.type == MathErrorType.INVALID_DOMAIN ||
                    result.type == MathErrorType.INVALID_FACTORIAL ||
                    result.type == MathErrorType.OVERFLOW
                state.copy(
                    formattedExpression = formattedExpr,
                    liveResult = "",
                    liveResultRaw = "",
                    errorType = if (shouldSurfaceError) result.type else null,
                )
            }
        }
    }

    private fun extractTrailingNumberSegment(expr: String): String {
        val sb = StringBuilder()
        for (i in expr.length - 1 downTo 0) {
            val ch = expr[i]
            if (ch.isDigit() || ch == '.') {
                sb.append(ch)
            } else {
                break
            }
        }
        return sb.reverse().toString()
    }

    private fun wrapIfNegative(value: String): String {
        return if (value.startsWith("-") || value.startsWith("−")) {
            "(${value.replace('-', '−')})"
        } else {
            value
        }
    }
}
