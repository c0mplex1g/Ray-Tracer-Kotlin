package material.texture

import utils.Interval
import utils.Vec3
import kotlin.math.sqrt

typealias Color = Vec3

private val intensity = Interval(0.000, 0.999)

fun Appendable.writeColor(pixelColor: Color) {
    var r = pixelColor.x
    var g = pixelColor.y
    var b = pixelColor.z

    r = linearToGamma(r)
    g = linearToGamma(g)
    b = linearToGamma(b)

    val rByte = (255.999 * intensity.clamp(r)).toInt()
    val gByte = (255.999 * intensity.clamp(g)).toInt()
    val bByte = (255.999 * intensity.clamp(b)).toInt()

    append("$rByte $gByte $bByte\n")
}

fun linearToGamma(linearComponent: Double) : Double = if (linearComponent > 0) sqrt(linearComponent) else 0.0