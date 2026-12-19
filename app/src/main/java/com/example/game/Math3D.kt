package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun lengthXZ(): Float = sqrt(x * x + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, 0f)
    }
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
}

fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

fun lerpVec3(a: Vec3, b: Vec3, t: Float): Vec3 =
    Vec3(lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t))

fun clamp(v: Float, minVal: Float, maxVal: Float): Float = v.coerceIn(minVal, maxVal)

fun smoothDamp(current: Float, target: Float, lambda: Float, dt: Float): Float {
    return lerp(current, target, 1f - kotlin.math.exp(-lambda * dt))
}

fun wrapAngleDeg(deg: Float): Float {
    var a = deg % 360f
    if (a > 180f) a -= 360f
    if (a < -180f) a += 360f
    return a
}

fun lerpAngleDeg(current: Float, target: Float, t: Float): Float {
    val diff = wrapAngleDeg(target - current)
    return current + diff * t
}

fun degToRad(deg: Float): Float = (deg * (PI / 180.0)).toFloat()
fun radToDeg(rad: Float): Float = (rad * (180.0 / PI)).toFloat()

fun sinDeg(deg: Float): Float = sin(degToRad(deg))
fun cosDeg(deg: Float): Float = cos(degToRad(deg))

fun yawFromDir(dx: Float, dz: Float): Float = radToDeg(atan2(dx, dz))

/**
 * Axis-aligned bounding box used for both physics collision and rendering.
 */
data class Aabb(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float
) {
    val centerX: Float get() = (minX + maxX) * 0.5f
    val centerY: Float get() = (minY + maxY) * 0.5f
    val centerZ: Float get() = (minZ + maxZ) * 0.5f
    val sizeX: Float get() = maxX - minX
    val sizeY: Float get() = maxY - minY
    val sizeZ: Float get() = maxZ - minZ

    fun intersectsXZ(x: Float, z: Float, radius: Float): Boolean {
        val cx = x.coerceIn(minX, maxX)
        val cz = z.coerceIn(minZ, maxZ)
        val dx = x - cx
        val dz = z - cz
        return (dx * dx + dz * dz) < radius * radius
    }

    /**
     * Zero-allocation circle-vs-AABB push-out in XZ. Writes resolved (x, z) to [out] and returns true if overlapping.
     */
    fun resolveCircleXZInto(x: Float, z: Float, radius: Float, out: FloatArray): Boolean {
        val cx = x.coerceIn(minX, maxX)
        val cz = z.coerceIn(minZ, maxZ)
        val dx = x - cx
        val dz = z - cz
        val distSq = dx * dx + dz * dz
        if (distSq >= radius * radius) return false

        if (distSq > 1e-6f) {
            val dist = sqrt(distSq)
            val push = radius - dist
            out[0] = x + (dx / dist) * push
            out[1] = z + (dz / dist) * push
            return true
        }

        // Center is strictly inside box: push out through the nearest face
        val penLeft = x - minX
        val penRight = maxX - x
        val penBack = z - minZ
        val penFront = maxZ - z
        when (minOf(penLeft, penRight, penBack, penFront)) {
            penLeft -> { out[0] = minX - radius; out[1] = z }
            penRight -> { out[0] = maxX + radius; out[1] = z }
            penBack -> { out[0] = x; out[1] = minZ - radius }
            else -> { out[0] = x; out[1] = maxZ + radius }
        }
        return true
    }

    /**
     * Zero-boxing slab-method ray-AABB intersection returning t in [0, maxDist], or -1f if no hit.
     */
    fun rayIntersectF(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float
    ): Float = rayIntersectBounds(minX, minY, minZ, maxX, maxY, maxZ, ox, oy, oz, dx, dy, dz, maxDist)

    /**
     * Slab-method ray-AABB intersection returning t in [0, maxDist], or null if no hit.
     */
    fun rayIntersect(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float
    ): Float? {
        val t = rayIntersectF(ox, oy, oz, dx, dy, dz, maxDist)
        return if (t >= 0f) t else null
    }

    fun containsXYZ(x: Float, y: Float, z: Float, pad: Float = 0f): Boolean {
        return x >= minX - pad && x <= maxX + pad &&
            y >= minY - pad && y <= maxY + pad &&
            z >= minZ - pad && z <= maxZ + pad
    }

    companion object {
        fun rayIntersectBounds(
            minX: Float, minY: Float, minZ: Float,
            maxX: Float, maxY: Float, maxZ: Float,
            ox: Float, oy: Float, oz: Float,
            dx: Float, dy: Float, dz: Float,
            maxDist: Float
        ): Float {
            var tMin = 0f
            var tMax = maxDist

            if (abs(dx) < 1e-6f) {
                if (ox < minX || ox > maxX) return -1f
            } else {
                var t1 = (minX - ox) / dx
                var t2 = (maxX - ox) / dx
                if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
                if (t1 > tMin) tMin = t1
                if (t2 < tMax) tMax = t2
                if (tMin > tMax) return -1f
            }

            if (abs(dy) < 1e-6f) {
                if (oy < minY || oy > maxY) return -1f
            } else {
                var t1 = (minY - oy) / dy
                var t2 = (maxY - oy) / dy
                if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
                if (t1 > tMin) tMin = t1
                if (t2 < tMax) tMax = t2
                if (tMin > tMax) return -1f
            }

            if (abs(dz) < 1e-6f) {
                if (oz < minZ || oz > maxZ) return -1f
            } else {
                var t1 = (minZ - oz) / dz
                var t2 = (maxZ - oz) / dz
                if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
                if (t1 > tMin) tMin = t1
                if (t2 < tMax) tMax = t2
                if (tMin > tMax) return -1f
            }

            return if (tMin in 0f..maxDist) tMin else -1f
        }
    }
}
