data class ScatterResult(
    val attenuation: Color,
    val scattered: Ray
)

interface Material {
    fun scatter(rIn: Ray, rec: HitRecord) : ScatterResult? = null
}

class Lambertian(val albedo: Color) : Material {
    override fun scatter(rIn: Ray, rec: HitRecord): ScatterResult? {
        var scatterDirection = rec.normal + randomUnitVector()

        if (scatterDirection.nearZero()) {
            scatterDirection = rec.normal
        }

        return ScatterResult(albedo, Ray(rec.p, scatterDirection))
    }
}

class Metal(
    val albedo: Color,
    val fuzz: Double
    ) : Material {
    override fun scatter(rIn: Ray, rec: HitRecord): ScatterResult? {
        var reflected = rIn.direction.reflect(rec.normal)
        reflected = reflected.unitVector() + (fuzz * randomUnitVector())
        val res = ScatterResult(albedo, Ray(rec.p, reflected))
        return if (res.scattered.direction.dot(rec.normal) > 0.0)
            res
        else
            null
    }
}