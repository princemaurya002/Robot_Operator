package com.princemaurya.robotoperator.ui

import android.opengl.GLES20
import android.opengl.Matrix
import com.princemaurya.robotoperator.data.Geometry
import com.princemaurya.robotoperator.data.Robot
import com.princemaurya.robotoperator.data.RobotLink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders a robot model using simplified geometry with enhanced visuals
 */
class RobotRenderer {
    
    // Vibrant color palette - each part gets unique color
    private val colorPalette = mapOf(
        // Base colors
        "base" to floatArrayOf(0.15f, 0.15f, 0.3f, 1.0f),           // Deep navy
        "base_link" to floatArrayOf(0.2f, 0.2f, 0.35f, 1.0f),       // Slightly lighter navy
        
        // Joint colors - bright and distinct
        "joint1" to floatArrayOf(1.0f, 0.3f, 0.15f, 1.0f),          // Bright orange
        "joint2" to floatArrayOf(0.95f, 0.15f, 0.4f, 1.0f),         // Hot pink
        "joint3" to floatArrayOf(0.85f, 0.5f, 0.15f, 1.0f),         // Amber
        "joint4" to floatArrayOf(1.0f, 0.2f, 0.6f, 1.0f),           // Rose
        "joint5" to floatArrayOf(0.9f, 0.4f, 0.1f, 1.0f),           // Burnt orange
        "joint6" to floatArrayOf(1.0f, 0.25f, 0.3f, 1.0f),          // Coral
        
        // Link colors - rainbow spectrum
        "link1" to floatArrayOf(0.85f, 0.2f, 0.5f, 1.0f),           // Magenta
        "link2" to floatArrayOf(0.3f, 0.85f, 0.4f, 1.0f),           // Lime green
        "link3" to floatArrayOf(0.2f, 0.7f, 0.95f, 1.0f),           // Cyan
        "link4" to floatArrayOf(0.7f, 0.3f, 0.9f, 1.0f),            // Purple
        "link5" to floatArrayOf(0.95f, 0.6f, 0.2f, 1.0f),           // Orange
        "link6" to floatArrayOf(0.2f, 0.9f, 0.7f, 1.0f),            // Turquoise
        
        // End effector colors
        "end_effector" to floatArrayOf(0.95f, 0.85f, 0.1f, 1.0f),   // Bright yellow
        "gripper" to floatArrayOf(0.95f, 0.75f, 0.15f, 1.0f),       // Golden yellow
        "tool" to floatArrayOf(1.0f, 0.9f, 0.2f, 1.0f),             // Lemon yellow
        
        // Default fallback
        "default" to floatArrayOf(0.5f, 0.5f, 0.7f, 1.0f)           // Gray-blue
    )
    
    /**
     * Draw the robot using the provided shader program with enhanced colors
     */
    fun drawRobot(
        robot: Robot,
        programId: Int,
        mvpMatrixHandle: Int,
        positionHandle: Int,
        colorHandle: Int,
        viewProjectionMatrix: FloatArray
    ) {
        GLES20.glUseProgram(programId)
        
        // Enable smooth shading
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        
        // Draw each link with appropriate color
        for ((linkName, link) in robot.links) {
            if (link.visualGeometry != null) {
                val linkTransform = robot.getLinkTransform(linkName)
                val linkOriginTransform = link.origin.toMatrix()
                
                // Combine transforms
                val combinedTransform = FloatArray(16)
                Matrix.multiplyMM(combinedTransform, 0, linkTransform, 0, linkOriginTransform, 0)
                
                val mvpMatrix = FloatArray(16)
                Matrix.multiplyMM(mvpMatrix, 0, viewProjectionMatrix, 0, combinedTransform, 0)
                
                GLES20.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0)
                
                // Get unique color for each part based on its name
                val color = getColorForPart(linkName)
                
                // Set color with slight brightness variation for depth
                GLES20.glDisableVertexAttribArray(colorHandle)
                GLES20.glVertexAttrib4fv(colorHandle, color, 0)
                
                // Draw the geometry
                drawGeometry(link.visualGeometry, positionHandle)
            }
        }
        
