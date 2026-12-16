package com.project.finapp.data.local

import androidx.room.TypeConverter
import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.TxType

class Converters {
    @TypeConverter
    fun typeToString(v: TxType) = v.name
    @TypeConverter
    fun stringToType(v: String) = TxType.valueOf(v)
    @TypeConverter
    fun freqToString(v: Frequency) = v.name
    @TypeConverter
    fun stringToFreq(v: String) = Frequency.valueOf(v)
}