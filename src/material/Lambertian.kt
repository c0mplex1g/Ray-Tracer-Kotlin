package material

import hittable.HitRecord
import utils.Ray
import utils.randomUnitVector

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