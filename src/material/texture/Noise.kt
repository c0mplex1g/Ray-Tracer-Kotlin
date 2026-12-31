package material.texture

import utils.Color
import utils.Vec3

class Noise(
    private val scale: Double
) : Texture {
    private val noise = PerlinNoise()

//    override fun value(u: Double, v: Double, p: Vec3): Color =
//        Color(1.0, 1.0, 1.0) * 0.5 * (1 + noise.noise(scale * p))

    override fun value(u: Double, v: Double, p: Vec3): Color =
        Color(1.0, 1.0, 1.0) * noise.turb(p, 7)
}