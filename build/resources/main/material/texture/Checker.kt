package material.texture

import utils.Color
import utils.Vec3
import kotlin.math.floor

class Checker : Texture {
    private val invScale: Double
    private val even: Texture
    private val odd: Texture

    constructor(scale: Double, even: Texture, odd: Texture) {
        this.invScale = 1.0 / scale
        this.even = even
        this.odd = odd
    }

    constructor(scale: Double, c1: Color, c2: Color) : this(scale, SolidColor(c1), SolidColor(c2))

    override fun value(u: Double, v: Double, p: Vec3) : Color {
        val xInt = floor(invScale * p.x).toInt()
        val yInt = floor(invScale * p.y).toInt()
        val zInt = floor(invScale * p.z).toInt()

        val isEven = (xInt + yInt + zInt) % 2 == 0

        return if (isEven) even.value(u, v, p) else odd.value(u, v, p)
    }
}