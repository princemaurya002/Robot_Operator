package com.princemaurya.robotoperator.data

import androidx.room.TypeConverter
import com.google.firebase.crashlytics.buildtools.reloc.com.google.common.reflect.TypeToken
import com.google.gson.Gson

class Converters {
    private val gson = Gson()

    @TypeConverter
    fun fromPointsList(points: List<FloatArray>): String {
        return gson.toJson(points)
    }

    @TypeConverter
    fun toPointsList(pointsJson: String): List<FloatArray> {
        val type = object : TypeToken<List<FloatArray>>() {}.type
        return gson.fromJson(pointsJson, type)
    }
}
