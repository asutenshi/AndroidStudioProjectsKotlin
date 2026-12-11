package com.example.coloredcircles

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import kotlin.random.Random

class GameView(ctx: Context) : View(ctx) {
    var h = 1000
    var w = 1000
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val palette = listOf(
        Color.rgb(229, 57, 53),
        Color.rgb(30, 136, 229),
        Color.rgb(67, 160, 71),
        Color.rgb(251, 140, 0),
        Color.rgb(142, 36, 170),
        Color.rgb(0, 172, 193)
    )

    private val circles = mutableListOf<Circle>()
    private val pocket = RectF()
    private var targetColor = Color.GRAY
    private var draggedCircle: Circle? = null
    private var offsetX = 0f
    private var offsetY = 0f
    private var initialized = false
    private var gameOver = false

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        h = bottom - top
        w = right - left
        if (w <= 0 || h <= 0) return

        val usableW = (w - paddingLeft - paddingRight).coerceAtLeast(1)
        val usableH = (h - paddingTop - paddingBottom).coerceAtLeast(1)
        val radius = minOf(usableW, usableH) * 0.08f
        val margin = radius * 0.4f

        val pocketWidth = radius * 3.5f
        val pocketHeight = radius * 2.5f
        val pocketLeft = paddingLeft + (usableW - pocketWidth) / 2f
        val pocketBottom = h - paddingBottom - margin
        pocket.set(pocketLeft, pocketBottom - pocketHeight, pocketLeft + pocketWidth, pocketBottom)

        if (!initialized) {
            generateCircles(radius, margin)
            initialized = true
        } else {
            val minX = paddingLeft + radius + margin
            val maxX = (w - paddingRight - radius - margin).coerceAtLeast(minX)
            val minY = paddingTop + radius + margin
            val maxY = (pocket.top - radius - margin).coerceAtLeast(minY)
            for (circle in circles) {
                circle.x = circle.x.coerceIn(minX, maxX)
                circle.y = circle.y.coerceIn(minY, maxY)
            }
        }
    }

    private fun generateCircles(radius: Float, margin: Float) {
        circles.clear()
        val minX = paddingLeft + radius + margin
        val maxX = (w - paddingRight - radius - margin).coerceAtLeast(minX + 1f)
        val minY = paddingTop + radius + margin
        val maxY = (pocket.top - radius - margin).coerceAtLeast(minY + 1f)

        for (color in palette) {
            var placed: Circle? = null
            repeat(500) {
                if (placed == null) {
                    val cx = Random.nextFloat() * (maxX - minX) + minX
                    val cy = Random.nextFloat() * (maxY - minY) + minY
                    val candidate = Circle(cx, cy, radius, color)
                    if (circles.none { it.overlaps(candidate) }) {
                        placed = candidate
                    }
                }
            }
            placed?.let { circles.add(it) }
        }

        if (circles.isNotEmpty()) {
            targetColor = circles.random().color
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.WHITE)

        if (gameOver) {
            paint.style = Paint.Style.FILL
            paint.color = Color.BLACK
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = minOf(w, h) * 0.08f
            canvas.drawText("Игра закончена!", w / 2f, h / 2f, paint)
            return
        }

        paint.style = Paint.Style.FILL
        paint.color = targetColor
        canvas.drawRect(pocket, paint)

        paint.style = Paint.Style.STROKE
        paint.color = Color.DKGRAY
        paint.strokeWidth = 6f
        canvas.drawRect(pocket, paint)

        paint.style = Paint.Style.FILL
        for (circle in circles) {
            paint.color = circle.color
            canvas.drawCircle(circle.x, circle.y, circle.radius, paint)
        }
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean {
        if (gameOver) return false
        event?.let {
            when (it.action) {
                MotionEvent.ACTION_DOWN -> {
                    val hit = circles.lastOrNull { circle -> circle.contains(it.x, it.y) }
                    if (hit != null) {
                        draggedCircle = hit
                        offsetX = hit.x - it.x
                        offsetY = hit.y - it.y
                        circles.remove(hit)
                        circles.add(hit)
                        invalidate()
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    draggedCircle?.let { circle ->
                        circle.x = (it.x + offsetX).coerceIn(
                            paddingLeft + circle.radius,
                            w - paddingRight - circle.radius
                        )
                        circle.y = (it.y + offsetY).coerceIn(
                            paddingTop + circle.radius,
                            h - paddingBottom - circle.radius
                        )
                        invalidate()
                    }
                }
                MotionEvent.ACTION_UP -> {
                    draggedCircle?.let { circle ->
                        if (pocket.contains(circle.x, circle.y) && circle.color == targetColor) {
                            circles.remove(circle)
                            if (circles.isNotEmpty()) {
                                targetColor = circles.random().color
                            } else {
                                gameOver = true
                                Toast.makeText(context, "Игра закончена!", Toast.LENGTH_LONG).show()
                            }
                        }
                        draggedCircle = null
                        invalidate()
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    draggedCircle = null
                    invalidate()
                }
                else -> {}
            }
        }
        return true
    }
}
