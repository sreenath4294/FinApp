package com.project.finapp.data.local

import androidx.room.TypeConverter
import com.project.finapp.data.model.Frequency

class Converters {
    @TypeConverter fun freqToString(v: Frequency) = v.name
    @TypeConverter fun stringToFreq(v: String) = Frequency.valueOf(v)
}