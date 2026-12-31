package material.texture

import utils.Color
import utils.Vec3

class SolidColor(
    private val albedo: Color
) : Texture {
    constructor(r: Double, g: Double, b: Double) : this(Color(r, g, b))

    override fun value(u: Double, v: Double, p: Vec3) = albedo
}