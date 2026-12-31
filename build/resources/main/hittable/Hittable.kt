package hittable

import utils.Interval
import utils.Ray
import hittable.bbox.AABB

interface Hittable {
    fun hit(r: Ray, rayT: Interval) : HitRecord?

    fun boundingBox() : AABB
}