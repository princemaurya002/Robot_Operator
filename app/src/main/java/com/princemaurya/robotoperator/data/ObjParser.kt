package com.princemaurya.robotoperator.data

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer

// A simple data class to hold the parsed data
data class ObjModel(
    val vertexBuffer: FloatBuffer,
    val indexBuffer: ShortBuffer,
    val indexCount: Int
)

object ObjParser {
    fun parse(context: Context, fileName: String): ObjModel {
        val inputStream = context.assets.open(fileName)
        val reader = BufferedReader(InputStreamReader(inputStream))

        val vertices = mutableListOf<Float>()
        val colors = mutableListOf<Float>()
        val faces = mutableListOf<Short>()

        // Read the file line by line
        reader.forEachLine { line ->
            val parts = line.split(" ")
            when (parts[0]) {
                // "v" lines contain vertex position and color
                "v" -> {
                    vertices.add(parts[1].toFloat()) // x
                    vertices.add(parts[2].toFloat()) // y
                    vertices.add(parts[3].toFloat()) // z
                    colors.add(parts[4].toFloat())   // r
                    colors.add(parts[5].toFloat())   // g
                    colors.add(parts[6].toFloat())   // b
                }
                // "f" lines contain face indices
                "f" -> {
                    // --- THIS IS THE FIX ---
                    // We now convert the result of the subtraction back to a Short.
                    faces.add((parts[1].split("/")[0].toShort() - 1).toShort())
                    faces.add((parts[2].split("/")[0].toShort() - 1).toShort())
                    faces.add((parts[3].split("/")[0].toShort() - 1).toShort())
                }
            }
        }
        reader.close()

        // Combine position and color data into one interleaved buffer
        val vertexCount = vertices.size / 3
        val combinedBuffer = ByteBuffer.allocateDirect(vertexCount * 7 * 4) // 7 floats per vertex (x,y,z, r,g,b,a)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()

        for (i in 0 until vertexCount) {
            combinedBuffer.put(vertices[i * 3])
            combinedBuffer.put(vertices[i * 3 + 1])
            combinedBuffer.put(vertices[i * 3 + 2])
            combinedBuffer.put(colors[i * 3])
            combinedBuffer.put(colors[i * 3 + 1])
            combinedBuffer.put(colors[i * 3 + 2])
            combinedBuffer.put(1.0f) // Alpha
        }
        combinedBuffer.position(0)

        val indexBuffer = ByteBuffer.allocateDirect(faces.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer()
        indexBuffer.put(faces.toShortArray()).position(0)

        return ObjModel(combinedBuffer, indexBuffer, faces.size)
    }
}