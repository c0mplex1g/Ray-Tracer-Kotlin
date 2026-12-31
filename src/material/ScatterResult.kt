package material

import utils.Ray

data class ScatterResult(
    val attenuation: Color,
    val scattered: Ray
)