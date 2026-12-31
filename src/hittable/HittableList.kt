package hittable

import utils.Interval
import utils.Ray
import hittable.bbox.AABB

class HittableList() : Hittable {
    private val objects = mutableListOf<Hittable>()
    private var bbox = AABB()

    constructor(obj: Hittable) : this() {
        add(obj)
    }

    fun getObjects() : MutableList<Hittable> = this.objects

    fun add(obj: Hittable) {
        objects.add(obj)
        bbox = AABB(bbox, obj.boundingBox())
    }

    fun clear() {
        objects.clear()
    }

    override fun hit(r: Ray, rayT: Interval): HitRecord? {
        var closestHit: HitRecord? = null
        var closest = rayT.max

        for (obj in objects) {
            val rec = obj.hit(r, Interval(rayT.min, closest)) ?: continue
            closest = rec.t
            closestHit = rec
        }

        return closestHit
    }

    override fun boundingBox(): AABB = bbox
}