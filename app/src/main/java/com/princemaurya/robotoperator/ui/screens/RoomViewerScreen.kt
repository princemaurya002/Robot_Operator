package com.princemaurya.robotoperator.ui.screens

import android.graphics.PointF
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.navigation.NavController
import com.google.gson.Gson
import com.princemaurya.robotoperator.data.Robot
import com.princemaurya.robotoperator.data.UrdfParser
import com.princemaurya.robotoperator.ui.InteractiveGLSurfaceView
import com.princemaurya.robotoperator.ui.RoomRenderer
import com.princemaurya.robotoperator.viewmodel.AnnotationViewModel
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

// Helper data class for the rectangle
private data class Rect(val left: Float, val top: Float, val right: Float, val bottom: Float)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomViewerScreen(
    navController: NavController,
    viewModel: AnnotationViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val annotations by viewModel.annotations.collectAsState()

    var isSelectionMode by remember { mutableStateOf(false) }
    var currentAnnotationType by remember { mutableStateOf<String?>(null) }
    var showTypeDialog by remember { mutableStateOf(false) }
    var selectionRect by remember { mutableStateOf<Rect?>(null) }
    
    // Robot placement state
    var showRobot by remember { mutableStateOf(false) }
    var robot by remember { mutableStateOf<Robot?>(null) }
    var showJointControls by remember { mutableStateOf(false) }
    var showRobotPositionControls by remember { mutableStateOf(false) }
    
    // Draggable control panel position
    var controlPanelOffsetX by remember { mutableStateOf(0f) }
    var controlPanelOffsetY by remember { mutableStateOf(0f) }
    
    // UI state
    var showControls by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableStateOf(0) } // 0: View, 1: Annotate, 2: Robot
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val interactiveGLSurfaceView = remember {
        InteractiveGLSurfaceView(context, RoomRenderer(context)).apply {
            onSelectionDrag = { start, end ->
                if (isSelectionMode) {
                    selectionRect = Rect(
                        minOf(start.x, end.x),
                        minOf(start.y, end.y),
                        maxOf(start.x, end.x),
                        maxOf(start.y, end.y)
                    )
                }
            }
            
            onSelectionEnd = { start, end ->
                if (isSelectionMode) {
                    coroutineScope.launch {
                        val type = currentAnnotationType
                        if (type != null) {
                            val renderer = this@apply.renderer
                            val minX = min(start.x, end.x)
                            val maxX = max(start.x, end.x)
                            val minY = min(start.y, end.y)
                            val maxY = max(start.y, end.y)
                            val cx = (minX + maxX) * 0.5f
                            val cy = (minY + maxY) * 0.5f
                            val plane = renderer.pickPlaneAtScreen(cx, cy)

                            // Always use exactly 4 corners for proper rectangle
                            val corners = listOf(
                                Pair(minX, minY),  // Top-left
                                Pair(maxX, minY),  // Top-right
                                Pair(maxX, maxY),  // Bottom-right
                                Pair(minX, maxY)   // Bottom-left
                            )
                            
                            val pointsToSave = mutableListOf<FloatArray>()
                            
                            // Try plane intersection first
                            if (plane != null) {
                                corners.forEach { (sx, sy) ->
                                    renderer.intersectScreenWithPlane(sx, sy, plane)?.let { 
                                        pointsToSave.add(it) 
                                    }
                                }
                            }
                            
                            // Fallback to unprojection if needed
                            if (pointsToSave.size < 4) {
                                pointsToSave.clear()
                                corners.forEach { (sx, sy) ->
                                    renderer.unproject(sx, sy)?.let { pointsToSave.add(it) }
                                }
                            }
                            
                            // Only save if we have exactly 4 corners
                            if (pointsToSave.size == 4) {
                                viewModel.addAnnotation(type, pointsToSave)
                                statusMessage = "Annotation saved!"
                                kotlinx.coroutines.delay(1000)
                                statusMessage = null
                                requestRender()
                            }
                        }
                        selectionRect = null
                        isSelectionMode = false
                        currentAnnotationType = null
                    }
                }
            }
        }
    }

    LaunchedEffect(annotations) {
        interactiveGLSurfaceView.renderer.updateAnnotations(annotations.toMutableList())
    }

    // Sync isSelectionMode state with the view
    LaunchedEffect(isSelectionMode) {
        interactiveGLSurfaceView.isSelectionMode = isSelectionMode
    }


    // Safely request an initial render to prevent a black screen
    LaunchedEffect(Unit) {
        interactiveGLSurfaceView.requestRender()
    }
    
    // Load robot when showRobot is toggled
    LaunchedEffect(showRobot) {
        if (showRobot && robot == null) {
            // Load the robot model from URDF (simplified - using a basic robot structure)
            val loadedRobot = try {
                // For now, create a simple robot programmatically
                // In a real implementation, you would parse the URDF file
                createSimpleRobot()
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
            robot = loadedRobot
        }
        
        // Update the renderer
        interactiveGLSurfaceView.renderer.updateRobot(if (showRobot) robot else null)
    }

    // Manage the GLSurfaceView's lifecycle and data loading
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    interactiveGLSurfaceView.onResume()
                    viewModel.loadAnnotations() // Reload annotations on resume
                }
                Lifecycle.Event.ON_PAUSE -> {
                    interactiveGLSurfaceView.onPause()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("3D Room Viewer", style = MaterialTheme.typography.titleLarge)
                        Text(
                            when (selectedTab) {
                                0 -> "View Mode"
                                1 -> "Annotation Mode"
                                2 -> "Robot Mode"
                                else -> ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    // View annotations list
                    IconButton(onClick = { 
                        navController.navigate("annotation_list")
                    }) {
                        Icon(Icons.Filled.List, contentDescription = "View Annotations")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text("View") },
                    selected = selectedTab == 0,
                    onClick = { 
                        selectedTab = 0
                        isSelectionMode = false
                        currentAnnotationType = null
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                    label = { Text("Annotate") },
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Build, contentDescription = null) },
                    label = { Text("Robot") },
                    selected = selectedTab == 2,
                    onClick = { 
                        selectedTab = 2
                        showRobot = true
                    }
                )
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            AndroidView(modifier = Modifier.fillMaxSize(), factory = { interactiveGLSurfaceView })
            
            // Selection rectangle overlay
            selectionRect?.let { rect ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        color = Color(0xFF4CAF50),
                        topLeft = Offset(rect.left, rect.top),
                        size = Size(rect.right - rect.left, rect.bottom - rect.top),
                        style = Stroke(width = 4f)
                    )
                }
            }
            
            // Camera D-Pad controls (View Mode) - Bottom Left
            if (showControls && selectedTab == 0) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    tonalElevation = 6.dp,
                    shadowElevation = 12.dp,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Pan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        DPadControl(
                            onUp = {
                                interactiveGLSurfaceView.renderer.cameraPanY += 0.2f
                                interactiveGLSurfaceView.requestRender()
                            },
                            onDown = {
                                interactiveGLSurfaceView.renderer.cameraPanY -= 0.2f
                                interactiveGLSurfaceView.requestRender()
                            },
                            onLeft = {
                                interactiveGLSurfaceView.renderer.cameraPanX += 0.2f
                                interactiveGLSurfaceView.requestRender()
                            },
                            onRight = {
                                interactiveGLSurfaceView.renderer.cameraPanX -= 0.2f
                                interactiveGLSurfaceView.requestRender()
                            },
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallFloatingActionButton(
                                onClick = {
                                    interactiveGLSurfaceView.renderer.cameraZoom = (interactiveGLSurfaceView.renderer.cameraZoom - 0.5f).coerceIn(-20f, -2f)
                                    interactiveGLSurfaceView.requestRender()
                                },
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text("−", style = MaterialTheme.typography.titleMedium)
                            }
                            SmallFloatingActionButton(
                                onClick = {
                                    interactiveGLSurfaceView.renderer.apply {
                                        cameraAngleX = 180f  // Original launch position
                                        cameraAngleY = 0f
                                        cameraZoom = -6f     // Original launch zoom
                                        cameraPanX = 0f
                                        cameraPanY = 0f
                                    }
                                    interactiveGLSurfaceView.requestRender()
                                },
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Icon(Icons.Filled.Refresh, "Reset", modifier = Modifier.size(18.dp))
                            }
                            SmallFloatingActionButton(
                                onClick = {
                                    interactiveGLSurfaceView.renderer.cameraZoom = (interactiveGLSurfaceView.renderer.cameraZoom + 0.5f).coerceIn(-20f, -2f)
                                    interactiveGLSurfaceView.requestRender()
                                },
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text("+", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
            
            // Annotation controls (Annotate Mode)
            AnimatedVisibility(
                visible = showControls && selectedTab == 1,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
            ) {
                AnnotationControlPanel(
                    isSelectionMode = isSelectionMode,
                    onStartAnnotation = { showTypeDialog = true },
                    onCancelAnnotation = {
                        isSelectionMode = false
                        currentAnnotationType = null
                        selectionRect = null
                    }
                )
            }
            
            // Robot and panels toggle button (Robot Mode) - Top Right
            if (selectedTab == 2) {
                FloatingActionButton(
                    onClick = { 
                        showRobot = !showRobot
                        showJointControls = showRobot // Toggle joint controls with robot
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 16.dp, top = 16.dp),
                    containerColor = if (showRobot) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Icon(
                        imageVector = if (showRobot) Icons.Filled.CheckCircle else Icons.Filled.Close,
                        contentDescription = if (showRobot) "Hide Robot & Panels" else "Show Robot & Panels"
                    )
                }
            }
            
            // Panel toggle button (View Mode only) - Top Right
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showControls = !showControls },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 16.dp, top = 16.dp),
                    containerColor = if (showControls) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Icon(
                        imageVector = if (showControls) Icons.Filled.Check else Icons.Filled.Close,
                        contentDescription = if (showControls) "Hide Panels" else "Show Panels"
                    )
                }
            }
            
            // Robot movement D-Pad (Robot Mode) - Bottom Left
            if (selectedTab == 2 && showRobot) {
                robot?.let { currentRobot ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 16.dp, bottom = 16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        tonalElevation = 6.dp,
                        shadowElevation = 12.dp,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Move Robot", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            DPadControl(
                                onUp = {
                                    // Move down (Y-)
                                    currentRobot.basePosition[1] -= 0.1f
                                    interactiveGLSurfaceView.renderer.updateRobot(currentRobot)
                                },
                                onDown = {
                                    // Move up (Y+)
                                    currentRobot.basePosition[1] += 0.1f
                                    interactiveGLSurfaceView.renderer.updateRobot(currentRobot)
                                },
                                onLeft = {
                                    // Move right (X+)
                                    currentRobot.basePosition[0] += 0.1f
                                    interactiveGLSurfaceView.renderer.updateRobot(currentRobot)
                                },
                                onRight = {
                                    // Move left (X-)
                                    currentRobot.basePosition[0] -= 0.1f
                                    interactiveGLSurfaceView.renderer.updateRobot(currentRobot)
                                },
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                            
                            // Rotation controls merged into movement panel
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Rotate: ${currentRobot.baseRotation.toInt()}°",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalIconButton(
                                        onClick = {
                                            currentRobot.baseRotation -= 15f
                                            interactiveGLSurfaceView.renderer.updateRobot(currentRobot)
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Rotate -15°", modifier = Modifier.size(20.dp))
                                    }
                                    
                                    FilledTonalIconButton(
                                        onClick = {
                                            currentRobot.basePosition = floatArrayOf(0f, -0.5f, 0f)
                                            currentRobot.baseRotation = 0f
                                            interactiveGLSurfaceView.renderer.updateRobot(currentRobot)
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = "Reset", modifier = Modifier.size(20.dp))
                                    }
                                    
                                    FilledTonalIconButton(
                                        onClick = {
                                            currentRobot.baseRotation += 15f
                                            interactiveGLSurfaceView.renderer.updateRobot(currentRobot)
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Rotate +15°", modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            // Joint controls panel (Robot Mode) - Bottom Right
            if (showJointControls && selectedTab == 2 && showRobot) {
                robot?.let { currentRobot ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 16.dp)
                    ) {
                        CompactJointControlPanel(
                            robot = currentRobot,
                            onJointChanged = { jointName, angle ->
                                currentRobot.joints.find { it.name == jointName }?.currentAngle = angle
                                interactiveGLSurfaceView.renderer.updateRobot(currentRobot)
                            },
                            onClose = { showJointControls = false },
                            onResetPose = {
                                currentRobot.joints.forEach { it.currentAngle = 0f }
                                interactiveGLSurfaceView.renderer.updateRobot(currentRobot)
                                robot = currentRobot.copy() // Trigger recomposition
                            },
                            onDrag = { dragAmount -> }
                        )
                    }
                }
            }
            
            // Gesture hint
            AnimatedVisibility(
                visible = isSelectionMode,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(16.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null)
                        Text("Drag to select an area on the surface")
                    }
                }
            }
            
            // Status message
            AnimatedVisibility(
                visible = statusMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 100.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    tonalElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Text(statusMessage ?: "")
                    }
                }
            }
        }
    }

    if (showTypeDialog) {
        AnnotationTypeDialog(
            onDismiss = { showTypeDialog = false },
            onConfirm = { selectedType ->
                showTypeDialog = false
                currentAnnotationType = selectedType
                isSelectionMode = true
            }
        )
    }
}

