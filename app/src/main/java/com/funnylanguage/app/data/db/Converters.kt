package com.funnylanguage.app.data.db

import androidx.room3.ColumnTypeConverter
import kotlinx.serialization.json.Json

/** Danh sách lưu dạng JSON trong một cột. Enum được Room tự lưu theo tên. */
class Converters {
    @ColumnTypeConverter
    fun stringsToJson(value: List<String>): String = Json.encodeToString(value)

    @ColumnTypeConverter
    fun jsonToStrings(value: String): List<String> = Json.decodeFromString(value)

    @ColumnTypeConverter
    fun examplesToJson(value: List<Example>): String = Json.encodeToString(value)

    @ColumnTypeConverter
    fun jsonToExamples(value: String): List<Example> = Json.decodeFromString(value)

    @ColumnTypeConverter
    fun confusablesToJson(value: List<Confusable>): String = Json.encodeToString(value)

    @ColumnTypeConverter
    fun jsonToConfusables(value: String): List<Confusable> = Json.decodeFromString(value)
}
