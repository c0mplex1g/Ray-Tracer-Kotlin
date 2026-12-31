package material

import hittable.HitRecord
import material.texture.Color
import utils.Ray
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

class Dielectric(
    private val refractionIndex: Double
) : Material {
    override fun scatter(rIn: Ray, rec: HitRecord): ScatterResult? {
        val ri = if (rec.frontFace) (1.0 / refractionIndex) else refractionIndex

        val unitDirection = rIn.direction.unitVector()
        val cosTheta = min((-unitDirection.dot(rec.normal)), 1.0)
        val sinTheta = sqrt(1.0 - cosTheta * cosTheta)

        val cannotRefract = ri * sinTheta > 1.0
        val direction = if (cannotRefract) unitDirection.reflect(rec.normal) else unitDirection.refract(rec.normal, ri)

        return ScatterResult(Color(1.0, 1.0, 1.0), Ray(rec.p, direction, rIn.time))
    }

    companion object {
        fun reflectance(cosine: Double, refractionIndex: Double) : Double {
            var r0 = (1 - refractionIndex) / (1 + refractionIndex)
            r0 *= r0
            return r0 + (1 - r0) * (1 - cosine).pow(5)
        }
    }
}