/**
 * Create a simple robot model for demonstration
 * In a real implementation, this would parse the URDF file
 */
private fun createSimpleRobot(): Robot {
    val links = mapOf(
        "base_link" to com.princemaurya.robotoperator.data.RobotLink(
            "base_link",
            com.princemaurya.robotoperator.data.Geometry.Box(floatArrayOf(0.2f, 0.2f, 0.1f)),
            null,
            com.princemaurya.robotoperator.data.Transform()
        ),
        "link1" to com.princemaurya.robotoperator.data.RobotLink(
            "link1",
            com.princemaurya.robotoperator.data.Geometry.Cylinder(0.05f, 0.3f),
            null,
            com.princemaurya.robotoperator.data.Transform()
        ),
        "link2" to com.princemaurya.robotoperator.data.RobotLink(
            "link2",
            com.princemaurya.robotoperator.data.Geometry.Cylinder(0.04f, 0.25f),
            null,
            com.princemaurya.robotoperator.data.Transform()
        ),
        "link3" to com.princemaurya.robotoperator.data.RobotLink(
            "link3",
            com.princemaurya.robotoperator.data.Geometry.Cylinder(0.03f, 0.2f),
            null,
            com.princemaurya.robotoperator.data.Transform()
        )
    )
    
    val joints = listOf(
        com.princemaurya.robotoperator.data.RobotJoint(
            "joint1",
            com.princemaurya.robotoperator.data.JointType.REVOLUTE,
            "base_link",
            "link1",
            com.princemaurya.robotoperator.data.Transform(floatArrayOf(0f, 0f, 0.1f)),
            floatArrayOf(0f, 0f, 1f),
            -3.14f,
            3.14f,
            0f
        ),
        com.princemaurya.robotoperator.data.RobotJoint(
            "joint2",
            com.princemaurya.robotoperator.data.JointType.REVOLUTE,
            "link1",
            "link2",
            com.princemaurya.robotoperator.data.Transform(floatArrayOf(0f, 0f, 0.3f)),
            floatArrayOf(0f, 1f, 0f),
            -3.14f,
            3.14f,
            0f
        ),
        com.princemaurya.robotoperator.data.RobotJoint(
            "joint3",
            com.princemaurya.robotoperator.data.JointType.REVOLUTE,
            "link2",
            "link3",
            com.princemaurya.robotoperator.data.Transform(floatArrayOf(0f, 0f, 0.25f)),
            floatArrayOf(0f, 1f, 0f),
            -3.14f,
            3.14f,
            0f
        )
    )
    
    return Robot(
        "simple_robot",
        links,
        joints,
        floatArrayOf(0f, -0.5f, 0f), // Place robot in front of the room
        0f
    )
}


