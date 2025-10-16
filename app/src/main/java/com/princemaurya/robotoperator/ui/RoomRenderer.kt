package com.princemaurya.robotoperator.ui

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.princemaurya.robotoperator.R
import com.princemaurya.robotoperator.data.Annotation
import com.princemaurya.robotoperator.data.PlyModel
import com.princemaurya.robotoperator.data.PlyParser
import com.princemaurya.robotoperator.data.Robot
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.div
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.text.get

class RoomRenderer(private val context: Context) : GLSurfaceView.Renderer {

    // A list to hold the annotations to be drawn, updated from the UI
    var annotations = mutableListOf<Annotation>()

    private lateinit var model: PlyModel
    
    // Robot model and renderer
    var robot: Robot? = null
    private val robotRenderer = RobotRenderer()

    // Reference to the GLSurfaceView for requesting redraws
    var glSurfaceView: GLSurfaceView? = null

    // Room shader variables
    private var roomProgramId: Int = 0
    private var roomMvpMatrixHandle: Int = 0
    private var roomPositionHandle: Int = 0
    private var roomColorHandle: Int = 0

    // --- NEW: Shader for the annotation rectangle ---
    private var rectProgramId: Int = 0
    private var rectMvpMatrixHandle: Int = 0
    private var rectPositionHandle: Int = 0
    private var rectColorHandle: Int = 0

    // Matrices and camera controls - Better initial view
    private val modelMatrix = FloatArray(16); private val viewMatrix = FloatArray(16)
    private val projectionMatrix = FloatArray(16); private val mvpMatrix = FloatArray(16)
    var cameraAngleX = 180f  // Flipped 180 degrees vertically
    var cameraAngleY = 0f    // No horizontal rotation
    var cameraZoom = -6f     // Closer zoom
    var cameraPanX = 0f      // Centered horizontally
    var cameraPanY = 0f      // Centered vertically
    private var width: Int = 0; private var height: Int = 0
    private var isPortrait: Boolean = false

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.1f, 0.1f, 0.1f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        // Setup Room Shader (unchanged)
        val roomVertexShader = ShaderUtils.readShaderFileFromRawResource(context, R.raw.vertex_shader)
        val roomFragmentShader = ShaderUtils.readShaderFileFromRawResource(context, R.raw.fragment_shader)
        roomProgramId = ShaderUtils.createProgram(roomVertexShader, roomFragmentShader)
        roomMvpMatrixHandle = GLES20.glGetUniformLocation(roomProgramId, "u_MVPMatrix")
        roomPositionHandle = GLES20.glGetAttribLocation(roomProgramId, "a_Position")
        roomColorHandle = GLES20.glGetAttribLocation(roomProgramId, "a_Color")

        // --- NEW: Setup Annotation Rectangle Shader ---
        val rectVertexShader = ShaderUtils.readShaderFileFromRawResource(context, R.raw.rectangle_vertex_shader)
        val rectFragmentShader = ShaderUtils.readShaderFileFromRawResource(context, R.raw.rectangle_fragment_shader)
        rectProgramId = ShaderUtils.createProgram(rectVertexShader, rectFragmentShader)
        rectMvpMatrixHandle = GLES20.glGetUniformLocation(rectProgramId, "u_MVPMatrix")
        rectPositionHandle = GLES20.glGetAttribLocation(rectProgramId, "a_Position")
        rectColorHandle = GLES20.glGetUniformLocation(rectProgramId, "u_Color")

        // Parse the PLY model
        model = PlyParser().parse(context, "scaniverse-model 62.ply")
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Apply portrait offset to shift room left for better centering
        val portraitOffsetX = if (isPortrait) -0.8f else 0f
        
