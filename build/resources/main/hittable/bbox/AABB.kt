package hittable.bbox

import utils.Interval
import utils.Ray
import utils.Vec3
import kotlin.math.max
import kotlin.math.min

class AABB(
    var x: Interval = Interval(),
    var y: Interval = Interval(),
    var z: Interval = Interval(),
) {
    constructor(a: Vec3, b: Vec3) : this(
        Interval(min(a.x, b.x), max(a.x, b.x)),
        Interval(min(a.y, b.y), max(a.y, b.y)),
        Interval(min(a.z, b.z), max(a.z, b.z))
    )

    constructor(a: AABB, b: AABB) : this(
        Interval(a.x, b.x),
        Interval(a.y, b.y),
        Interval(a.z, b.z)
    )

    companion object {
        val EMPTY = AABB(Interval.EMPTY, Interval.EMPTY, Interval.EMPTY)
        val UNIVERSE = AABB(Interval.UNIVERSE, Interval.UNIVERSE, Interval.UNIVERSE)
    }

    fun axisInterval(n: Int) : Interval {
        return when (n) {
            1 -> y
            2 -> z
            else -> x
        }
    }

    fun hit(r: Ray, rayT: Interval): Boolean {
        var tMin = rayT.min
        var tMax = rayT.max

        for (axis in 0..<3) {
            val ax = axisInterval(axis)
            val adinv = 1.0 / r.direction[axis]

            val t0 = (ax.min - r.origin[axis]) * adinv
            val t1 = (ax.max - r.origin[axis]) * adinv

            tMin = max(tMin, min(t0, t1))
            tMax = min(tMax, max(t0, t1))

            if (tMax <= tMin) return false
        }

        return true
    }

    fun longestAxis() : Int {
        return if (x.size() > y.size()) if (x.size() > z.size()) 0 else 2
        else if (y.size() > z.size()) 1 else 2
    }

    private fun padToMinimums() {
        val delta: Double = 0.0001

        if (x.size() < delta) x = x.expand(delta)
        if (y.size() < delta) y = y.expand(delta)
        if (z.size() < delta) z = z.expand(delta)
    }

    operator fun plus(offset: Vec3) = AABB(this.x + offset.x, this.y + offset.y, this.z + offset.z)
}