// D-Pad Control Composable
@Composable
private fun DPadControl(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    containerColor: Color
) {
    Box(
        modifier = Modifier.size(120.dp),
        contentAlignment = Alignment.Center
    ) {
        // Center circle
        Surface(
            modifier = Modifier
                .size(40.dp)
                .align(Alignment.Center),
            shape = CircleShape,
            color = containerColor.copy(alpha = 0.3f)
        ) {}
        
        // Up button
        SmallFloatingActionButton(
            onClick = onUp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = 0.dp),
            containerColor = containerColor,
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
        ) {
            Icon(Icons.Filled.KeyboardArrowUp, "Up", modifier = Modifier.size(24.dp))
        }
        
        // Down button
        SmallFloatingActionButton(
            onClick = onDown,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 0.dp),
            containerColor = containerColor,
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
        ) {
            Icon(Icons.Filled.KeyboardArrowDown, "Down", modifier = Modifier.size(24.dp))
        }
        
        // Left button
        SmallFloatingActionButton(
            onClick = onLeft,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 0.dp),
            containerColor = containerColor,
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 4.dp, bottomStart = 8.dp, bottomEnd = 4.dp)
        ) {
            Icon(Icons.Filled.KeyboardArrowLeft, "Left", modifier = Modifier.size(24.dp))
        }
        
        // Right button
        SmallFloatingActionButton(
            onClick = onRight,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 0.dp),
            containerColor = containerColor,
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 8.dp)
        ) {
            Icon(Icons.Filled.KeyboardArrowRight, "Right", modifier = Modifier.size(24.dp))
        }
    }
}

