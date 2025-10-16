package com.princemaurya.robotoperator.data

import android.opengl.Matrix

/**
 * Represents a robot link with its geometry and transform
 */
data class RobotLink(
    val name: String,
    val visualGeometry: Geometry?,
    val collisionGeometry: Geometry?,
    val origin: Transform = Transform()
)

/**
 * Represents a robot joint connecting two links
 */
data class RobotJoint(
    val name: String,
    val type: JointType,
    val parentLink: String,
    val childLink: String,
    val origin: Transform = Transform(),
    val axis: FloatArray = floatArrayOf(0f, 0f, 1f),
    val lowerLimit: Float = -Float.MAX_VALUE,
    val upperLimit: Float = Float.MAX_VALUE,
    var currentAngle: Float = 0f // Current joint angle in radians
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as RobotJoint
        return name == other.name
    }

    override fun hashCode(): Int = name.hashCode()
}

enum class JointType {
    REVOLUTE,
    PRISMATIC,
    FIXED,
    CONTINUOUS
}

/**
 * Represents geometry (mesh, box, cylinder, sphere)
 */
sealed class Geometry {
    data class Mesh(val filename: String, val scale: FloatArray = floatArrayOf(1f, 1f, 1f)) : Geometry()
    data class Box(val size: FloatArray) : Geometry() // [x, y, z]
    data class Cylinder(val radius: Float, val length: Float) : Geometry()
    data class Sphere(val radius: Float) : Geometry()
}

/**
 * Represents a 3D transform (position + rotation)
 */
data class Transform(
    val xyz: FloatArray = floatArrayOf(0f, 0f, 0f),
    val rpy: FloatArray = floatArrayOf(0f, 0f, 0f) // Roll, Pitch, Yaw in radians
) {
    fun toMatrix(): FloatArray {
        val matrix = FloatArray(16)
        Matrix.setIdentityM(matrix, 0)
        
        // Apply translation
        Matrix.translateM(matrix, 0, xyz[0], xyz[1], xyz[2])
        
        // Apply rotation (ZYX order for RPY)
        Matrix.rotateM(matrix, 0, Math.toDegrees(rpy[2].toDouble()).toFloat(), 0f, 0f, 1f) // Yaw
        Matrix.rotateM(matrix, 0, Math.toDegrees(rpy[1].toDouble()).toFloat(), 0f, 1f, 0f) // Pitch
        Matrix.rotateM(matrix, 0, Math.toDegrees(rpy[0].toDouble()).toFloat(), 1f, 0f, 0f) // Roll
        
        return matrix
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as Transform
        if (!xyz.contentEquals(other.xyz)) return false
        if (!rpy.contentEquals(other.rpy)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = xyz.contentHashCode()
        result = 31 * result + rpy.contentHashCode()
        return result
    }
}

/**
 * Complete robot model with all links and joints
 */
data class Robot(
    val name: String,
    val links: Map<String, RobotLink>,
    val joints: List<RobotJoint>,
    var basePosition: FloatArray = floatArrayOf(0f, 0f, 0f), // Position in world space
    var baseRotation: Float = 0f // Rotation around Z axis in degrees
) {
    /**
     * Get the transform matrix for a specific link considering all parent joints
     */
    fun getLinkTransform(linkName: String): FloatArray {
        val transform = FloatArray(16)
        Matrix.setIdentityM(transform, 0)
        
        // Apply base transform
        Matrix.translateM(transform, 0, basePosition[0], basePosition[1], basePosition[2])
        Matrix.rotateM(transform, 0, baseRotation, 0f, 0f, 1f)
        
        // Find the chain of joints from base to this link
        val jointChain = getJointChain(linkName)
        
        // Apply each joint's transform
        for (joint in jointChain) {
            val jointTransform = joint.origin.toMatrix()
            val temp = FloatArray(16)
            Matrix.multiplyMM(temp, 0, transform, 0, jointTransform, 0)
            System.arraycopy(temp, 0, transform, 0, 16)
            
            // Apply joint rotation
            if (joint.type == JointType.REVOLUTE || joint.type == JointType.CONTINUOUS) {
                Matrix.rotateM(
                    transform, 0,
                    Math.toDegrees(joint.currentAngle.toDouble()).toFloat(),
                    joint.axis[0], joint.axis[1], joint.axis[2]
                )
            }
        }
        
        return transform
    }
    
    /**
     * Get the chain of joints from base to a specific link
     */
    private fun getJointChain(targetLink: String): List<RobotJoint> {
        val chain = mutableListOf<RobotJoint>()
        var currentLink = targetLink
        
        while (true) {
            val joint = joints.find { it.childLink == currentLink } ?: break
            chain.add(0, joint) // Add to front
            currentLink = joint.parentLink
        }
        
        return chain
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as Robot
        return name == other.name
    }

    override fun hashCode(): Int = name.hashCode()
}
