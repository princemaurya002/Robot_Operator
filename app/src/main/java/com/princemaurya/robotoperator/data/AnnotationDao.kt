package com.princemaurya.robotoperator.data // Use your package name

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AnnotationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnotation(annotation: Annotation)

    @Query("SELECT * FROM annotations ORDER BY id DESC")
    fun getAllAnnotations(): Flow<List<Annotation>>

    @Query("DELETE FROM annotations WHERE id = :id")
    suspend fun deleteAnnotation(id: Int)
}