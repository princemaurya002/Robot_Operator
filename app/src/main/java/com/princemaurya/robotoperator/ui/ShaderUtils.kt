package com.princemaurya.robotoperator.ui // Use your correct package name

import android.content.Context
import android.opengl.GLES20
import java.io.BufferedReader
import java.io.InputStreamReader

object ShaderUtils {

    fun readShaderFileFromRawResource(context: Context, resourceId: Int): String {
        val inputStream = context.resources.openRawResource(resourceId)
        val inputStreamReader = InputStreamReader(inputStream)
        val bufferedReader = BufferedReader(inputStreamReader)

        var nextLine: String?
        val body = StringBuilder()

        try {
            while (bufferedReader.readLine().also { nextLine = it } != null) {
                body.append(nextLine)
                body.append('\n')
            }
        } catch (e: Exception) {
            return ""
        }
        return body.toString()
    }

    fun createProgram(vertexShaderCode: String, fragmentShaderCode: String): Int {
        val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, vertexShaderCode)
        val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentShaderCode)

        // Create an empty OpenGL ES Program and get its ID
        return GLES20.glCreateProgram().also { programId ->
            // Attach the shaders to the program
            GLES20.glAttachShader(programId, vertexShader)
            GLES20.glAttachShader(programId, fragmentShader)

            // Link the program, which combines the shaders
            GLES20.glLinkProgram(programId)
        }
    }

    private fun loadShader(type: Int, shaderCode: String): Int {
        // Create a shader object (vertex or fragment) and get its ID
        return GLES20.glCreateShader(type).also { shaderId ->
            // Add the source code to the shader and compile it
            GLES20.glShaderSource(shaderId, shaderCode)
            GLES20.glCompileShader(shaderId)
        }
    }
}