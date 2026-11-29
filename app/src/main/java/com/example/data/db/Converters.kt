package com.example.data.db

import androidx.room.TypeConverter
import com.example.data.model.QuotaType
import com.example.data.model.VisibilityState

class Converters {
    @TypeConverter
    fun fromVisibilityState(value: VisibilityState): String = value.name

    @TypeConverter
    fun toVisibilityState(value: String): VisibilityState = try {
        if (value == "HIDDEN") VisibilityState.HIDDEN else VisibilityState.SHOW
    } catch (_: Exception) {
        VisibilityState.HIDDEN
    }

    @TypeConverter
    fun fromQuotaType(value: QuotaType): String = value.name

    @TypeConverter
    fun toQuotaType(value: String): QuotaType = try {
        QuotaType.valueOf(value)
    } catch (_: Exception) {
        QuotaType.ROLLING_WINDOW
    }
}
