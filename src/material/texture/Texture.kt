package material.texture

import utils.Vec3

interface Texture {
    fun value(u: Double, v: Double, p: Vec3) : Color
}