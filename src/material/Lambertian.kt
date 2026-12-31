package material

import hittable.HitRecord
import material.texture.Color
import material.texture.SolidColor
import material.texture.Texture
import utils.Ray
import utils.randomUnitVector

class Lambertian(
    private val texture: Texture
) : Material {
    constructor(albedo: Color) : this(SolidColor(albedo))

    override fun scatter(rIn: Ray, rec: HitRecord): ScatterResult? {
        var scatterDirection = rec.normal + randomUnitVector()

        if (scatterDirection.nearZero()) {
            scatterDirection = rec.normal
        }

        return ScatterResult(texture.value(rec.u, rec.v, rec.p), Ray(rec.p, scatterDirection, rIn.time))
    }
}