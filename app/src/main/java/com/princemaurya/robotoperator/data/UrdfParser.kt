package com.princemaurya.robotoperator.data

import android.content.Context
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream

/**
 * Parser for URDF (Unified Robot Description Format) files
 */
class UrdfParser {
    
    fun parse(context: Context, filename: String): Robot {
        val inputStream: InputStream = context.assets.open(filename)
        return parseUrdf(inputStream)
    }
    
    private fun parseUrdf(inputStream: InputStream): Robot {
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(inputStream, null)
        
        var robotName = ""
        val links = mutableMapOf<String, RobotLink>()
        val joints = mutableListOf<RobotJoint>()
        
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "robot" -> {
                            robotName = parser.getAttributeValue(null, "name") ?: "unknown"
                        }
                        "link" -> {
                            val link = parseLink(parser)
                            links[link.name] = link
                        }
                        "joint" -> {
                            val joint = parseJoint(parser)
                            joints.add(joint)
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        
        return Robot(robotName, links, joints)
    }
    
    private fun parseLink(parser: XmlPullParser): RobotLink {
        val linkName = parser.getAttributeValue(null, "name") ?: "unknown"
        var visualGeometry: Geometry? = null
        var collisionGeometry: Geometry? = null
        var visualOrigin = Transform()
        
        val depth = parser.depth
        var eventType = parser.next()
        
        while (!(eventType == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "visual" -> {
                        val (geom, origin) = parseVisualOrCollision(parser)
                        visualGeometry = geom
                        visualOrigin = origin
                    }
                    "collision" -> {
                        val (geom, _) = parseVisualOrCollision(parser)
                        collisionGeometry = geom
                    }
                }
            }
            eventType = parser.next()
        }
        
        return RobotLink(linkName, visualGeometry, collisionGeometry, visualOrigin)
    }
    
    private fun parseVisualOrCollision(parser: XmlPullParser): Pair<Geometry?, Transform> {
        var geometry: Geometry? = null
        var origin = Transform()
        
        val depth = parser.depth
        var eventType = parser.next()
        
        while (!(eventType == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "origin" -> {
                        origin = parseOrigin(parser)
                    }
                    "geometry" -> {
                        geometry = parseGeometry(parser)
                    }
                }
            }
            eventType = parser.next()
        }
        
        return Pair(geometry, origin)
    }
    
    private fun parseGeometry(parser: XmlPullParser): Geometry? {
        val depth = parser.depth
        var eventType = parser.next()
        
        while (!(eventType == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (eventType == XmlPullParser.START_TAG) {
                return when (parser.name) {
                    "mesh" -> {
                        val filename = parser.getAttributeValue(null, "filename") ?: ""
                        Geometry.Mesh(filename)
                    }
                    "box" -> {
                        val size = parser.getAttributeValue(null, "size")?.split(" ")?.map { it.toFloat() }?.toFloatArray()
                            ?: floatArrayOf(0.1f, 0.1f, 0.1f)
                        Geometry.Box(size)
                    }
                    "cylinder" -> {
                        val radius = parser.getAttributeValue(null, "radius")?.toFloat() ?: 0.05f
                        val length = parser.getAttributeValue(null, "length")?.toFloat() ?: 0.1f
                        Geometry.Cylinder(radius, length)
                    }
                    "sphere" -> {
                        val radius = parser.getAttributeValue(null, "radius")?.toFloat() ?: 0.05f
                        Geometry.Sphere(radius)
                    }
                    else -> null
                }
            }
            eventType = parser.next()
        }
        
        return null
    }
    
    private fun parseJoint(parser: XmlPullParser): RobotJoint {
        val jointName = parser.getAttributeValue(null, "name") ?: "unknown"
        val typeStr = parser.getAttributeValue(null, "type") ?: "fixed"
        val jointType = when (typeStr.lowercase()) {
            "revolute" -> JointType.REVOLUTE
            "prismatic" -> JointType.PRISMATIC
            "continuous" -> JointType.CONTINUOUS
            else -> JointType.FIXED
        }
        
        var parentLink = ""
        var childLink = ""
        var origin = Transform()
        var axis = floatArrayOf(0f, 0f, 1f)
        var lowerLimit = -Float.MAX_VALUE
        var upperLimit = Float.MAX_VALUE
        
        val depth = parser.depth
        var eventType = parser.next()
        
        while (!(eventType == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "parent" -> {
                        parentLink = parser.getAttributeValue(null, "link") ?: ""
                    }
                    "child" -> {
                        childLink = parser.getAttributeValue(null, "link") ?: ""
                    }
                    "origin" -> {
                        origin = parseOrigin(parser)
                    }
                    "axis" -> {
                        val xyz = parser.getAttributeValue(null, "xyz")?.split(" ")?.map { it.toFloat() }?.toFloatArray()
                        if (xyz != null && xyz.size == 3) {
                            axis = xyz
                        }
                    }
                    "limit" -> {
                        lowerLimit = parser.getAttributeValue(null, "lower")?.toFloat() ?: -Float.MAX_VALUE
                        upperLimit = parser.getAttributeValue(null, "upper")?.toFloat() ?: Float.MAX_VALUE
                    }
                }
            }
            eventType = parser.next()
        }
        
        return RobotJoint(jointName, jointType, parentLink, childLink, origin, axis, lowerLimit, upperLimit)
    }
    
    private fun parseOrigin(parser: XmlPullParser): Transform {
        val xyzStr = parser.getAttributeValue(null, "xyz")
        val rpyStr = parser.getAttributeValue(null, "rpy")
        
        val xyz = xyzStr?.split(" ")?.map { it.toFloat() }?.toFloatArray() ?: floatArrayOf(0f, 0f, 0f)
        val rpy = rpyStr?.split(" ")?.map { it.toFloat() }?.toFloatArray() ?: floatArrayOf(0f, 0f, 0f)
        
        return Transform(xyz, rpy)
    }
}
