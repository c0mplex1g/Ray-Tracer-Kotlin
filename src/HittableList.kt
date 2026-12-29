class HittableList() : Hittable {

    val objects = mutableListOf<Hittable>()

    fun add(obj: Hittable) {
        objects.add(obj)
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
}