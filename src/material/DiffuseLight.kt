package material

import material.texture.SolidColor
import material.texture.Texture
import utils.Color
import utils.Vec3

class DiffuseLight(
    private val texture: Texture
) : Material {
    constructor(emit: Color) : this(SolidColor(emit))

    override fun emitted(u: Double, v: Double, p: Vec3) : Color = texture.value(u, v, p)
}