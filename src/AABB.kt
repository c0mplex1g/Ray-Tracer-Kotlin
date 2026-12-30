import kotlin.math.max
import kotlin.math.min

class AABB(
    private val x: Interval = Interval(),
    private val y: Interval = Interval(),
    private val z: Interval = Interval(),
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

    fun axisInterval(n: Int) : Interval {
        return when (n) {
            1 -> y
            2 -> z
            else -> x
        }
    }

    fun hit(r: Ray, rayT: Interval) : Boolean {
        val rayOrig = r.origin
        val rayDir = r.direction

        for (axis in 0..<3) {
            val ax = axisInterval(axis)
            val adinv = 1.0 / rayDir[axis]

            val t0 = (ax.min - rayOrig[axis]) * adinv
            val t1 = (ax.max - rayOrig[axis]) * adinv

            if (t0 < t1) {
                if (t0 > rayT.min) rayT.min = t0
                if (t1 < rayT.max) rayT.max = t1
            } else {
                if (t1 > rayT.min) rayT.min = t1
                if (t0 < rayT.max) rayT.max = t0
            }

            if (rayT.max <= rayT.min)
                return false
        }

        return true
    }

}