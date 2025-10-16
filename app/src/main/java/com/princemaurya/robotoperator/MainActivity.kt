package com.princemaurya.robotoperator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.princemaurya.robotoperator.ui.screens.AnnotationListScreen
import com.princemaurya.robotoperator.ui.screens.RoomViewerScreen // We will create this next
import com.princemaurya.robotoperator.ui.theme.RobotOperatorTheme // Your theme file
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RobotOperatorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // This is the entry point of our Compose UI
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "room_viewer") {
        composable("room_viewer") {
            // Pass the NavController to the viewer screen
            RoomViewerScreen(navController = navController)
        }
        composable("annotation_list") {
            // Pass the NavController to the list screen
            AnnotationListScreen(navController = navController)
        }
    }
}