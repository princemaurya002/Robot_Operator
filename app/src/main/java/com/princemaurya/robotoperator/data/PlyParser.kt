package com.princemaurya.robotoperator.data

import android.content.Context
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.Channels

class PlyParser {
    fun parse(context: Context, fileName: String): PlyModel {
        context.assets.open(fileName).use { inputStream ->
            return parseInputStream(inputStream)
        }
    }

    private fun parseInputStream(inputStream: InputStream): PlyModel {
        val headerLines = readHeader(inputStream)
        var vertexCount = 0
        var isBinary = false

        headerLines.forEach { line ->
            when {
                line.startsWith("element vertex") -> vertexCount = line.split(" ")[2].toInt()
                line.startsWith("format binary_little_endian") -> isBinary = true
            }
        }

        if (!isBinary || vertexCount == 0) {
            throw Exception("PLY file must be binary_little_endian and have vertices.")
        }

        val vertexDataSize = vertexCount * 16 // 16 bytes per vertex
        val vertexData = ByteBuffer.allocateDirect(vertexDataSize).apply {
            order(ByteOrder.LITTLE_ENDIAN)
        }

        // --- THIS IS THE FIX ---
        // This new logic uses a Channel to read directly from the input stream
        // into our memory buffer. It is the most efficient and reliable way to
        // ensure the entire file is loaded, preventing the IndexOutOfBoundsException.
        val channel = Channels.newChannel(inputStream)
        while (vertexData.hasRemaining()) {
            channel.read(vertexData)
        }
        vertexData.position(0) // Rewind buffer for reading

        return PlyModel(vertexCount, vertexData)
    }

    private fun readHeader(inputStream: InputStream): List<String> {
        val headerLines = mutableListOf<String>()
        val stringBuilder = StringBuilder()
        while (true) {
            val byte = inputStream.read()
            if (byte == -1) break
            val char = byte.toChar()
            stringBuilder.append(char)
            if (char == '\n') {
                val line = stringBuilder.toString().trim()
                headerLines.add(line)
                if (line == "end_header") break
                stringBuilder.clear()
            }
        }
        return headerLines
    }
}