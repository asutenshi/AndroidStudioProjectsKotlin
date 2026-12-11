package com.example.coloredcircles

class Circle(
    var x: Float,
    var y: Float,
    val radius: Float,
    val color: Int
) {
    fun contains(px: Float, py: Float): Boolean {
        val dx = px - x
        val dy = py - y
        return dx * dx + dy * dy <= radius * radius
    }

    fun overlaps(other: Circle): Boolean {
        val dx = x - other.x
        val dy = y - other.y
        val minDist = radius + other.radius
        return dx * dx + dy * dy < minDist * minDist
    }
}
