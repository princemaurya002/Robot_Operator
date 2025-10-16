# Robot Operator - 3D Room Viewer & Robot Control

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-blue.svg)](https://kotlinlang.org/)
[![OpenGL ES](https://img.shields.io/badge/Graphics-OpenGL%20ES%202.0-red.svg)](https://www.khronos.org/opengles/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-brightgreen.svg)](https://developer.android.com/jetpack/compose)

An advanced Android application for 3D construction site visualization, annotation, and robotic arm control with intuitive gesture-based interactions.

## 🎯 Development Approach

### Core Philosophy
Built with **clean architecture**, **performance optimization**, and **intuitive UX** as guiding principles.

### Problem-Solving Methodology

**My Approach to Finding Solutions:**

1. **Understand the Core Problem**
   - Break down complex requirements into smaller, manageable pieces
   - Identify the root cause rather than treating symptoms  
   - Research existing solutions and best practices in the domain

2. **Design Before Implementation**
   - Sketch out data flow and system architecture
   - Choose technologies that fit the problem, not just trends

3. **Iterative Development**
   - Start with the simplest working solution
   - Test early and test often
   - Refine based on real-world usage and user feedback

4. **Performance Mindset**
   - Profile before optimizing - measure, don't guess
   - Focus on bottlenecks that actually matter
   - Balance performance gains with code readability

### How I Solved Key Challenges

| Challenge | My Thought Process | Solution Implemented |
|-----------|-------------------|---------------------|
| **Accurate surface selection** | 2D touch needs to map to 3D surface → Ray casting is the standard approach → But single point can miss or be inaccurate → Sample multiple points for robustness | Ray casting + 5×5 grid sampling for reliable detection |
| **Smooth camera rotation** | Direct angle updates cause jerky movement → Need smooth interpolation → But angles wrap at 360° causing jumps → Must normalize angles properly | Angle wrapping (-180° to 180°) + smooth interpolation |
| **Complex joint visualization** | Robot has 6 joints in a kinematic chain → Each joint affects all subsequent joints → Robotics uses DH parameters as standard → Implement cascading transforms | DH parameter-based forward kinematics with matrix chains |
| **UI state coordination** | Multiple panels need to stay synchronized → Separate toggles confuse users → Users want simple, unified control → Need single source of truth | Unified toggle button + Compose state hoisting pattern |
| **Annotation persistence** | 3D coordinates need reliable storage → Could use multiple database columns → But need flexibility for future shapes → JSON allows schema evolution | JSON serialization + Room type converters |
| **Random annotation shapes** | Convex hull algorithm creating irregular polygons → But we're saving exactly 4 corners → Don't need complex computation → Use corners directly | Direct 4-corner rectangle rendering (GL_TRIANGLE_FAN) |

## Features

### ✅ Implemented Features

#### 1. 3D Room Visualization
- **PLY Model Rendering**: High-performance point cloud rendering of construction site rooms
- **Advanced Camera Controls**: 
  - **360° Rotation**: Full rotation in all directions
  - **Pan**: Smooth camera panning with D-pad or touch gestures
  - **Zoom**: Pinch-to-zoom with configurable limits
  - **Reset**: Double-tap or button to return to original view
- **OpenGL ES 2.0**: Custom shaders with depth testing and proper lighting
- **Gesture Recognition**: Multi-touch support with intuitive controls

#### 2. Room Annotation System
- **Precise Area Selection**: Drag-to-select rectangular tool for marking surfaces
- **Multi-point Sampling**: 5x5 grid sampling for accurate 3D surface detection
- **Ray Casting**: Screen-to-world coordinate transformation for precise selection
- **Annotation Types**:
  - 🟢 **Spray Area** - Green semi-transparent overlay (0.8 alpha)
  - 🟠 **Sand Area** - Orange semi-transparent overlay (0.8 alpha)
  - 🔴 **Obstacle** - Red semi-transparent overlay (0.8 alpha)
- **Persistent Storage**: Room database with automatic migrations
- **Real-time Visualization**: Smooth semi-transparent overlays with proper blending
- **Annotation Management**: 
  - View all annotations in a scrollable list
  - Delete individual annotations
  - Coordinate display for each annotation
  - Clean UI without persistent counters

#### 3. Advanced Robot Control System
- **Robot Model**: UR10e-inspired robotic arm with realistic proportions
- **Interactive Controls**:
  - **Movement D-Pad**: Precise XYZ positioning with reversed intuitive controls
  - **Rotation Controls**: 15° incremental rotation with live angle display
  - **Reset Function**: One-click return to default pose and position
- **Joint Manipulation**:
  - **Revolute Joints**: Individual control for each joint
  - **Compact Panel**: Draggable joint control panel with sliders
  - **Real-time Updates**: Immediate visual feedback on joint changes
  - **Angle Display**: Live degree readout for each joint
  - **Reset Pose**: One-click reset all joints to 0°
- **Forward Kinematics**: Accurate joint chain calculation for link positioning
- **3D Rendering**: Geometric primitives (cylinders, spheres) with proper materials
- **Unified Toggle**: Single button controls robot visibility and all control panels
- **Smart UI**: Panels automatically show/hide with robot visibility

## Technical Stack

### Architecture
- **MVVM Pattern**: Clean separation of concerns
- **Dependency Injection**: Hilt for DI
- **Single Activity**: Jetpack Compose for UI with AndroidView for OpenGL

### Technologies
- **Kotlin**: 100% Kotlin codebase
- **OpenGL ES 2.0**: 3D rendering with custom shaders
- **Jetpack Compose**: Modern declarative UI
- **Room Database**: Local data persistence
- **Kotlin Coroutines**: Asynchronous operations
- **Hilt**: Dependency injection

### Key Libraries
```gradle
// Core Android
implementation("androidx.core:core-ktx:1.12.0")
implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2")

// Compose
implementation(platform("androidx.compose:compose-bom:2024.01.00"))
implementation("androidx.compose.ui:ui")
implementation("androidx.compose.material3:material3")
implementation("androidx.navigation:navigation-compose:2.7.7")

// Database
implementation("androidx.room:room-runtime:2.6.0")
implementation("androidx.room:room-ktx:2.6.0")
kapt("androidx.room:room-compiler:2.6.0")

// Dependency Injection
implementation("com.google.dagger:hilt-android:2.48")
kapt("com.google.dagger:hilt-compiler:2.48")
implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

// JSON Processing
implementation("com.google.code.gson:gson:2.10.1")
```

## Project Structure

```
app/src/main/java/com/princemaurya/robotoperator/
├── data/
│   ├── Annotation.kt              # Annotation data model
│   ├── AnnotationDao.kt           # Room DAO
│   ├── AnnotationRepository.kt    # Data repository
│   ├── AppDatabase.kt             # Room database
│   ├── Converters.kt              # Type converters for Room
│   ├── PlyModel.kt                # PLY model data structure
│   ├── PlyParser.kt               # PLY file parser
│   ├── RobotModel.kt              # Robot data structures
│   └── UrdfParser.kt              # URDF parser
├── di/
│   └── DatabaseModule.kt          # Hilt DI module
├── ui/
│   ├── InteractiveGLSurfaceView.kt  # Touch gesture handling
│   ├── RoomRenderer.kt              # Main OpenGL renderer
│   ├── RobotRenderer.kt             # Robot-specific rendering
│   ├── ShaderUtils.kt               # Shader compilation utilities
│   └── screens/
│       ├── RoomViewerScreen.kt      # Main viewer screen
│       └── AnnotationListScreen.kt  # Annotation list screen
└── viewmodel/
    └── AnnotationViewModel.kt     # ViewModel for annotations

app/src/main/res/
├── raw/
│   ├── vertex_shader.glsl           # Room vertex shader
│   ├── fragment_shader.glsl         # Room fragment shader
│   ├── rectangle_vertex_shader.glsl # Annotation vertex shader
│   └── rectangle_fragment_shader.glsl # Annotation fragment shader
└── assets/
    └── scaniverse-model 62.ply      # 3D room model
```

## Setup Instructions

### Prerequisites
- Android SDK 24 or higher
- Kotlin 1.9.0 or higher

### Installation Steps

1. **Clone the repository**
   ```bash
   git clone https://github.com/princemaurya002/Robot_Operator
   cd RobotOperator
   ```

2. **Open in Android Studio**
   - Open Android Studio
   - Select "Open an Existing Project"
   - Navigate to the project directory

3. **Sync Gradle**
   - Android Studio will automatically sync Gradle
   - Wait for dependencies to download

4. **Add the PLY Model**
   - Place your PLY file in `app/src/main/assets/`
   - Name it `scaniverse-model 62.ply` or update the filename in `RoomRenderer.kt`

5. **Run the App**
   - Connect an Android device or start an emulator
   - Click "Run" or press Shift+F10

## Usage Guide

### 🎮 Navigation Modes

The app has three main modes accessible via bottom navigation:

#### 1. **View Mode** 👁️
Navigate and explore the 3D room model.

**Camera Controls:**
- **Touch & Drag**: Rotate camera 360° in all directions
- **Two-Finger Pan**: Move camera position
- **Pinch**: Zoom in/out
- **Fling**: Momentum-based rotation
- **Double-Tap**: Reset camera to original position
- **D-Pad Panel** (toggle with top-right button):
  - Arrow buttons for precise panning
  - Zoom in/out buttons
  - Reset button

#### 2. **Annotation Mode** ✏️
Mark and annotate areas on room surfaces.

**Creating Annotations:**
1. Tap the **Start Annotation** button
2. Select annotation type:
   - 🟢 **Spray Area** - Areas requiring spray coating
   - 🟠 **Sand Area** - Areas requiring sanding
   - 🔴 **Obstacle** - Obstacles to avoid
3. Drag on the screen to select a rectangular area
4. Release to save - the area highlights with the selected color
5. Annotation automatically saves to database

**Managing Annotations:**
- Tap **List** icon (top-right) to view all annotations
- Each annotation shows type, coordinates, and timestamp
- Tap delete icon to remove an annotation
- Annotations persist across app sessions

#### 3. **Robot Mode** 🤖
Control and manipulate the robotic arm.

**Robot Controls:**
- **Top-Right Button**: Toggle robot visibility and all control panels
  - ✅ Checkmark = Robot and panels visible
  - ❌ Close icon = Everything hidden

**Movement Panel** (Bottom-Left):
- **D-Pad**: Move robot in XYZ space (0.1 unit increments)
  - ⬆️ Up/Down: Y-axis movement
  - ⬅️➡️ Left/Right: X-axis movement
- **Rotation Buttons**: Rotate robot base
  - ◁ Left: -15° rotation
  - ▷ Right: +15° rotation
  - 🔄 Reset: Return to default position (0, -0.5, 0) and 0° rotation
- **Angle Display**: Shows current rotation in degrees

**Joint Control Panel** (Bottom-Right):
- **6 Joint Sliders**: Control each joint individually
  - Joint 1-6 with angle limits
  - Real-time degree display
  - Smooth slider interaction
- **Reset Pose**: Reset all joints to 0°
- **Close Button**: Hide joint panel (or use main toggle)

**Tips:**
- All panels show/hide together with the main toggle
- Joint changes update immediately in 3D view
- Movement is relative to world coordinates
- Rotation is around robot's base center

## Technical Decisions

### 1. Point Cloud vs Mesh Rendering
**Decision**: Point cloud rendering for room, mesh for robot
**Reasoning**:
- PLY files are naturally point clouds
- Faster rendering for large datasets
- Robot needs solid geometry for better visualization

### 2. Local vs Model Space Coordinates
**Decision**: Store annotations in model space
**Reasoning**:
- Independent of camera position
- Consistent across sessions
- Easier to transform

### 3. Annotation Storage Format
**Decision**: JSON array of 3D points
**Reasoning**:
- Flexible for different selection shapes
- Human-readable for debugging
- Easy to extend

### 4. Simplified Robot Model
**Decision**: Use geometric primitives instead of full mesh loading
**Reasoning**:
- Faster implementation
- No external mesh dependencies
- Sufficient for demonstration
- Can be extended to full URDF parsing

## Known Limitations & Future Enhancements

### Current Limitations
1. **Annotations**: Inaccurate annotation area selection 
2. **Annotation Shapes**: Only rectangular selections (no freeform polygons)
3. **Performance**: Very large point clouds (>1M points) may cause frame drops
4. **URDF Integration**: URDF parser exists but not fully integrated with renderer

### Planned Enhancements
1. **Inverse Kinematics**: Click-to-place end effector positioning
2. **Path Planning**: Visualize and simulate robot motion paths
3. **Multiple Robots**: Support for multiple robot instances in scene
4. **Mesh Loading**: Full DAE/STL mesh support for realistic robot rendering
5. **Export Features**: 
   - Export annotations to JSON/CSV
   - Export robot poses
   - Scene screenshots
6. **Advanced Annotations**:
   - Freeform polygon selection
   - 3D volume annotations
   - Annotation notes and metadata


## Screenshots

### View Mode

*3D room visualization with camera controls*

<p align="center">
  <img src="https://github.com/user-attachments/assets/b5171fc9-39ff-4a81-b1a8-ed2baecd1133" height="600" width="150">
</p>


### Annotation Mode

*Annotation with type selection and Custom Creation*

<p align="center">
  <img src="https://github.com/user-attachments/assets/37250c14-ea4e-4557-83c5-b4f0983f80fd" height="600" width="150">
</p>

<p align="center">
  <img src="https://github.com/user-attachments/assets/d20385ce-a398-4113-8e97-258e54598069" height="600" width="150">
</p>



### Robot Mode

*Robot control with movement and joint panels*

<p align="center">
  <img src="https://github.com/user-attachments/assets/de051190-5ddc-48f7-ad85-f14fd63a96f3" height="600" width="150">
</p>

## Video Demo
*Demo* : https://drive.google.com/file/d/1kxhNg01LnlIQdmp-B9B25PelJ0C4w7AY/view?usp=sharing

## Build Information

- **Min SDK**: 24 (Android 7.0)
- **Target SDK**: 36 (Android 14)
- **Compile SDK**: 36
- **Version**: 1.0
- **Build Tools**: Gradle 8.x with Kotlin DSL

