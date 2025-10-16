package com.princemaurya.robotoperator.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.princemaurya.robotoperator.data.Annotation
import com.princemaurya.robotoperator.data.AnnotationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AnnotationViewModel @Inject constructor(
    private val repository: AnnotationRepository
) : ViewModel() {

    private val _annotations = MutableStateFlow<List<Annotation>>(emptyList())
    val annotations: StateFlow<List<Annotation>> = _annotations.asStateFlow()

    init {
        loadAnnotations()
    }

    fun loadAnnotations() {
        viewModelScope.launch {
            repository.getAllAnnotations()
                .catch { exception -> println("Error loading annotations: ${exception.message}") }
                .collect { annotationList -> _annotations.value = annotationList }
        }
    }

    fun addAnnotation(type: String, points: List<FloatArray>) {
        viewModelScope.launch {
            val pointsJson = Gson().toJson(points)
            val newAnnotation = Annotation(
                type = type,
                pointsJson = pointsJson
            )
            repository.insertAnnotation(newAnnotation)
        }
    }

    fun deleteAnnotation(id: Int) {
        viewModelScope.launch {
            repository.deleteAnnotation(id)
        }
    }
}