// Control Panel Composables
@Composable
private fun CameraControlPanel(
    onRotateUp: () -> Unit,
    onRotateDown: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onPanUp: () -> Unit,
    onPanDown: () -> Unit,
    onPanLeft: () -> Unit,
    onPanRight: () -> Unit,
    onResetCamera: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 6.dp,
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Camera",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = onResetCamera,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = "Reset",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            
            // Rotation Controls
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "Rotate",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Up button
                IconButton(
                    onClick = onRotateUp,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Rotate Up")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Left button
                    IconButton(
                        onClick = onRotateLeft,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Rotate Left")
                    }
                    // Center (no button)
                    Spacer(Modifier.size(40.dp))
                    // Right button
                    IconButton(
                        onClick = onRotateRight,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Rotate Right")
                    }
                }
                // Down button
                IconButton(
                    onClick = onRotateDown,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Rotate Down")
                }
            }
            
            Divider()
            
            // Zoom Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Zoom",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilledTonalIconButton(
                            onClick = onZoomOut,
                            modifier = Modifier.size(36.dp)
                        ) {
                            // Minus sign using text
                            Text(
                                "−",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onZoomIn,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Text(
                                "+",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
                
                // Pan Controls
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Pan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = onPanUp,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Pan Up", modifier = Modifier.size(16.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            FilledTonalIconButton(
                                onClick = onPanLeft,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Pan Left", modifier = Modifier.size(16.dp))
                            }
                            FilledTonalIconButton(
                                onClick = onPanRight,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Pan Right", modifier = Modifier.size(16.dp))
                            }
                        }
                        FilledTonalIconButton(
                            onClick = onPanDown,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Pan Down", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GestureHint(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AnnotationControlPanel(
    isSelectionMode: Boolean,
    onStartAnnotation: () -> Unit,
    onCancelAnnotation: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 3.dp,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isSelectionMode) {
                FilledTonalButton(
                    onClick = onCancelAnnotation,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Cancel")
                }
            } else {
                Button(onClick = onStartAnnotation) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("New Annotation")
                }
            }
        }
    }
}