        GLES20.glDisable(GLES20.GL_BLEND)
    }
    
    /**
     * Get unique color for each robot part based on its name
     */
    private fun getColorForPart(partName: String): FloatArray {
        val lowerName = partName.lowercase()
        
        // Try exact match first
        colorPalette[lowerName]?.let { return it }
        
        // Try pattern matching for numbered parts
        for ((key, color) in colorPalette) {
            if (lowerName.contains(key)) {
                return color
            }
        }
        
        // Extract numbers from name for dynamic coloring
        val numberMatch = Regex("\\d+").find(lowerName)
        if (numberMatch != null) {
            val number = numberMatch.value.toIntOrNull() ?: 0
            
            // Generate color based on number using HSV color wheel
            when {
                lowerName.contains("joint") -> {
                    return colorPalette["joint$number"] ?: generateJointColor(number)
                }
                lowerName.contains("link") -> {
                    return colorPalette["link$number"] ?: generateLinkColor(number)
                }
            }
        }
        
        // Fallback to default
        return colorPalette["default"]!!
    }
    
    /**
     * Generate unique color for joints based on index
     */
    private fun generateJointColor(index: Int): FloatArray {
        // Warm colors for joints (orange/red spectrum)
        val hue = (index * 30) % 60 // 0-60 degrees (red to yellow)
        return hsvToRgb(hue.toFloat(), 0.9f, 1.0f)
    }
    
    /**
     * Generate unique color for links based on index
     */
    private fun generateLinkColor(index: Int): FloatArray {
        // Cool colors for links (full spectrum)
        val hue = (index * 60) % 360 // Spread across color wheel
        return hsvToRgb(hue.toFloat(), 0.8f, 0.9f)
    }
    
    /**
     * Convert HSV to RGB color
     */
    private fun hsvToRgb(h: Float, s: Float, v: Float): FloatArray {
        val c = v * s
        val x = c * (1 - Math.abs(((h / 60) % 2) - 1))
        val m = v - c
        
        val (r, g, b) = when {
            h < 60 -> Triple(c, x, 0f)
            h < 120 -> Triple(x, c, 0f)
            h < 180 -> Triple(0f, c, x)
            h < 240 -> Triple(0f, x, c)
            h < 300 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        
        return floatArrayOf(r + m, g + m, b + m, 1.0f)
    }
    
    private fun drawGeometry(geometry: Geometry, positionHandle: Int) {
        when (geometry) {
            is Geometry.Box -> drawBox(geometry.size, positionHandle)
            is Geometry.Cylinder -> drawCylinder(geometry.radius, geometry.length, positionHandle)
            is Geometry.Sphere -> drawSphere(geometry.radius, positionHandle)
            is Geometry.Mesh -> {
                // For now, draw a simple box as placeholder for meshes
                drawBox(floatArrayOf(0.1f, 0.1f, 0.1f), positionHandle)
            }
        }
    }
    
    private fun drawBox(size: FloatArray, positionHandle: Int) {
        val halfX = size[0] / 2
        val halfY = size[1] / 2
        val halfZ = size[2] / 2
        
        // Box vertices (8 corners, 36 vertices for 12 triangles)
        val vertices = floatArrayOf(
            // Front face
            -halfX, -halfY, halfZ,
            halfX, -halfY, halfZ,
            halfX, halfY, halfZ,
            -halfX, -halfY, halfZ,
            halfX, halfY, halfZ,
            -halfX, halfY, halfZ,
            
            // Back face
            -halfX, -halfY, -halfZ,
            -halfX, halfY, -halfZ,
            halfX, halfY, -halfZ,
            -halfX, -halfY, -halfZ,
            halfX, halfY, -halfZ,
            halfX, -halfY, -halfZ,
            
            // Top face
            -halfX, halfY, -halfZ,
            -halfX, halfY, halfZ,
            halfX, halfY, halfZ,
            -halfX, halfY, -halfZ,
            halfX, halfY, halfZ,
            halfX, halfY, -halfZ,
            
            // Bottom face
            -halfX, -halfY, -halfZ,
            halfX, -halfY, -halfZ,
            halfX, -halfY, halfZ,
            -halfX, -halfY, -halfZ,
            halfX, -halfY, halfZ,
            -halfX, -halfY, halfZ,
            
            // Right face
            halfX, -halfY, -halfZ,
            halfX, halfY, -halfZ,
            halfX, halfY, halfZ,
            halfX, -halfY, -halfZ,
            halfX, halfY, halfZ,
            halfX, -halfY, halfZ,
            
            // Left face
            -halfX, -halfY, -halfZ,
            -halfX, -halfY, halfZ,
            -halfX, halfY, halfZ,
            -halfX, -halfY, -halfZ,
            -halfX, halfY, halfZ,
            -halfX, halfY, -halfZ
        )
        
        val vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4).run {
            order(ByteOrder.nativeOrder())
            asFloatBuffer().apply {
                put(vertices)
                position(0)
            }
        }
        
        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, vertexBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
    }
    
    private fun drawCylinder(radius: Float, length: Float, positionHandle: Int) {
        val segments = 32  // Increased from 16 for smoother appearance
        val vertices = mutableListOf<Float>()
        
        // Generate cylinder vertices
        for (i in 0 until segments) {
            val angle1 = (i * 2 * Math.PI / segments).toFloat()
            val angle2 = ((i + 1) * 2 * Math.PI / segments).toFloat()
            
            val x1 = radius * cos(angle1)
            val y1 = radius * sin(angle1)
            val x2 = radius * cos(angle2)
            val y2 = radius * sin(angle2)
            
            // Side face (two triangles)
            vertices.addAll(listOf(
                x1, y1, 0f,
                x2, y2, 0f,
                x2, y2, length,
                x1, y1, 0f,
                x2, y2, length,
                x1, y1, length
            ))
            
            // Bottom cap
            vertices.addAll(listOf(
                0f, 0f, 0f,
                x2, y2, 0f,
                x1, y1, 0f
            ))
            
            // Top cap
            vertices.addAll(listOf(
                0f, 0f, length,
                x1, y1, length,
                x2, y2, length
            ))
        }
        
        val vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4).run {
            order(ByteOrder.nativeOrder())
            asFloatBuffer().apply {
                put(vertices.toFloatArray())
                position(0)
            }
        }
        
        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, vertexBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertices.size / 3)
    }
    
    private fun drawSphere(radius: Float, positionHandle: Int) {
        val stacks = 20  // Increased from 10 for smoother appearance
        val slices = 20  // Increased from 10 for smoother appearance
        val vertices = mutableListOf<Float>()
        
        for (i in 0 until stacks) {
            val lat1 = (Math.PI * i / stacks - Math.PI / 2).toFloat()
            val lat2 = (Math.PI * (i + 1) / stacks - Math.PI / 2).toFloat()
            
            for (j in 0 until slices) {
                val lon1 = (2 * Math.PI * j / slices).toFloat()
                val lon2 = (2 * Math.PI * (j + 1) / slices).toFloat()
                
                val x1 = radius * cos(lat1) * cos(lon1)
                val y1 = radius * cos(lat1) * sin(lon1)
                val z1 = radius * sin(lat1)
                
                val x2 = radius * cos(lat1) * cos(lon2)
                val y2 = radius * cos(lat1) * sin(lon2)
                val z2 = radius * sin(lat1)
                
                val x3 = radius * cos(lat2) * cos(lon2)
                val y3 = radius * cos(lat2) * sin(lon2)
                val z3 = radius * sin(lat2)
                
                val x4 = radius * cos(lat2) * cos(lon1)
                val y4 = radius * cos(lat2) * sin(lon1)
                val z4 = radius * sin(lat2)
                
                vertices.addAll(listOf(
                    x1, y1, z1,
                    x2, y2, z2,
                    x3, y3, z3,
                    x1, y1, z1,
                    x3, y3, z3,
                    x4, y4, z4
                ))
            }
        }
        
        val vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4).run {
            order(ByteOrder.nativeOrder())
            asFloatBuffer().apply {
                put(vertices.toFloatArray())
                position(0)
            }
        }
        
        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, vertexBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertices.size / 3)
    }
}
