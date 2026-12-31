package hittable.`object`

import hittable.HitRecord
import hittable.Hittable
import hittable.HittableList
import hittable.bbox.AABB
import material.Material
import utils.Interval
import utils.Ray
import utils.Vec3
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class Quadrilateral(
    private val Q: Vec3,
    private val u: Vec3,
    private val v: Vec3,
    private val mat: Material
) : Hittable {
    private var bbox = AABB()
    private val normal: Vec3
    private val D: Double
    private val w: Vec3

    init {
        val n = u.cross(v)
        normal = n.unitVector()
        D = normal.dot(Q)
        w = n / n.dot(n)

        setBoundingBox()
    }

    override fun boundingBox(): AABB = bbox

    override fun hit(r: Ray, rayT: Interval): HitRecord? {
        val denom = normal.dot(r.direction)

        if (abs(denom) < 1e-8)
            return null

        val t = (D - normal.dot(r.origin)) / denom
        if (!rayT.contains(t))
            return null

        val intersection = r.at(t)
        val planarHitptVector = intersection - Q
        val alpha = w.dot(planarHitptVector.cross(v))
        val beta = w.dot(u.cross(planarHitptVector))

        val rec = HitRecord(intersection, normal, mat, t, true)
        rec.setFaceNormal(r, normal)

        if (!isInterior(alpha, beta, rec))
            return null

        return rec
    }

    private fun setBoundingBox() {
        val bboxDiag1 = AABB(Q, Q + u + v)
        val bboxDiag2 = AABB(Q + u, Q + v)
        bbox = AABB(bboxDiag1, bboxDiag2)
    }

    private fun isInterior(a: Double, b: Double, rec: HitRecord) : Boolean {
        val unitInterval = Interval(0.0, 1.0)

        if (!unitInterval.contains(a) || !unitInterval.contains(b))
            return false

        rec.u = a
        rec.v = b
        return true
    }

    companion object {
        fun box(a: Vec3, b: Vec3, mat: Material) : HittableList {
            val sides = HittableList()

            val lo = Vec3(min(a.x, b.x), min(a.y, b.y), min(a.z, b.z))
            val hi = Vec3(max(a.x, b.x), max(a.y, b.y), max(a.z, b.z))

            val dx = Vec3(hi.x - lo.x, 0.0, 0.0)
            val dy = Vec3(0.0, hi.y - lo.y, 0.0)
            val dz = Vec3(0.0, 0.0, hi.z - lo.z)

            sides.add(Quadrilateral(Vec3(lo.x, lo.y, hi.z), dx, dy, mat))
            sides.add(Quadrilateral(Vec3(hi.x, lo.y, hi.z), -dz, dy, mat))
            sides.add(Quadrilateral(Vec3(hi.x, lo.y, lo.z), -dx, dy, mat))
            sides.add(Quadrilateral(Vec3(lo.x, lo.y, lo.z), dz, dy, mat))
            sides.add(Quadrilateral(Vec3(lo.x, hi.y, hi.z), dx, -dz, mat))
            sides.add(Quadrilateral(Vec3(lo.x, lo.y, lo.z), dx, dz, mat))

            return sides
        }
    }
}