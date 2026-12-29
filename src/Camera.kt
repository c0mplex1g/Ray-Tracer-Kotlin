import java.io.File
import kotlin.random.Random

class Camera(
    val aspectRatio: Double = 1.0,
    val imageWidth: Int = 100,
    val samplesPerPixel: Int = 10,
    val maxDepth: Int = 10
) {
    private var imageHeight = 0
    private var pixelSamplesScale = 0.0
    private var center = Vec3()
    private var pixel00Loc = Vec3()
    private var pixelDeltaU = Vec3()
    private var pixelDeltaV = Vec3()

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

        val focalLength = 1.0
        val viewportHeight = 2.0
        val viewportWidth = viewportHeight * (imageWidth.toDouble() / imageHeight)

        val viewportU = Vec3(viewportWidth, 0.0, 0.0)
        val viewportV = Vec3(0.0, -viewportHeight, 0.0)

        pixelDeltaU = viewportU / imageWidth
        pixelDeltaV = viewportV / imageHeight

        val viewportUpperLeft = center - Vec3(0.0, 0.0, focalLength) - viewportU / 2 - viewportV / 2
        pixel00Loc = viewportUpperLeft + 0.5 * (pixelDeltaU + pixelDeltaV)
    }

    private fun getRay(i: Int, j: Int) : Ray {
        val offset = sampleSquare()
        val pixelSample = pixel00Loc + ((i + offset.x) * pixelDeltaU) + ((j + offset.y) * pixelDeltaV)

        val rayOrigin = center
        val rayDirection = pixelSample - rayOrigin

        return Ray(rayOrigin, rayDirection)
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
}