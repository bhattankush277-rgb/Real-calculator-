package com.example.data

import kotlinx.coroutines.flow.Flow

class CalculatorRepository(private val dao: CalculationDao) {
    val history: Flow<List<CalculationRecord>> = dao.observeAll()

    suspend fun saveCalculation(
        expression: String,
        resultFormatted: String,
        resultRaw: String,
        isScientific: Boolean,
        angleUnit: String,
    ) {
        dao.insert(
            CalculationRecord(
                expression = expression,
                resultFormatted = resultFormatted,
                resultRaw = resultRaw,
                timestampMillis = System.currentTimeMillis(),
                isScientific = isScientific,
                angleUnit = angleUnit,
            )
        )
    }

    suspend fun deleteRecord(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