@Composable
private fun RobotControlPanel(
    showRobot: Boolean,
    onToggleRobot: () -> Unit,
    onShowJointControls: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 3.dp,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Build,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Robot", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = showRobot,
                    onCheckedChange = { onToggleRobot() }
                )
            }
            
            if (showRobot) {
                Button(
                    onClick = onShowJointControls,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Control Joints")
                }
            }
        }
    }
}

@Composable
private fun RobotPositionControlPanel(
    robot: Robot,
    onMoveForward: () -> Unit,
    onMoveBackward: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onResetPosition: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 6.dp,
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        "Move Robot",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onResetPosition,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = "Reset",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            
            // Position Controls (X, Y, Z)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Horizontal movement (X/Z plane)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Position",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = onMoveForward,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Forward", modifier = Modifier.size(20.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            FilledTonalIconButton(
                                onClick = onMoveLeft,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Left", modifier = Modifier.size(20.dp))
                            }
                            FilledTonalIconButton(
                                onClick = onMoveRight,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Right", modifier = Modifier.size(20.dp))
                            }
                        }
                        FilledTonalIconButton(
                            onClick = onMoveBackward,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Backward", modifier = Modifier.size(20.dp))
                        }
                    }
                }
                
                // Vertical movement (Y axis)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Height",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = onMoveUp,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Up", modifier = Modifier.size(20.dp))
                        }
                        FilledTonalIconButton(
                            onClick = onMoveDown,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Down", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            
            Divider()
            
            // Rotation Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Rotate:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 8.dp)
                )
                FilledTonalIconButton(
                    onClick = onRotateLeft,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Rotate Left", modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(4.dp))
                FilledTonalIconButton(
                    onClick = onRotateRight,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Rotate Right", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun CompactJointControlPanel(
    robot: Robot,
    onJointChanged: (String, Float) -> Unit,
    onClose: () -> Unit,
    onResetPose: () -> Unit,
    onDrag: (Offset) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), // More transparent
        shape = MaterialTheme.shapes.small,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        modifier = Modifier.width(220.dp) // Much narrower
    ) {
        Column(
            modifier = Modifier.padding(8.dp), // Less padding
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Minimal draggable header with reset and close buttons
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.extraSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount)
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Menu,
                            contentDescription = "Drag to move",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "Joints",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onResetPose,
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = "Reset",
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Close",
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
            
            // Ultra-compact joint sliders
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp) // Tighter spacing
            ) {
                robot.joints.filter { it.type == com.princemaurya.robotoperator.data.JointType.REVOLUTE }
                    .forEachIndexed { index, joint ->
                        MiniJointSlider(
                            jointNumber = index + 1,
                            currentAngle = joint.currentAngle,
                            minAngle = joint.lowerLimit,
                            maxAngle = joint.upperLimit,
                            onAngleChanged = { angle ->
                                onJointChanged(joint.name, angle)
                            }
                        )
                    }
            }
        }
    }
}

