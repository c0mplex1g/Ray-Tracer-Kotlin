package hittable.bbox

import hittable.HitRecord
import hittable.Hittable
import hittable.HittableList
import utils.Interval
import utils.Ray

class BVHNode(
    objects: MutableList<Hittable>,
    start: Int,
    end: Int
) : Hittable {
    private val left: Hittable
    private val right: Hittable
    private val bbox: AABB

    constructor(lst: HittableList) : this(lst.getObjects(), 0, lst.getObjects().size)

    init {
        var box = AABB.EMPTY
        for (i in start..<end) {
            box = AABB(box, objects[i].boundingBox())
        }
        bbox = box

        val axis = bbox.longestAxis()

        when (val objectSpan = end - start) {
            1 -> {
                left = objects[start]
                right = objects[start]
            }
            2 -> {
                left = objects[start]
                right= objects[start+1]
            }
            else -> {
                val comparator = compareBy<Hittable> { it.boundingBox().axisInterval(axis).min }
                objects.subList(start, end).sortWith(comparator)
                val mid = start + objectSpan / 2
                left = BVHNode(objects, start, mid)
                right = BVHNode(objects, mid, end)
            }
        }
    }

    override fun hit(r: Ray, rayT: Interval): HitRecord? {
        if (!bbox.hit(r, rayT))
            return null

        val hitLeft = left.hit(r, rayT)
        val hitRight = right.hit(r, Interval(rayT.min, hitLeft?.t ?: rayT.max))

        return hitRight ?: hitLeft
    }

    override fun boundingBox(): AABB = this.bbox

    companion object {
        fun boxCompare(a: Hittable, b: Hittable, axisIndex: Int) : Boolean {
            val aAxisInterval = a.boundingBox().axisInterval(axisIndex)
            val bAxisInterval = b.boundingBox().axisInterval(axisIndex)
            return aAxisInterval.min < bAxisInterval.min
        }

        fun boxXCompare(a: Hittable, b: Hittable) = boxCompare(a, b, 0)

        fun boxYCompare(a: Hittable, b: Hittable) = boxCompare(a, b, 1)

        fun boxZCompare(a: Hittable, b: Hittable) = boxCompare(a, b, 2)
    }
}