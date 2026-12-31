package hittable

import utils.Ray
import utils.Vec3
import hittable.bbox.AABB
import material.Material
import utils.Interval
import kotlin.math.max
import kotlin.math.sqrt

class Sphere(
    private val center: Ray,
    radius: Double,
    private val mat: Material
) : Hittable {
    private val radius = max(0.0, radius)
    private val bbox: AABB

    constructor(staticCenter: Vec3, radius: Double, mat: Material) : this(Ray(staticCenter, Vec3()), radius, mat)

    constructor(center1: Vec3, center2: Vec3, radius: Double, mat: Material) : this(Ray(center1, center2 - center1), radius, mat)

    init {
        val rvec = Vec3(this.radius, this.radius, this.radius)
        val start = center.at(0.0)
        val end = center.at(1.0)

        bbox = AABB(
            AABB(start - rvec, start + rvec),
            AABB(end - rvec, end + rvec)
        )
    }

    override fun hit(r: Ray, rayT: Interval): HitRecord? {
        val currentCenter = center.at(r.time)
        val oc = currentCenter - r.origin
        val a = r.direction.lengthSquared()
        val h = r.direction.dot(oc)
        val c = oc.lengthSquared() - radius * radius

        val discriminant = h * h - a * c
        if (discriminant < 0) return null

        val sqrtd = sqrt(discriminant)

        var root = (h - sqrtd) / a
        if (!rayT.surrounds(root)) {
            root = (h + sqrtd) / a
            if (!rayT.surrounds(root)) {
                return null
            }
        }

        val p = r.at(root)
        val outwardNormal = (p - currentCenter) / radius

        val hr = HitRecord(p, outwardNormal, mat, root, true)
        hr.setFaceNormal(r, outwardNormal)

        return hr
    }

    override fun boundingBox(): AABB = bbox
}