        Matrix.setLookAtM(viewMatrix, 0, 0f, 0f, cameraZoom, 0f, 0f, 0f, 0f, 1.0f, 0.0f)
        Matrix.translateM(viewMatrix, 0, cameraPanX + portraitOffsetX, cameraPanY, 0f)
        Matrix.rotateM(viewMatrix, 0, cameraAngleX, 1f, 0f, 0f)
        Matrix.rotateM(viewMatrix, 0, cameraAngleY, 0f, 1f, 0f)

        drawRoom()
        drawAnnotations()
        drawRobot()
    }

    private fun drawRoom() {
        if (!::model.isInitialized) return
        
        GLES20.glUseProgram(roomProgramId)

        val viewProjectionMatrix = FloatArray(16)
        Matrix.multiplyMM(viewProjectionMatrix, 0, projectionMatrix, 0, viewMatrix, 0)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0f, 0f) // Keep room at origin for centering
        Matrix.multiplyMM(mvpMatrix, 0, viewProjectionMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(roomMvpMatrixHandle, 1, false, mvpMatrix, 0)

        val vertexBuffer = model.vertexData.order(ByteOrder.nativeOrder())
        vertexBuffer.position(0)
        GLES20.glVertexAttribPointer(roomPositionHandle, PlyModel.COORDS_PER_VERTEX, GLES20.GL_FLOAT, false, PlyModel.STRIDE, vertexBuffer)
        GLES20.glEnableVertexAttribArray(roomPositionHandle)

        vertexBuffer.position(PlyModel.COORDS_PER_VERTEX * 4) // Color data offset
        GLES20.glVertexAttribPointer(roomColorHandle, PlyModel.COLORS_PER_VERTEX, GLES20.GL_UNSIGNED_BYTE, true, PlyModel.STRIDE, vertexBuffer)
        GLES20.glEnableVertexAttribArray(roomColorHandle)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, model.vertexCount)

        GLES20.glDisableVertexAttribArray(roomPositionHandle)
        GLES20.glDisableVertexAttribArray(roomColorHandle)
    }

    fun updateModel(newModel: PlyModel) {
        this.model = newModel
        glSurfaceView?.requestRender()
    }

    fun updateAnnotations(newAnnotations: List<Annotation>) {
        this.annotations.clear()
        this.annotations.addAll(newAnnotations)
        glSurfaceView?.requestRender()
    }
    
    fun updateRobot(newRobot: Robot?) {
        this.robot = newRobot
        glSurfaceView?.requestRender()
    }
    
    private fun drawRobot() {
        val currentRobot = robot ?: return
        
        // Calculate view-projection matrix
        val viewProjectionMatrix = FloatArray(16)
        Matrix.multiplyMM(viewProjectionMatrix, 0, projectionMatrix, 0, viewMatrix, 0)
        
        // Apply room model matrix to align robot with room
        val roomModelMatrix = FloatArray(16)
        Matrix.setIdentityM(roomModelMatrix, 0)
        Matrix.translateM(roomModelMatrix, 0, 0f, 0f, 0f) // Match drawRoom()
        
        val finalViewProjection = FloatArray(16)
        Matrix.multiplyMM(finalViewProjection, 0, viewProjectionMatrix, 0, roomModelMatrix, 0)
        
        // Draw the robot
        robotRenderer.drawRobot(
            currentRobot,
            roomProgramId,
            roomMvpMatrixHandle,
            roomPositionHandle,
            roomColorHandle,
            finalViewProjection
        )
    }

    private fun drawAnnotations() {
        if (annotations.isEmpty()) return

        // Use dedicated simple color shader for annotations
        GLES20.glUseProgram(rectProgramId)

        // Enable blending for transparency
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        // Draw annotations as an overlay: disable depth test and depth writes
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        
        // Disable face culling so triangle fans drawn from arbitrary point order are visible
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        
        // No polygon offset needed when depth test is disabled

        // Calculate the room's model-view-projection matrix
        val viewProjectionMatrix = FloatArray(16)
        Matrix.multiplyMM(viewProjectionMatrix, 0, projectionMatrix, 0, viewMatrix, 0)
        val roomModelMatrix = FloatArray(16)
        Matrix.setIdentityM(roomModelMatrix, 0)
        Matrix.translateM(roomModelMatrix, 0, 0f, 0f, 0f) // Must match drawRoom()
        val annotationMvpMatrix = FloatArray(16)
        Matrix.multiplyMM(annotationMvpMatrix, 0, viewProjectionMatrix, 0, roomModelMatrix, 0)
        GLES20.glUniformMatrix4fv(rectMvpMatrixHandle, 1, false, annotationMvpMatrix, 0)

        for (annotation in annotations) {
            val points = try {
                // Parse as a nested numeric list to avoid Gson constructing FloatArray directly
                val raw: List<List<Number>> = Gson().fromJson(
                    annotation.pointsJson,
                    object : com.google.gson.reflect.TypeToken<List<List<Number>>>() {}.type
                )
                raw.map { coords ->
                    val x = coords.getOrNull(0)?.toFloat() ?: 0f
                    val y = coords.getOrNull(1)?.toFloat() ?: 0f
                    val z = coords.getOrNull(2)?.toFloat() ?: 0f
                    floatArrayOf(x, y, z)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                continue
            }

            // We expect exactly 4 corners for a rectangle
            if (points.size != 4) continue

            // Use the 4 corners directly as a rectangle (no convex hull needed)
            val ordered3D = FloatArray(points.size * 3)
            var dst = 0
            for (point in points) {
                ordered3D[dst++] = point[0]
                ordered3D[dst++] = point[1]
                ordered3D[dst++] = point[2]
            }

            val vertexBuffer = ByteBuffer.allocateDirect(ordered3D.size * 4).run {
                order(ByteOrder.nativeOrder())
                asFloatBuffer().apply {
                    put(ordered3D)
                    position(0)
                }
            }

            // Set the color based on annotation type (semi-transparent)
            val color = when (annotation.type) {
                "Spray Area" -> floatArrayOf(0.0f, 1.0f, 0.0f, 0.8f)  // Bright green
                "Sand Area" -> floatArrayOf(1.0f, 0.65f, 0.0f, 0.8f)  // Bright orange
                "Obstacle" -> floatArrayOf(1.0f, 0.0f, 0.0f, 0.8f)    // Bright red
                else -> floatArrayOf(1.0f, 1.0f, 0.0f, 0.8f)          // Bright yellow
            }

            // Pass uniform color
            GLES20.glUniform4fv(rectColorHandle, 1, color, 0)

            // Set up vertex positions
            GLES20.glEnableVertexAttribArray(rectPositionHandle)
            GLES20.glVertexAttribPointer(rectPositionHandle, 3, GLES20.GL_FLOAT, false, 0, vertexBuffer)

            // Draw boundary (4 corners as a rectangle)
            GLES20.glLineWidth(3.0f)
            GLES20.glDrawArrays(GLES20.GL_LINE_LOOP, 0, 4)
            
            // Draw filled rectangle (using triangle fan for 4 corners)
            val fillColor = color.copyOf().apply { this[3] = 0.5f }
            GLES20.glUniform4fv(rectColorHandle, 1, fillColor, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_FAN, 0, 4)
        }

        // Clean up OpenGL state
        GLES20.glDisableVertexAttribArray(rectPositionHandle)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        // Re-enable depth testing for subsequent draws
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        // Re-enable face culling for subsequent draws
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    // --------------------- Geometry helpers ---------------------

    private data class Plane(val origin: FloatArray, val normal: FloatArray, val tangent: FloatArray, val bitangent: FloatArray)

    private data class ProjectionResult(
        val points3D: List<FloatArray>,
        val xy: List<Pair<Float, Float>>
    )

    private fun computeSupportPlane(points: List<FloatArray>): Plane? {
        if (points.size < 3) return null
        val centroid = FloatArray(3)
        for (p in points) {
            centroid[0] += p[0]; centroid[1] += p[1]; centroid[2] += p[2]
        }
        val invN = 1f / points.size
        centroid[0] *= invN; centroid[1] *= invN; centroid[2] *= invN

        // Find farthest from centroid as primary axis
        var i1 = 0; var maxD = -1f
        for (i in points.indices) {
            val dx = points[i][0] - centroid[0]
            val dy = points[i][1] - centroid[1]
            val dz = points[i][2] - centroid[2]
            val d = dx*dx + dy*dy + dz*dz
            if (d > maxD) { maxD = d; i1 = i }
        }
        val v1 = floatArrayOf(points[i1][0] - centroid[0], points[i1][1] - centroid[1], points[i1][2] - centroid[2])
        normalizeInPlace(v1)

        // Find point maximizing area w.r.t v1 (farthest from line)
        var i2 = -1; var maxH = -1f
        for (i in points.indices) {
            val vx = points[i][0] - centroid[0]
            val vy = points[i][1] - centroid[1]
            val vz = points[i][2] - centroid[2]
            val proj = vx*v1[0] + vy*v1[1] + vz*v1[2]
            val rx = vx - proj*v1[0]
            val ry = vy - proj*v1[1]
            val rz = vz - proj*v1[2]
            val h = rx*rx + ry*ry + rz*rz
            if (h > maxH) { maxH = h; i2 = i }
        }
        if (i2 == -1) return null
        val v2 = floatArrayOf(points[i2][0] - centroid[0], points[i2][1] - centroid[1], points[i2][2] - centroid[2])
        // Normal from cross(v1, v2)
        val n = cross(v1, v2)
        if (length(n) < 1e-5f) return null
        normalizeInPlace(n)

        // Build tangent basis orthogonal to normal
        // t = normalize(v1 - (v1·n)n)
        val dot1 = v1[0]*n[0] + v1[1]*n[1] + v1[2]*n[2]
        val t = floatArrayOf(v1[0] - dot1*n[0], v1[1] - dot1*n[1], v1[2] - dot1*n[2])
        if (length(t) < 1e-6f) {
            // pick arbitrary axis not parallel to n
            val a = if (Math.abs(n[0]) < 0.9f) floatArrayOf(1f,0f,0f) else floatArrayOf(0f,1f,0f)
            val tmp = cross(n, a)
            normalizeInPlace(tmp)
            t[0] = tmp[0]; t[1] = tmp[1]; t[2] = tmp[2]
        } else normalizeInPlace(t)
        val b = cross(n, t)
        normalizeInPlace(b)
        return Plane(centroid, n, t, b)
    }

    private fun projectPointsToPlane(points: List<FloatArray>, plane: Plane): ProjectionResult {
        val xy = ArrayList<Pair<Float, Float>>(points.size)
        for (p in points) {
            val rx = p[0] - plane.origin[0]
            val ry = p[1] - plane.origin[1]
            val rz = p[2] - plane.origin[2]
            val u = rx*plane.tangent[0] + ry*plane.tangent[1] + rz*plane.tangent[2]
            val v = rx*plane.bitangent[0] + ry*plane.bitangent[1] + rz*plane.bitangent[2]
            xy.add(Pair(u, v))
        }
        return ProjectionResult(points, xy)
    }

    private fun convexHull2D(points: List<Pair<Float, Float>>): List<Int> {
        if (points.size <= 2) return points.indices.toList()
        val idx = points.indices.sortedWith(compareBy({ points[it].first }, { points[it].second }))
        val lower = ArrayList<Int>()
        for (i in idx) {
            while (lower.size >= 2 && crossZ(points[lower[lower.size - 2]], points[lower[lower.size - 1]], points[i]) <= 0f) {
                lower.removeAt(lower.size - 1)
            }
            lower.add(i)
        }
        val upper = ArrayList<Int>()
        for (i in idx.asReversed()) {
            while (upper.size >= 2 && crossZ(points[upper[upper.size - 2]], points[upper[upper.size - 1]], points[i]) <= 0f) {
                upper.removeAt(upper.size - 1)
            }
            upper.add(i)
        }
        lower.removeAt(lower.size - 1)
        upper.removeAt(upper.size - 1)
        return lower + upper
    }

    private fun crossZ(a: Pair<Float, Float>, b: Pair<Float, Float>, c: Pair<Float, Float>): Float {
        val abx = b.first - a.first
        val aby = b.second - a.second
        val acx = c.first - a.first
        val acy = c.second - a.second
        return abx * acy - aby * acx
    }

    private fun cross(a: FloatArray, b: FloatArray): FloatArray {
        return floatArrayOf(
            a[1]*b[2] - a[2]*b[1],
            a[2]*b[0] - a[0]*b[2],
            a[0]*b[1] - a[1]*b[0]
        )
    }

    private fun length(v: FloatArray): Float {
        return kotlin.math.sqrt(v[0]*v[0] + v[1]*v[1] + v[2]*v[2])
    }

    private fun normalizeInPlace(v: FloatArray) {
        val len = length(v)
        if (len > 1e-8f) { v[0] /= len; v[1] /= len; v[2] /= len }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        this.width = width
        this.height = height
        
        val ratio: Float = width.toFloat() / height.toFloat()
        
        // Adjust projection for both portrait and landscape
        if (width > height) {
            // Landscape: wider view horizontally
            isPortrait = false
            Matrix.frustumM(projectionMatrix, 0, -ratio, ratio, -1f, 1f, 3f, 20f)
        } else {
            // Portrait: wider view vertically
            isPortrait = true
            Matrix.frustumM(projectionMatrix, 0, -1f, 1f, -1f/ratio, 1f/ratio, 3f, 20f)
        }
    }


    fun unproject(x: Float, y: Float): FloatArray? {
        val viewport = intArrayOf(0, 0, width, height)
        val nearPoint = FloatArray(4)
        val successNear = android.opengl.GLU.gluUnProject(
            x,
            height - y,
            0f,
            viewMatrix,
            0,
            projectionMatrix,
            0,
            viewport,
            0,
            nearPoint,
            0
        )

        val farPoint = FloatArray(4)
        val successFar = android.opengl.GLU.gluUnProject(
            x,
            height - y,
            1f,
            viewMatrix,
            0,
            projectionMatrix,
            0,
            viewport,
            0,
            farPoint,
            0
        )

        if (successNear == GLES20.GL_TRUE && successFar == GLES20.GL_TRUE) {
            val nearW = nearPoint[3]
            val farW = farPoint[3]
            if (nearW == 0f || farW == 0f) return null

            val rayStart = floatArrayOf(
                nearPoint[0] / nearW,
                nearPoint[1] / nearW,
                nearPoint[2] / nearW
            )
            val rayEnd = floatArrayOf(
                farPoint[0] / farW,
                farPoint[1] / farW,
                farPoint[2] / farW
            )
            return findClosestPointToRay(rayStart, rayEnd)
        }
        return null
    }

    private fun findClosestPointToRay(rayStartWorld: FloatArray, rayEndWorld: FloatArray): FloatArray? {
        val currentModel = model ?: return null

        try {
            // The ray is in World Space, but the model's vertices are in Model Space.
            // We need to transform the ray into Model Space to find the intersection.
            val invModelMatrix = FloatArray(16)
            // The room's model matrix is calculated in drawRoom(), so we use the same transformation here.
            val roomModelMatrix = FloatArray(16)
            Matrix.setIdentityM(roomModelMatrix, 0)
            Matrix.translateM(roomModelMatrix, 0, 0f, -1.0f, 2.5f) // This must match drawRoom()

            if (!Matrix.invertM(invModelMatrix, 0, roomModelMatrix, 0)) {
                return null // Failed to invert matrix
            }

            val rayStartModel = FloatArray(4)
            val rayEndModel = FloatArray(4)
            Matrix.multiplyMV(rayStartModel, 0, invModelMatrix, 0, floatArrayOf(rayStartWorld[0], rayStartWorld[1], rayStartWorld[2], 1.0f), 0)
            Matrix.multiplyMV(rayEndModel, 0, invModelMatrix, 0, floatArrayOf(rayEndWorld[0], rayEndWorld[1], rayEndWorld[2], 1.0f), 0)

            val rayStart = floatArrayOf(rayStartModel[0], rayStartModel[1], rayStartModel[2])
            val rayEnd = floatArrayOf(rayEndModel[0], rayEndModel[1], rayEndModel[2])

            var bestScore = Float.MAX_VALUE
            var closestPointModel: FloatArray? = null
            val vertexBuffer = currentModel.vertexData.asReadOnlyBuffer().asFloatBuffer()
            val vertexCount = min(currentModel.vertexCount, vertexBuffer.remaining() / (PlyModel.STRIDE / 4))
            val strideFloats = PlyModel.STRIDE / 4

            val rayDir = floatArrayOf(rayEnd[0] - rayStart[0], rayEnd[1] - rayStart[1], rayEnd[2] - rayStart[2])
            val rayLengthSq = rayDir[0] * rayDir[0] + rayDir[1] * rayDir[1] + rayDir[2] * rayDir[2]

            for (i in 0 until vertexCount) {
                val offset = i * strideFloats
                if (offset + 2 >= vertexBuffer.remaining()) break

                vertexBuffer.position(offset)
                val pointX = vertexBuffer.get()
                val pointY = vertexBuffer.get()
                val pointZ = vertexBuffer.get()
                val pointModel = floatArrayOf(pointX, pointY, pointZ)

                val pointVec = floatArrayOf(pointModel[0] - rayStart[0], pointModel[1] - rayStart[1], pointModel[2] - rayStart[2])
                val distSqToCamera = pointVec[0] * pointVec[0] + pointVec[1] * pointVec[1] + pointVec[2] * pointVec[2]

                val dot = pointVec[0] * rayDir[0] + pointVec[1] * rayDir[1] + pointVec[2] * rayDir[2]
                val projectionLength = if (rayLengthSq > 0) dot / rayLengthSq else 0f

                val closestPointOnRay = floatArrayOf(
                    rayStart[0] + projectionLength * rayDir[0],
                    rayStart[1] + projectionLength * rayDir[1],
                    rayStart[2] + projectionLength * rayDir[2]
                )

                val distSqToRay = (pointModel[0] - closestPointOnRay[0]).let { it * it } +
                        (pointModel[1] - closestPointOnRay[1]).let { it * it } +
                        (pointModel[2] - closestPointOnRay[2]).let { it * it }

                val score = distSqToRay * (1.0f + sqrt(distSqToCamera) * 0.1f)

                if (score < bestScore) {
                    bestScore = score
                    closestPointModel = pointModel
                }
            }

            // Return the closest point in Model Space
            return closestPointModel
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    // ------------- Public helpers for plane picking and intersection -------------

    data class SimplePlane(val origin: FloatArray, val normal: FloatArray)

    fun getWorldRay(x: Float, y: Float): Pair<FloatArray, FloatArray>? {
        val viewport = intArrayOf(0, 0, width, height)
        val nearPoint = FloatArray(4)
        val farPoint = FloatArray(4)
        val okNear = android.opengl.GLU.gluUnProject(x, height - y, 0f, viewMatrix, 0, projectionMatrix, 0, viewport, 0, nearPoint, 0)
        val okFar = android.opengl.GLU.gluUnProject(x, height - y, 1f, viewMatrix, 0, projectionMatrix, 0, viewport, 0, farPoint, 0)
        if (okNear != GLES20.GL_TRUE || okFar != GLES20.GL_TRUE) return null
        val nw = nearPoint[3]; val fw = farPoint[3]
        if (nw == 0f || fw == 0f) return null
        val rayStart = floatArrayOf(nearPoint[0] / nw, nearPoint[1] / nw, nearPoint[2] / nw)
        val rayEnd = floatArrayOf(farPoint[0] / fw, farPoint[1] / fw, farPoint[2] / fw)
        return Pair(rayStart, rayEnd)
    }

    private fun worldToModelRay(rayStartWorld: FloatArray, rayEndWorld: FloatArray): Pair<FloatArray, FloatArray>? {
        val roomModelMatrix = FloatArray(16)
        Matrix.setIdentityM(roomModelMatrix, 0)
        Matrix.translateM(roomModelMatrix, 0, 0f, 0f, 0f)
        val invModel = FloatArray(16)
        if (!Matrix.invertM(invModel, 0, roomModelMatrix, 0)) return null
        val s4 = floatArrayOf(rayStartWorld[0], rayStartWorld[1], rayStartWorld[2], 1f)
        val e4 = floatArrayOf(rayEndWorld[0], rayEndWorld[1], rayEndWorld[2], 1f)
        val sm = FloatArray(4); val em = FloatArray(4)
        Matrix.multiplyMV(sm, 0, invModel, 0, s4, 0)
        Matrix.multiplyMV(em, 0, invModel, 0, e4, 0)
        return Pair(floatArrayOf(sm[0], sm[1], sm[2]), floatArrayOf(em[0], em[1], em[2]))
    }

    fun pickPlaneAtScreen(x: Float, y: Float): SimplePlane? {
        val rayWorld = getWorldRay(x, y) ?: return null
        val rayModel = worldToModelRay(rayWorld.first, rayWorld.second) ?: return null

        val hitPoint = findClosestPointInModelToRay(rayModel.first, rayModel.second) ?: return null
        val neighbors = gatherNeighbors(hitPoint, radius = 0.1f, maxCount = 800)
        if (neighbors.size < 3) return null
        val plane = ransacPlane(neighbors, iterations = 200, threshold = 0.01f) ?: return null
        // Ensure normal points towards camera (optional)
        val camDir = floatArrayOf(0f, 0f, -1f) // Approx camera forward in view space; skip strictness
        return SimplePlane(plane.origin, plane.normal)
    }

    fun intersectScreenWithPlane(x: Float, y: Float, plane: SimplePlane): FloatArray? {
        val rayWorld = getWorldRay(x, y) ?: return null
        val rayModel = worldToModelRay(rayWorld.first, rayWorld.second) ?: return null
        return intersectModelRayWithPlane(rayModel.first, rayModel.second, plane.origin, plane.normal)
    }

    private fun findClosestPointInModelToRay(rayStart: FloatArray, rayEnd: FloatArray): FloatArray? {
        val currentModel = model ?: return null
        val vertexBuffer = currentModel.vertexData.asReadOnlyBuffer().asFloatBuffer()
        val strideFloats = PlyModel.STRIDE / 4
        val count = kotlin.math.min(currentModel.vertexCount, vertexBuffer.remaining() / strideFloats)
        val dir = floatArrayOf(rayEnd[0] - rayStart[0], rayEnd[1] - rayStart[1], rayEnd[2] - rayStart[2])
        val dirLen2 = dir[0]*dir[0] + dir[1]*dir[1] + dir[2]*dir[2]
        var bestScore = Float.MAX_VALUE
        var best: FloatArray? = null
        for (i in 0 until count) {
            val off = i * strideFloats
            if (off + 2 >= vertexBuffer.remaining()) break
            vertexBuffer.position(off)
            val px = vertexBuffer.get(); val py = vertexBuffer.get(); val pz = vertexBuffer.get()
            val vx = px - rayStart[0]; val vy = py - rayStart[1]; val vz = pz - rayStart[2]
            val t = if (dirLen2 > 0f) (vx*dir[0] + vy*dir[1] + vz*dir[2]) / dirLen2 else 0f
            val cx = rayStart[0] + t*dir[0]; val cy = rayStart[1] + t*dir[1]; val cz = rayStart[2] + t*dir[2]
            val dx = px - cx; val dy = py - cy; val dz = pz - cz
            val d2 = dx*dx + dy*dy + dz*dz
            if (d2 < bestScore) { bestScore = d2; best = floatArrayOf(px, py, pz) }
        }
        return best
    }

    private fun gatherNeighbors(center: FloatArray, radius: Float, maxCount: Int): List<FloatArray> {
        val currentModel = model ?: return emptyList()
        val out = ArrayList<FloatArray>(maxCount)
        val r2 = radius * radius
        val vertexBuffer = currentModel.vertexData.asReadOnlyBuffer().asFloatBuffer()
        val strideFloats = PlyModel.STRIDE / 4
        val count = kotlin.math.min(currentModel.vertexCount, vertexBuffer.remaining() / strideFloats)
        for (i in 0 until count) {
            if (out.size >= maxCount) break
            val off = i * strideFloats
            if (off + 2 >= vertexBuffer.remaining()) break
            vertexBuffer.position(off)
            val px = vertexBuffer.get(); val py = vertexBuffer.get(); val pz = vertexBuffer.get()
            val dx = px - center[0]; val dy = py - center[1]; val dz = pz - center[2]
            if (dx*dx + dy*dy + dz*dz <= r2) out.add(floatArrayOf(px, py, pz))
        }
        return out
    }

    private fun ransacPlane(points: List<FloatArray>, iterations: Int, threshold: Float): SimplePlane? {
        if (points.size < 3) return null
        val rnd = java.util.Random(0)
        var bestInliers = 0
        var bestOrigin: FloatArray? = null
        var bestNormal: FloatArray? = null
        for (it in 0 until iterations) {
            val a = points[rnd.nextInt(points.size)]
            val b = points[rnd.nextInt(points.size)]
            val c = points[rnd.nextInt(points.size)]
            val ab = floatArrayOf(b[0]-a[0], b[1]-a[1], b[2]-a[2])
            val ac = floatArrayOf(c[0]-a[0], c[1]-a[1], c[2]-a[2])
            val n = cross(ab, ac)
            val len = length(n)
            if (len < 1e-6f) continue
            n[0]/=len; n[1]/=len; n[2]/=len
            var inliers = 0
            for (p in points) {
                val dist = Math.abs((p[0]-a[0])*n[0] + (p[1]-a[1])*n[1] + (p[2]-a[2])*n[2]).toFloat()
                if (dist < threshold) inliers++
            }
            if (inliers > bestInliers) {
                bestInliers = inliers
                bestOrigin = a
                bestNormal = n.copyOf()
            }
        }
        if (bestOrigin == null || bestNormal == null) return null
        return SimplePlane(bestOrigin!!, bestNormal!!)
    }

    private fun intersectModelRayWithPlane(rayStart: FloatArray, rayEnd: FloatArray, origin: FloatArray, normal: FloatArray): FloatArray? {
        val dir = floatArrayOf(rayEnd[0]-rayStart[0], rayEnd[1]-rayStart[1], rayEnd[2]-rayStart[2])
        val denom = dir[0]*normal[0] + dir[1]*normal[1] + dir[2]*normal[2]
        if (Math.abs(denom) < 1e-6) return null
        val dx = origin[0]-rayStart[0]; val dy = origin[1]-rayStart[1]; val dz = origin[2]-rayStart[2]
        val t = (dx*normal[0] + dy*normal[1] + dz*normal[2]) / denom
        if (t < 0f) return null
        return floatArrayOf(rayStart[0]+t*dir[0], rayStart[1]+t*dir[1], rayStart[2]+t*dir[2])
    }

}

