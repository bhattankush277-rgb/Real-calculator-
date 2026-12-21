package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calculation_history")
data class CalculationRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val expression: String,
    val resultFormatted: String,
    val resultRaw: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isScientific: Boolean = false,
    val angleUnit: String = "DEG",
)
