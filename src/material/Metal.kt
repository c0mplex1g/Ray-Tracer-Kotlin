package material

import hittable.HitRecord
import material.texture.Color
import utils.Ray
import utils.randomUnitVector
import utils.times

class Metal(
    private val albedo: Color,
    private val fuzz: Double
) : Material {
    override fun scatter(rIn: Ray, rec: HitRecord): ScatterResult? {
        var reflected = rIn.direction.reflect(rec.normal)
        reflected = reflected.unitVector() + (fuzz * randomUnitVector())
        val res = ScatterResult(albedo, Ray(rec.p, reflected, rIn.time))
        return if (res.scattered.direction.dot(rec.normal) > 0.0)
            res
        else
            null
    }
}