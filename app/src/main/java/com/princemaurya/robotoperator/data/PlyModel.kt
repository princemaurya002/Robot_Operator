package com.princemaurya.robotoperator.data

import java.nio.ByteBuffer

data class PlyModel(
    val vertexCount: Int,
    val vertexData: ByteBuffer
) {
    companion object {
        const val COORDS_PER_VERTEX = 3
        const val COLORS_PER_VERTEX = 3
        // Stride is 16 bytes: 3 floats for position (12 bytes) + 3 uchars for color & 1 padding byte (4 bytes)
        const val STRIDE = 16
    }
}