package hittable.`object`

import hittable.HitRecord
import hittable.Hittable
import hittable.bbox.AABB
import material.Isotropic
import material.Material
import material.texture.SolidColor
import material.texture.Texture
import utils.*
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class ConstantMedium(
    private val boundary: Hittable,
    density: Double,
    texture: Texture
) : Hittable {
    private val negInvDensity = -1.0 / density
    private val phaseFunction = Isotropic(texture)

    constructor(boundary: Hittable, density: Double, albedo: Color) :
            this(boundary, density, SolidColor(albedo))

    override fun hit(r: Ray, rayT: Interval): HitRecord? {
        val rec1 = boundary.hit(r, Interval.UNIVERSE) ?: return null
        val rec2 = boundary.hit(r, Interval(rec1.t + 0.0001, infinity)) ?: return null

        var t1 = max(rec1.t, rayT.min)
        val t2 = min(rec2.t, rayT.max)

        if (t1 >= t2) return null
        if (t1 < 0) t1 = 0.0

        val rayLength = r.direction.length()
        val distanceInsideBoundary = (t2 - t1) * rayLength
        val hitDistance = negInvDensity * ln(Random.nextDouble())

        if (hitDistance > distanceInsideBoundary) return null

        val t = t1 + hitDistance / rayLength

        return HitRecord(
            r.at(t),
            Vec3(1.0, 0.0, 0.0),   // arbitrary normal
            phaseFunction,
            t,
            true                   // arbitrary front face
        )
    }

    override fun boundingBox(): AABB = boundary.boundingBox()
}