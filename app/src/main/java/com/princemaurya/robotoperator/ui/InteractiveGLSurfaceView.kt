package com.princemaurya.robotoperator.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PointF
import android.opengl.GLSurfaceView
import android.view.GestureDetector
import android.view.MotionEvent
import androidx.core.view.GestureDetectorCompat
import kotlin.math.abs
import kotlin.math.sqrt

@SuppressLint("ViewConstructor")
class InteractiveGLSurfaceView(
    context: Context,
    var renderer: RoomRenderer
) : GLSurfaceView(context) {

    private val gestureDetector: GestureDetectorCompat

    // Callbacks for the UI to listen to
    var onSelectionDrag: ((start: PointF, end: PointF) -> Unit)? = null
    var onSelectionEnd: ((start: PointF, end: PointF) -> Unit)? = null

    // This flag is controlled by the UI to switch modes
    var isSelectionMode = false

    private var dragStartPoint: PointF? = null

    // Camera control variables
    private var prevX1 = 0f; private var prevY1 = 0f
    private var prevX2 = 0f; private var prevY2 = 0f
    private var prevPointerDistance = 0f

    // Smooth animation targets
    private var targetAngleX = 0f; private var targetAngleY = 0f
    private var targetZoom = 0f; private var targetPanX = 0f; private var targetPanY = 0f
    private var isSmoothing = false

    // Velocity tracking for momentum/inertia
    private var velocityX = 0f; private var velocityY = 0f
    private var lastMoveTime = 0L
    private var isMomentumActive = false

    private val GESTURE_TYPE_NONE = 0
    private val GESTURE_TYPE_DRAG = 1
    private val GESTURE_TYPE_PINCH = 2
    private var gestureType = GESTURE_TYPE_NONE
    private val GESTURE_TYPE_THRESHOLD = 3.0f

    // --- Enhanced sensitivity constants for better controls ---
    private val ROTATION_SENSITIVITY = 0.35f  // Increased for more responsive rotation
    private val ZOOM_SENSITIVITY = 0.012f     // Increased for better zoom response
    private val PAN_SENSITIVITY_DIVISOR = 150f // Reduced for more responsive panning
    private val MOMENTUM_DECAY = 0.92f        // Momentum decay factor
    private val MIN_VELOCITY = 0.1f           // Minimum velocity threshold

    init {
        this.renderer = renderer
        renderer.glSurfaceView = this
        // Initialize targets with current renderer values
        targetAngleX = renderer.cameraAngleX
        targetAngleY = renderer.cameraAngleY
        targetZoom = renderer.cameraZoom
        targetPanX = renderer.cameraPanX
        targetPanY = renderer.cameraPanY

        setEGLContextClientVersion(2)
        setRenderer(renderer)
        renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
        gestureDetector = GestureDetectorCompat(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                // Reset camera smoothly on double-tap to original launch position
                targetAngleX = 180f  // Original launch position
                targetAngleY = 0f
                targetZoom = -6f     // Original launch zoom
                targetPanX = 0f
                targetPanY = 0f
                velocityX = 0f
                velocityY = 0f
                isMomentumActive = false
                startSmoothing()
                return true
            }
            
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                // Enable momentum on fling gesture
                if (!isSelectionMode) {
                    this@InteractiveGLSurfaceView.velocityX = velocityX * 0.001f
                    this@InteractiveGLSurfaceView.velocityY = velocityY * 0.001f
                    isMomentumActive = true
                    startMomentum()
                    return true
                }
                return false
            }
        })
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        // If in selection mode, handle selection gestures
        if (isSelectionMode) {
            handleSelectionTouchEvent(event)
            return true
        }
        // Otherwise, handle camera movement
        return handleCameraTouchEvent(event) || super.onTouchEvent(event)
    }

    private fun handleSelectionTouchEvent(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                // Start new selection
                dragStartPoint = PointF(event.x, event.y)
                onSelectionDrag?.invoke(PointF(event.x, event.y), PointF(event.x, event.y))
            }
            MotionEvent.ACTION_MOVE -> {
                dragStartPoint?.let { start ->
                    onSelectionDrag?.invoke(start, PointF(event.x, event.y))
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragStartPoint?.let { start ->
                    val end = PointF(event.x, event.y)
                    // Always invoke onSelectionEnd, even for small movements
                    onSelectionEnd?.invoke(start, end)
                    // Clear the selection rectangle
                    onSelectionDrag?.invoke(start, start)
                }
                dragStartPoint = null
            }
        }
    }

    private fun handleCameraTouchEvent(event: MotionEvent): Boolean {
        val pointerCount = event.pointerCount
        when (event.action and MotionEvent.ACTION_MASK) {
            MotionEvent.ACTION_DOWN -> { if (pointerCount == 1) { prevX1 = event.getX(0); prevY1 = event.getY(0) } }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (pointerCount == 2) {
                    prevX1 = event.getX(0); prevY1 = event.getY(0)
                    prevX2 = event.getX(1); prevY2 = event.getY(1)
                    prevPointerDistance = getPointerDistance(event)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (pointerCount == 1) {
                    val currentTime = System.currentTimeMillis()
                    val dx = event.getX(0) - prevX1
                    val dy = event.getY(0) - prevY1
                    
                    // Track velocity for momentum
                    if (lastMoveTime > 0) {
                        val dt = (currentTime - lastMoveTime).coerceAtLeast(1)
                        velocityX = dx / dt * 1000f
                        velocityY = dy / dt * 1000f
                    }
                    lastMoveTime = currentTime
                    
                    targetAngleY = (targetAngleY + dx * ROTATION_SENSITIVITY).wrapDegrees()
                    targetAngleX = (targetAngleX + dy * ROTATION_SENSITIVITY).wrapDegrees()
                    prevX1 = event.getX(0)
                    prevY1 = event.getY(0)
                    startSmoothing()
                } else if (pointerCount == 2) {
                    val x1 = event.getX(0); val y1 = event.getY(0)
                    val x2 = event.getX(1); val y2 = event.getY(1)

                    val currentPointerDistance = getPointerDistance(event)
                    val isPinching = abs(currentPointerDistance - prevPointerDistance) > GESTURE_TYPE_THRESHOLD

                    if (isPinching) {
                        // Two-finger pan
                        val panDx = (x1 + x2) / 2 - (prevX1 + prevX2) / 2
                        val panDy = (y1 + y2) / 2 - (prevY1 + prevY2) / 2
                        targetPanX += panDx / PAN_SENSITIVITY_DIVISOR
                        targetPanY -= panDy / PAN_SENSITIVITY_DIVISOR

                        // Pinch zoom with better scaling
                        val zoomAmount = (currentPointerDistance - prevPointerDistance)
                        val zoomDelta = zoomAmount * ZOOM_SENSITIVITY
                        targetZoom = (targetZoom + zoomDelta).coerceIn(-20f, -2f)
                        prevPointerDistance = currentPointerDistance
                    }
                    prevX1 = x1; prevY1 = y1
                    prevX2 = x2; prevY2 = y2
                    prevPointerDistance = currentPointerDistance
                    startSmoothing()
                }
            }
        }
        return true
    }

    private fun getPointerDistance(event: MotionEvent): Float {
        if (event.pointerCount < 2) return 0f
        val dx = event.getX(0) - event.getX(1)
        val dy = event.getY(0) - event.getY(1)
        return sqrt(dx * dx + dy * dy)
    }

    private fun startSmoothing() {
        if (isSmoothing) return
        isSmoothing = true
        post(object : Runnable {
            override fun run() {
                val done = smoothStep()
                if (!done) {
                    requestRender()
                    postDelayed(this, 16)
                } else {
                    isSmoothing = false
                }
            }
        })
    }

    private fun smoothStep(): Boolean {
        // Adaptive smoothing - faster when far from target, slower when close
        var allClose = true

        fun approach(current: Float, target: Float, threshold: Float): Pair<Float, Boolean> {
            val diff = target - current
            val absDiff = abs(diff)
            
            // Adaptive lerp factor based on distance
            val lerpFactor = when {
                absDiff > 10f -> 0.25f  // Fast when far
                absDiff > 1f -> 0.20f   // Medium speed
                else -> 0.15f           // Slow when close for precision
            }
            
            val newValue = current + diff * lerpFactor
            val isClose = absDiff < threshold
            return Pair(newValue, isClose)
        }

        val (newAngleX, closeX) = approach(renderer.cameraAngleX, targetAngleX, 0.05f)
        val (newAngleY, closeY) = approach(renderer.cameraAngleY, targetAngleY, 0.05f)
        val (newZoom, closeZ) = approach(renderer.cameraZoom, targetZoom, 0.02f)
        val (newPanX, closePX) = approach(renderer.cameraPanX, targetPanX, 0.01f)
        val (newPanY, closePY) = approach(renderer.cameraPanY, targetPanY, 0.01f)

        renderer.cameraAngleX = newAngleX
        renderer.cameraAngleY = newAngleY
        renderer.cameraZoom = newZoom
        renderer.cameraPanX = newPanX
        renderer.cameraPanY = newPanY

        allClose = closeX && closeY && closeZ && closePX && closePY
        return allClose
    }
    
    private fun startMomentum() {
        if (isMomentumActive) {
            post(object : Runnable {
                override fun run() {
                    if (!isMomentumActive) return
                    
                    // Apply momentum to rotation
                    targetAngleY = (targetAngleY + velocityX * ROTATION_SENSITIVITY * 0.5f).wrapDegrees()
                    targetAngleX = (targetAngleX + velocityY * ROTATION_SENSITIVITY * 0.5f).wrapDegrees()
                    
                    // Decay velocity
                    velocityX *= MOMENTUM_DECAY
                    velocityY *= MOMENTUM_DECAY
                    
                    // Stop if velocity too low
                    if (abs(velocityX) < MIN_VELOCITY && abs(velocityY) < MIN_VELOCITY) {
                        isMomentumActive = false
                        velocityX = 0f
                        velocityY = 0f
                    } else {
                        requestRender()
                        postDelayed(this, 16)
                    }
                }
            })
        }
    }

    private fun Float.wrapDegrees(): Float {
        var d = this
        while (d > 180f) d -= 360f
        while (d < -180f) d += 360f
        return d
    }
}