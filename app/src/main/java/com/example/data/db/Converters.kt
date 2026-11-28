package com.example.data.db

import androidx.room.TypeConverter
import com.example.data.model.CreditSource
import com.example.data.model.CycleStatus
import com.example.data.model.CycleType
import com.example.data.model.QuotaType
import com.example.data.model.VerificationStatus
import com.example.data.model.VisibilityState

class Converters {
    @TypeConverter
    fun fromCycleType(value: CycleType): String = value.name

    @TypeConverter
    fun toCycleType(value: String): CycleType = try {
        CycleType.valueOf(value)
    } catch (e: Exception) {
        CycleType.DAILY
    }

    @TypeConverter
    fun fromVisibilityState(value: VisibilityState): String = value.name

    @TypeConverter
    fun toVisibilityState(value: String): VisibilityState = try {
        VisibilityState.valueOf(value)
    } catch (e: Exception) {
        VisibilityState.SHOW
    }

    @TypeConverter
    fun fromQuotaType(value: QuotaType): String = value.name

    @TypeConverter
    fun toQuotaType(value: String): QuotaType = try {
        QuotaType.valueOf(value)
    } catch (e: Exception) {
        QuotaType.ROLLING_WINDOW
    }

    @TypeConverter
    fun fromCycleStatus(value: CycleStatus): String = value.name

    @TypeConverter
    fun toCycleStatus(value: String): CycleStatus = try {
        CycleStatus.valueOf(value)
    } catch (e: Exception) {
        CycleStatus.ACTIVE
    }

    @TypeConverter
    fun fromCreditSource(value: CreditSource): String = value.name

    @TypeConverter
    fun toCreditSource(value: String): CreditSource = try {
        CreditSource.valueOf(value)
    } catch (e: Exception) {
        CreditSource.INCLUDED
    }

    @TypeConverter
    fun fromVerificationStatus(value: VerificationStatus): String = value.name

    @TypeConverter
    fun toVerificationStatus(value: String): VerificationStatus = try {
        VerificationStatus.valueOf(value)
    } catch (e: Exception) {
        VerificationStatus.VERIFIED
    }
}
