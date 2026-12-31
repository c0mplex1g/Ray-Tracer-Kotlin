package hittable.instance

import hittable.HitRecord
import hittable.Hittable
import hittable.bbox.AABB
import utils.*
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class RotateY(
    private val obj: Hittable,
    angle: Double
) : Hittable {
    private val sinTheta: Double
    private val cosTheta: Double
    private var bbox: AABB

    init {
        val radians = deg2rad(angle)
        sinTheta = sin(radians)
        cosTheta = cos(radians)
        bbox = obj.boundingBox()

        val lo = Vec3(infinity, infinity, infinity)
        val hi = Vec3(-infinity, -infinity, -infinity)

        for (i in 0..1) {
            for (j in 0..1) {
                for (k in 0..1) {
                    val x = i * bbox.x.max + (1-i) * bbox.x.min
                    val y = j * bbox.y.max + (1-j) * bbox.y.min
                    val z = k * bbox.z.max + (1-k) * bbox.z.min

                    val newX = cosTheta * x + sinTheta * z
                    val newZ = -sinTheta * x + cosTheta * z

                    val tester = Vec3(newX, y, newZ)

                    for (c in 0..2) {
                        lo[c] = min(lo[c], tester[c])
                        hi[c] = max(hi[c], tester[c])
                    }
                }
            }
        }

        bbox = AABB(lo, hi)
    }

    override fun hit(r: Ray, rayT: Interval): HitRecord? {
        val origin = Vec3(
            (cosTheta * r.origin.x) - (sinTheta * r.origin.z),
            r.origin.y,
            (sinTheta * r.origin.x) + (cosTheta * r.origin.z)
        )

        val direction = Vec3(
            (cosTheta * r.direction.x) - (sinTheta * r.direction.z),
            r.direction.y,
            (sinTheta * r.direction.x) + (cosTheta * r.direction.z)
        )

        val rotatedR = Ray(origin, direction, r.time)

        val rec = obj.hit(rotatedR, rayT) ?: return null

        rec.p = Vec3(
            (cosTheta * rec.p.x) + (sinTheta * rec.p.z),
            rec.p.y,
            (-sinTheta * rec.p.x) + (cosTheta * rec.p.z)
        )

        rec.normal = Vec3(
            (cosTheta * rec.normal.x) + (sinTheta * rec.normal.z),
            rec.normal.y,
            (-sinTheta * rec.normal.x) + (cosTheta * rec.normal.z)
        )

        return rec
    }

    override fun boundingBox(): AABB = bbox
}