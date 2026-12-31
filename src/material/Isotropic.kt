package material

import hittable.HitRecord
import material.texture.SolidColor
import material.texture.Texture
import utils.Color
import utils.Ray
import utils.randomUnitVector

class Isotropic(
    private val texture: Texture
) : Material {
    constructor(albedo: Color) : this(SolidColor(albedo))

    override fun scatter(rIn: Ray, rec: HitRecord): ScatterResult? =
        ScatterResult(
            texture.value(rec.u, rec.v, rec.p),
            Ray(rec.p, randomUnitVector(), rIn.time)
        )
}