@Composable
private fun MiniJointSlider(
    jointNumber: Int,
    currentAngle: Float,
    minAngle: Float,
    maxAngle: Float,
    onAngleChanged: (Float) -> Unit
) {
    // Use local state to track the slider value for immediate UI feedback
    var sliderValue by remember(currentAngle) { mutableStateOf(currentAngle) }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                MaterialTheme.shapes.extraSmall
            )
            .padding(6.dp), // Minimal padding
        verticalArrangement = Arrangement.spacedBy(2.dp) // Tight spacing
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tiny joint number badge
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp) // Smaller badge
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "$jointNumber",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp, // Smaller font
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            // Compact angle display
            Text(
                "${Math.toDegrees(sliderValue.toDouble()).toInt()}°",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        
        // Thin slider
        Slider(
            value = sliderValue,
            onValueChange = { newValue ->
                sliderValue = newValue
                onAngleChanged(newValue)
            },
            valueRange = minAngle..maxAngle,
            modifier = Modifier.height(24.dp), // Thinner slider
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
private fun JointControlPanel(
    robot: Robot,
    onJointChanged: (String, Float) -> Unit,
    onClose: () -> Unit,
    onResetPose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.extraLarge,
        tonalElevation = 6.dp,
        shadowElevation = 12.dp,
        modifier = Modifier
            .width(350.dp)
            .heightIn(max = 600.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with gradient background
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                "Joint Controls",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "${robot.joints.filter { it.type == com.princemaurya.robotoperator.data.JointType.REVOLUTE }.size} Joints",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            )
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
            }
            
            // Joint sliders with cards
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                robot.joints.filter { it.type == com.princemaurya.robotoperator.data.JointType.REVOLUTE }.forEachIndexed { index, joint ->
                    JointSliderCard(
                        jointNumber = index + 1,
                        jointName = joint.name,
                        currentAngle = joint.currentAngle,
                        minAngle = joint.lowerLimit,
                        maxAngle = joint.upperLimit,
                        onAngleChanged = { angle ->
                            onJointChanged(joint.name, angle)
                        }
                    )
                }
            }
            
            Divider()
            
            // Preset poses with icons
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        "Quick Poses",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ElevatedButton(
                        onClick = onResetPose,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Home, contentDescription = null)
                            Text("Home", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    ElevatedButton(
                        onClick = {
                            // Set to vertical pose
                            robot.joints.forEachIndexed { idx, joint ->
                                if (joint.type == com.princemaurya.robotoperator.data.JointType.REVOLUTE) {
                                    joint.currentAngle = if (idx == 1) -1.57f else 0f
                                    onJointChanged(joint.name, joint.currentAngle)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null)
                            Text("Vertical", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    ElevatedButton(
                        onClick = {
                            // Set to extended pose
                            robot.joints.forEachIndexed { idx, joint ->
                                if (joint.type == com.princemaurya.robotoperator.data.JointType.REVOLUTE) {
                                    joint.currentAngle = 0f
                                    onJointChanged(joint.name, joint.currentAngle)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.ArrowForward, contentDescription = null)
                            Text("Extended", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JointSliderCard(
    jointNumber: Int,
    jointName: String,
    currentAngle: Float,
    minAngle: Float,
    maxAngle: Float,
    onAngleChanged: (Float) -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Joint header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "J$jointNumber",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Text(
                        jointName.replace("_", " ").replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                
                // Large angle display
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        "${Math.toDegrees(currentAngle.toDouble()).toInt()}°",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            
            // Slider with custom colors
            Slider(
                value = currentAngle,
                onValueChange = onAngleChanged,
                valueRange = minAngle..maxAngle,
                steps = 72, // 5 degree increments for smoother control
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
            
            // Min/Max indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Min: ${Math.toDegrees(minAngle.toDouble()).toInt()}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Max: ${Math.toDegrees(maxAngle.toDouble()).toInt()}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            // Quick angle buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val quickAngles = listOf(
                    minAngle to "Min",
                    0f to "0°",
                    maxAngle to "Max"
                )
                quickAngles.forEach { (angle, label) ->
                    FilledTonalButton(
                        onClick = { onAngleChanged(angle) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnotationTypeDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    data class AnnotationType(val name: String, val color: Color, val icon: androidx.compose.ui.graphics.vector.ImageVector)
    
    val defaultTypes = listOf(
        AnnotationType("Spray Area", Color(0xFF4CAF50), Icons.Filled.Check),
        AnnotationType("Sand Area", Color(0xFFFF9800), Icons.Filled.Build),
        AnnotationType("Obstacle", Color(0xFFF44336), Icons.Filled.Warning)
    )
    
    var annotationTypes by remember { mutableStateOf(defaultTypes) }
    var selectedType by remember { mutableStateOf(annotationTypes[0]) }
    var showAddDialog by remember { mutableStateOf(false) }
    var newTypeName by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
        title = { Text("Select Annotation Type") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // Add new type button
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add Custom Type")
                }
                
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                
                annotationTypes.forEach { type ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = if (type == selectedType) 
                            MaterialTheme.colorScheme.primaryContainer 
                        else 
                            MaterialTheme.colorScheme.surface,
                        onClick = { selectedType = type }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RadioButton(
                                selected = (type == selectedType),
                                onClick = { selectedType = type }
                            )
                            Icon(
                                type.icon,
                                contentDescription = null,
                                tint = type.color,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = type.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (type == selectedType) 
                                        androidx.compose.ui.text.font.FontWeight.Bold 
                                    else 
                                        androidx.compose.ui.text.font.FontWeight.Normal
                                )
                                Surface(
                                    modifier = Modifier.size(40.dp, 4.dp),
                                    color = type.color.copy(alpha = 0.5f),
                                    shape = MaterialTheme.shapes.small
                                ) {}
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedType.name) }) {
                Icon(Icons.Filled.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Start Annotating")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
    
    // Add custom type dialog
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            title = { Text("Add Custom Annotation Type") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newTypeName,
                        onValueChange = { newTypeName = it },
                        label = { Text("Type Name") },
                        placeholder = { Text("e.g., Weld Area") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "A random color will be assigned",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newTypeName.isNotBlank()) {
                            // Generate random color
                            val randomColor = Color(
                                red = (0.3f + Math.random().toFloat() * 0.7f),
                                green = (0.3f + Math.random().toFloat() * 0.7f),
                                blue = (0.3f + Math.random().toFloat() * 0.7f)
                            )
                            val newType = AnnotationType(
                                newTypeName.trim(),
                                randomColor,
                                Icons.Filled.LocationOn
                            )
                            annotationTypes = annotationTypes + newType
                            selectedType = newType
                            newTypeName = ""
                            showAddDialog = false
                        }
                    },
                    enabled = newTypeName.isNotBlank()
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showAddDialog = false
                    newTypeName = ""
                }) { 
                    Text("Cancel") 
                }
            }
        )
    }
}