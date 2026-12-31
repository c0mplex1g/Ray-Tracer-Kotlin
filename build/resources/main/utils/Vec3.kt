package utils

import hittable.bbox.AABB
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

class Vec3(var x: Double = 0.0,
           var y: Double = 0.0,
           var z: Double = 0.0) {

    operator fun unaryMinus() = Vec3(-x, -y, -z)

    operator fun plus(v: Vec3) = Vec3(x + v.x, y + v.y, z + v.z)

    operator fun plus(bbox: AABB) = bbox + this

    operator fun minus(v: Vec3) = Vec3(x - v.x, y - v.y, z - v.z)

    operator fun times(v: Vec3) = Vec3(x * v.x, y * v.y, z * v.z)

    operator fun times(t: Double) = Vec3(t * x, t * y, t * z)

    operator fun times(t: Int) = Vec3(t * x, t * y, t * z)

    operator fun div(t: Double) = Vec3(x / t, y / t, z / t)

    operator fun div(t: Int) = Vec3(x / t, y / t, z / t)

    operator fun get(i: Int) = when(i) {
        0 -> x
        1 -> y
        2 -> z
        else -> throw IndexOutOfBoundsException("Vec3 index: $i")
    }

    operator fun set(i: Int, value: Double) = when(i) {
        0 -> x = value
        1 -> y = value
        2 -> z = value
        else -> throw IndexOutOfBoundsException("Vec3 index: $i")
    }

    fun lengthSquared() = x * x + y * y + z * z

    fun length() = sqrt(this.lengthSquared())

    fun dot(v: Vec3) = x * v.x + y * v.y + z * v.z

    fun cross(v: Vec3) = Vec3(y * v.z - z * v.y,
                              z * v.x - x * v.z,
                              x * v.y - y * v.x)

    fun unitVector() = this / this.length()

    fun nearZero() : Boolean {
        val s = 1e-8
        return (abs(x) < s) && (abs(y) < s) && (abs(z) < s)
    }

    fun reflect(n: Vec3) : Vec3 = this - 2 * this.dot(n) * n

    fun refract(n: Vec3, etaiOverEtat: Double) : Vec3 {
        val cosTheta = min((-this).dot(n), 1.0)
        val rOutPerp = etaiOverEtat * (this + cosTheta * n)
        val rOutParallel = -sqrt(abs(1.0 - rOutPerp.lengthSquared())) * n
        return rOutPerp + rOutParallel
    }
}

operator fun Double.times(v: Vec3) = Vec3(this * v.x, this * v.y, this * v.z)

operator fun Int.times(v: Vec3) = Vec3(this * v.x, this * v.y, this * v.z)

fun randomVec3() : Vec3 = Vec3(Random.nextDouble(), Random.nextDouble(), Random.nextDouble())

fun randomVec3(min: Double, max: Double) : Vec3 = Vec3(Random.nextDouble(min, max), Random.nextDouble(min, max), Random.nextDouble(min, max))

fun randomUnitVector() : Vec3 {
    while (true) {
        val p = randomVec3(-1.0, 1.0)
        val lensq = p.lengthSquared()
        if (1e-160 < lensq && lensq <= 1) return p / sqrt(lensq)
    }
}

fun randomOnHemisphere(normal: Vec3) : Vec3 {
    val onUnitSphere = randomUnitVector()
    return if (onUnitSphere.dot(normal) > 0.0)
        onUnitSphere
    else
        -onUnitSphere
}

fun randomOnUnitDisk() : Vec3 {
    while (true) {
        val p = Vec3(Random.nextDouble(-1.0, 1.0), Random.nextDouble(-1.0, 1.0), 0.0)
        if (p.lengthSquared() < 1) return p
    }
}