package material

import utils.Color
import utils.Ray

data class ScatterResult(
    val attenuation: Color,
    val scattered: Ray
)