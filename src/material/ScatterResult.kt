package material

import material.texture.Color
import utils.Ray

data class ScatterResult(
    val attenuation: Color,
    val scattered: Ray
)