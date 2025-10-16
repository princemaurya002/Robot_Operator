package com.princemaurya.robotoperator.data

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

object Cube {
    private val vertices = floatArrayOf(
        // Front face
        -1.0f, -1.0f, 1.0f,
        1.0f, -1.0f, 1.0f,
        1.0f, 1.0f, 1.0f,
        -1.0f, 1.0f, 1.0f,
        // Back face
        -1.0f, -1.0f, -1.0f,
        -1.0f, 1.0f, -1.0f,
        1.0f, 1.0f, -1.0f,
        1.0f, -1.0f, -1.0f,
        // ... (vertices for other faces to draw with GL_TRIANGLES)
    )

    private val indices = shortArrayOf(
        0, 1, 2, 0, 2, 3, // Front face
        4, 5, 6, 4, 6, 7, // Back face
        4, 0, 3, 4, 3, 5, // Left face
        7, 6, 2, 7, 2, 1, // Right face
        3, 2, 6, 3, 6, 5, // Top face
        4, 7, 1, 4, 1, 0  // Bottom face
    )

    val vertexBuffer: FloatBuffer =
        ByteBuffer.allocateDirect(vertices.size * 4).run {
            order(ByteOrder.nativeOrder())
            asFloatBuffer().apply {
                put(vertices)
                position(0)
            }
        }

    val drawOrderBuffer =
        ByteBuffer.allocateDirect(indices.size * 2).run {
            order(ByteOrder.nativeOrder())
            asShortBuffer().apply {
                put(indices)
                position(0)
            }
        }
}