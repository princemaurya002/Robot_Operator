package com.princemaurya.robotoperator.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "annotations")
data class Annotation(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val type: String,
    // Stores a list of 3D points, e.g., [[x,y,z], [x,y,z], ...]
    val pointsJson: String
)