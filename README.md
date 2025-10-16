# Robot Operator - 3D Room Viewer & Robot Control

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-blue.svg)](https://kotlinlang.org/)
[![OpenGL ES](https://img.shields.io/badge/Graphics-OpenGL%20ES%202.0-red.svg)](https://www.khronos.org/opengles/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-brightgreen.svg)](https://developer.android.com/jetpack/compose)

An advanced Android application for 3D construction site visualization, surface annotation, and robotic arm control with intuitive gesture-based interactions.

## Features

### ✅ Implemented Features

#### 1. 3D Room Visualization
- **PLY Model Rendering**: High-performance point cloud rendering of construction site rooms
- **Advanced Camera Controls**: 
  - **360° Rotation**: Full rotation in all directions with no gimbal lock
  - **Pan**: Smooth camera panning with D-pad or touch gestures
  - **Zoom**: Pinch-to-zoom with configurable limits (-20 to -2 units)
  - **Reset**: Double-tap or button to return to original view
  - **Momentum**: Fling gestures with natural deceleration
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
- **Robot Model**: UR10e-inspired 6-DOF robotic arm with realistic proportions
- **Interactive Controls**:
  - **Movement D-Pad**: Precise XYZ positioning with reversed intuitive controls
  - **Rotation Controls**: 15° incremental rotation with live angle display
  - **Reset Function**: One-click return to default pose and position
- **Joint Manipulation**:
  - **6 Revolute Joints**: Individual control for each joint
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
- Android Studio Hedgehog (2023.1.1) or later
- Android SDK 24 or higher
- Kotlin 1.9.0 or higher

### Installation Steps

1. **Clone the repository**
   ```bash
   git clone <repository-url>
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

### 1. OpenGL ES 2.0 vs 3.0
**Decision**: Use OpenGL ES 2.0
**Reasoning**: 
- Wider device compatibility
- Sufficient for current requirements
- Simpler shader model

### 2. Point Cloud vs Mesh Rendering
**Decision**: Point cloud rendering for room, mesh for robot
**Reasoning**:
- PLY files are naturally point clouds
- Faster rendering for large datasets
- Robot needs solid geometry for better visualization

### 3. Local vs Model Space Coordinates
**Decision**: Store annotations in model space
**Reasoning**:
- Independent of camera position
- Consistent across sessions
- Easier to transform

### 4. Annotation Storage Format
**Decision**: JSON array of 3D points
**Reasoning**:
- Flexible for different selection shapes
- Human-readable for debugging
- Easy to extend

### 5. Simplified Robot Model
**Decision**: Use geometric primitives instead of full mesh loading
**Reasoning**:
- Faster implementation
- No external mesh dependencies
- Sufficient for demonstration
- Can be extended to full URDF parsing

## Key Technical Implementations

### 1. **360° Camera Rotation**
- Uses angle wrapping to prevent gimbal lock
- Smooth interpolation between target angles
- Momentum-based physics for natural feel

### 2. **Precise Annotation Rendering**
- Direct 4-corner rectangle rendering (no convex hull)
- Proper depth testing and blending
- Model-space coordinate storage for consistency

### 3. **Robot Forward Kinematics**
- Accurate DH parameter-based calculations
- Cascading transformations through joint chain
- Real-time updates on joint changes

### 4. **Optimized Rendering Pipeline**
- Separate shaders for room, annotations, and robot
- Vertex buffer objects for efficient data transfer
- Render-on-demand to save battery

### 5. **Gesture Recognition**
- Multi-touch gesture detection
- Velocity tracking for momentum
- Smooth interpolation for camera movements

## Known Limitations & Future Enhancements

### Current Limitations
1. **Robot Meshes**: Uses geometric primitives instead of actual DAE/STL meshes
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
6. **Cloud Integration**: 
   - Sync annotations across devices
   - Collaborative annotation
7. **Advanced Annotations**:
   - Freeform polygon selection
   - 3D volume annotations
   - Annotation notes and metadata
8. **Performance Optimizations**:
   - Level-of-detail (LOD) for large models
   - Frustum culling
   - Octree spatial indexing

## Performance Considerations

- **Point Cloud Optimization**: Uses vertex buffer objects for efficient rendering
- **Annotation Batching**: All annotations rendered in single draw call
- **Lazy Loading**: Robot model loaded only when needed
- **Database Indexing**: Room database with proper indices
- **Render on Demand**: Only redraws when necessary

## Testing

### Manual Testing Checklist

#### View Mode
- [ ] Room model loads and displays correctly
- [ ] 360° camera rotation works in all directions
- [ ] Pan controls work smoothly (touch and D-pad)
- [ ] Zoom in/out works (pinch and buttons)
- [ ] Double-tap resets camera to original position
- [ ] Fling gesture creates momentum
- [ ] Panel toggle button shows/hides controls
- [ ] No gimbal lock at any angle

#### Annotation Mode
- [ ] Start annotation button activates selection mode
- [ ] Type selection dialog appears
- [ ] Drag selection creates visible rectangle
- [ ] Annotations save to database
- [ ] Annotations render with correct colors
- [ ] Annotations persist across app restarts
- [ ] Annotation list displays all saved items
- [ ] Delete button removes annotations
- [ ] No random shapes appear (4-corner rectangles only)

#### Robot Mode
- [ ] Robot toggle button shows/hides robot and panels
- [ ] Robot renders correctly with all links
- [ ] Movement D-pad moves robot in correct directions
- [ ] Rotation buttons rotate robot by 15°
- [ ] Reset button returns robot to default position
- [ ] Joint control panel opens/closes
- [ ] All 6 joint sliders work correctly
- [ ] Joint angles display in degrees
- [ ] Reset pose button resets all joints to 0°
- [ ] Sliders reset to 0 when reset pose is clicked
- [ ] Forward kinematics calculations are accurate

#### General
- [ ] App doesn't crash on device rotation
- [ ] Database migrations work correctly
- [ ] No memory leaks during extended use
- [ ] Smooth 60 FPS rendering
- [ ] Bottom navigation switches modes correctly
- [ ] Top bar displays correct mode name

## Screenshots

### View Mode
![View Mode](screenshots/view_mode.png)
*3D room visualization with camera controls*

### Annotation Mode
![Annotation Mode](screenshots/annotation_mode.png)
*Surface annotation with type selection*

### Robot Mode
![Robot Mode](screenshots/robot_mode.png)
*Robot control with movement and joint panels*

## Video Demo

[Link to demo video]

## Build Information

- **Min SDK**: 24 (Android 7.0)
- **Target SDK**: 36 (Android 14)
- **Compile SDK**: 36
- **Version**: 1.0
- **Build Tools**: Gradle 8.x with Kotlin DSL

## Contributing

Contributions are welcome! Please follow these guidelines:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

### Code Style
- Follow Kotlin coding conventions
- Use meaningful variable and function names
- Add comments for complex logic
- Keep functions small and focused

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Contact

**Developer**: Prince Maurya
**Email**: [your-email@example.com]
**GitHub**: [@princemaurya](https://github.com/princemaurya)

## Acknowledgments

- **Universal Robots** - UR10e robot specifications and URDF format
- **Android OpenGL ES** - Graphics rendering documentation
- **Jetpack Compose** - Modern UI toolkit
- **Scaniverse** - 3D scanning technology for PLY models
- **Hilt/Dagger** - Dependency injection framework
- **Room Database** - Local data persistence

## Project Status

🟢 **Active Development** - Regular updates and improvements

Last Updated: October 2024
