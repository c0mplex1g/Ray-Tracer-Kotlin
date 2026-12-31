package camera

import hittable.Hittable
import material.texture.Color
import material.texture.writeColor
import utils.*
import java.io.File
import kotlin.math.tan
import kotlin.random.Random

class Camera(
    private val aspectRatio: Double = 1.0,
    private val imageWidth: Int = 100,
    private val samplesPerPixel: Int = 10,
    private val maxDepth: Int = 10,

    private val vfov: Double = 90.0,
    private val lookFrom: Vec3 = Vec3(0.0, 0.0, 0.0),
    private val lookAt: Vec3 = Vec3(0.0, 0.0, -1.0),
    private val vup: Vec3 = Vec3(0.0, 1.0, 0.0),

    private val defocusAngle: Double = 0.0,
    private val focusDist: Double = 10.0
) {
    private var imageHeight = 0
    private var pixelSamplesScale = 0.0
    private var center = Vec3()
    private var pixel00Loc = Vec3()
    private var pixelDeltaU = Vec3()
    private var pixelDeltaV = Vec3()
    private var u = Vec3()
    private var v = Vec3()
    private var w = Vec3()
    private var defocusDiskU = Vec3()
    private var defocusDiskV = Vec3()

    fun render(world: Hittable, file: File = File("image.ppm")) {
        initialize()

        file.bufferedWriter().use { out ->
            out.write("P3\n$imageWidth $imageHeight\n255\n")

            for (j in 0..<imageHeight) {
                for (i in 0..<imageWidth) {
                    var pixelColor = Color()
                    for (sample in 0..<samplesPerPixel) {
                        val r = getRay(i, j)
                        pixelColor += rayColor(r, maxDepth, world)
                    }

                    out.writeColor(pixelSamplesScale * pixelColor)
                }
            }
        }
    }

    private fun initialize() {
        imageHeight = (imageWidth / aspectRatio).toInt().coerceAtLeast(1)

        pixelSamplesScale = 1.0 / samplesPerPixel

        center = lookFrom

//        val focalLength = (lookFrom - lookAt).length()
        val theta = deg2rad(vfov)
        val h = tan(theta / 2)
        val viewportHeight = 2 * h * focusDist
        val viewportWidth = viewportHeight * (imageWidth.toDouble() / imageHeight)

        w = (lookFrom - lookAt).unitVector()
        u = vup.cross(w).unitVector()
        v = w.cross(u)

        val viewportU = viewportWidth * u
        val viewportV = viewportHeight * -v

        pixelDeltaU = viewportU / imageWidth
        pixelDeltaV = viewportV / imageHeight

        val viewportUpperLeft = center - (focusDist * w) - viewportU / 2 - viewportV / 2
        pixel00Loc = viewportUpperLeft + 0.5 * (pixelDeltaU + pixelDeltaV)

        val defocusRadius = focusDist * tan(deg2rad(defocusAngle / 2))
        defocusDiskU = u * defocusRadius
        defocusDiskV = v * defocusRadius
    }

    private fun getRay(i: Int, j: Int) : Ray {
        val offset = sampleSquare()
        val pixelSample = pixel00Loc + ((i + offset.x) * pixelDeltaU) + ((j + offset.y) * pixelDeltaV)

        val rayOrigin = if (defocusAngle <= 0) center else defocusDiskSample()
        val rayDirection = pixelSample - rayOrigin
        val rayTime = Random.nextDouble()

        return Ray(rayOrigin, rayDirection, rayTime)
    }

    private fun sampleSquare() : Vec3 = Vec3(Random.nextDouble() - 0.5, Random.nextDouble() - 0.5, 0.0)

    private fun rayColor(r: Ray, depth: Int, world: Hittable) : Vec3 {
        if (depth <= 0) return Color()

        val rec = world.hit(r, Interval(0.0001, infinity))
        if (rec != null) {
            val scatterResult = rec.mat.scatter(r, rec)

            return if (scatterResult != null)
                scatterResult.attenuation * rayColor(scatterResult.scattered, depth-1, world)
            else
                Color()
        }

        val unitDir = r.direction.unitVector()
        val a = 0.5 * (unitDir.y + 1.0)
        return (1.0 - a) * Color(1.0, 1.0, 1.0) + a * Color(0.5, 0.7, 1.0)
    }

    private fun defocusDiskSample() : Vec3 {
        val p = randomOnUnitDisk()
        return center + (p.x * defocusDiskU) + (p.y * defocusDiskV)
    }
}