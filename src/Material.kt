import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

data class ScatterResult(
    val attenuation: Color,
    val scattered: Ray
)

interface Material {
    fun scatter(rIn: Ray, rec: HitRecord) : ScatterResult? = null
}

class Lambertian(
    val albedo: Color
) : Material {
    override fun scatter(rIn: Ray, rec: HitRecord): ScatterResult? {
        var scatterDirection = rec.normal + randomUnitVector()

        if (scatterDirection.nearZero()) {
            scatterDirection = rec.normal
        }

        return ScatterResult(albedo, Ray(rec.p, scatterDirection, rIn.time))
    }
}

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