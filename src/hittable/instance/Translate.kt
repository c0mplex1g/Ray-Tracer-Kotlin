package hittable.instance

import hittable.HitRecord
import hittable.Hittable
import hittable.bbox.AABB
import utils.Interval
import utils.Ray
import utils.Vec3

class Translate(
    private val obj: Hittable,
    private val offset: Vec3
) : Hittable {
    private val bbox: AABB = obj.boundingBox() + offset

    override fun hit(r: Ray, rayT: Interval): HitRecord? {
        val offsetR = Ray(r.origin - offset, r.direction, r.time)

        val rec = obj.hit(offsetR, rayT) ?: return null

        rec.p += offset

        return rec
    }

    override fun boundingBox(): AABB = bbox
}