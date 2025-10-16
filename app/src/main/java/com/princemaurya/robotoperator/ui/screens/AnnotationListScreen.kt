package com.princemaurya.robotoperator.ui.screens // Use your package name

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel // Correct import
import androidx.navigation.NavController
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.princemaurya.robotoperator.data.Annotation
import com.princemaurya.robotoperator.viewmodel.AnnotationViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnotationListScreen(
    navController: NavController,
    viewModel: AnnotationViewModel = hiltViewModel()
) {
    val annotations by viewModel.annotations.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Saved Annotations") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(annotations) { annotation ->
                AnnotationItem(
                    annotation = annotation,
                    onDelete = { viewModel.deleteAnnotation(annotation.id) }
                )
            }
        }
    }
}

@Composable
private fun AnnotationItem(annotation: Annotation, onDelete: () -> Unit) {
    Card(elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = annotation.type, style = MaterialTheme.typography.titleMedium)

                val firstPoint = try {
                    val points = Gson().fromJson<List<List<Float>>>(annotation.pointsJson, object : TypeToken<List<List<Float>>>() {}.type)
                    points?.firstOrNull()
                } catch (e: Exception) {
                    null
                }

                val coordinates = if (firstPoint != null && firstPoint.size >= 3) {
                    "Start: [${"%.2f".format(firstPoint[0])}, ${"%.2f".format(firstPoint[1])}, ${"%.2f".format(firstPoint[2])}]"
                } else {
                    "(No coordinate data)"
                }

                Text(text = "ID: ${annotation.id}")
                Text(text = coordinates)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Annotation")
            }
        }
    }
}