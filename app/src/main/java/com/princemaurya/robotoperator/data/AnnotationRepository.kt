package com.princemaurya.robotoperator.data // Use your package name

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository that handles data operations for annotations.
 * It abstracts the data source (in this case, Room database) from the rest of the app.
 * @Inject tells Hilt to provide an instance of AnnotationDao when creating this repository.
 */
@Singleton // Ensures only one instance of the repository exists.
class AnnotationRepository @Inject constructor(private val annotationDao: AnnotationDao) {

    /**
     * Retrieves all annotations as a Flow. A Flow is a stream of data that
     * automatically emits a new list whenever the database table changes.
     */
    fun getAllAnnotations(): Flow<List<Annotation>> {
        return annotationDao.getAllAnnotations()
    }

    /**
     * A suspend function to insert a new annotation.
     * This can be safely called from a coroutine.
     */
    suspend fun insertAnnotation(annotation: Annotation) {
        annotationDao.insertAnnotation(annotation)
    }

    /**
     * A suspend function to delete an annotation by its ID.
     */
    suspend fun deleteAnnotation(id: Int) {
        annotationDao.deleteAnnotation(id)
    }
}