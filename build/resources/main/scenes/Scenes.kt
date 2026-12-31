package scenes

import camera.Camera
import hittable.BVHNode
import hittable.Hittable
import hittable.HittableList
import hittable.shape.Quadrilateral
import hittable.shape.Quadrilateral.Companion.box
import hittable.shape.Sphere
import hittable.instance.RotateY
import hittable.instance.Translate
import hittable.shape.ConstantMedium
import material.Dielectric
import material.DiffuseLight
import material.Lambertian
import material.Metal
import material.texture.Checker
import material.texture.Noise
import utils.Color
import utils.Vec3
import utils.randomVec3
import kotlin.random.Random

/** Camera settings that fully define how a scene is rendered. */
data class SceneCamera(
    val aspectRatio: Double,
    val imageWidth: Int,
    val imageHeight: Int,
    val samplesPerPixel: Int,
    val maxDepth: Int,
    val vfov: Double,
    val lookFrom: Vec3,
    val lookAt: Vec3,
    val vup: Vec3,
    val defocusAngle: Double,
    val focusDist: Double,
    val background: Color
)

/** A complete scene specification: camera + world builder. */
data class SceneSpec(
    val name: String,
    val camera: SceneCamera,
    val outputName: String,
    val buildWorld: () -> HittableList
)

// ============================================================================
// World builders (return HittableList, no rendering)
// ============================================================================

fun bouncingBallsWorld(): HittableList {
    val world = HittableList()

    val checker = Checker(0.32, Color(0.2, 0.3, 0.1), Color(0.9, 0.9, 0.9))
    world.add(Sphere(Vec3(0.0, -1000.0, 0.0), 1000.0, Lambertian(checker)))

    for (a in -11..<11) {
        for (b in -11..<11) {
            val chooseMat = Random.nextDouble()
            val center = Vec3(a + 0.9 * Random.nextDouble(), 0.2, b + 0.9 * Random.nextDouble())

            if ((center - Vec3(4.0, 0.2, 0.0)).length() > 0.9) {
                when {
                    chooseMat < 0.8 -> {
                        val center2 = center + Vec3(0.0, Random.nextDouble(0.0, 0.5), 0.0)
                        world.add(Sphere(center, center2, 0.2, Lambertian(randomVec3() * randomVec3())))
                    }
                    chooseMat < 0.95 -> {
                        world.add(Sphere(center, 0.2, Metal(randomVec3(0.5, 1.0), Random.nextDouble(0.0, 0.5))))
                    }
                    else -> {
                        world.add(Sphere(center, 0.2, Dielectric(1.5)))
                    }
                }
            }
        }
    }

    world.add(Sphere(Vec3(0.0, 1.0, 0.0), 1.0, Dielectric(1.5)))
    world.add(Sphere(Vec3(-4.0, 1.0, 0.0), 1.0, Lambertian(Color(0.4, 0.2, 0.1))))
    world.add(Sphere(Vec3(4.0, 1.0, 0.0), 1.0, Metal(Color(0.7, 0.6, 0.5), 0.0)))

    return world
}

fun checkeredSpheresWorld(): HittableList {
    val world = HittableList()
    val checker = Checker(0.32, Color(0.2, 0.3, 0.1), Color(0.9, 0.9, 0.9))
    world.add(Sphere(Vec3(0.0, -10.0, 0.0), 10.0, Lambertian(checker)))
    world.add(Sphere(Vec3(0.0, 10.0, 0.0), 10.0, Lambertian(checker)))
    return world
}

fun perlinSpheresWorld(): HittableList {
    val world = HittableList()
    val pertext = Noise(4.0)
    world.add(Sphere(Vec3(0.0, -1000.0, 0.0), 1000.0, Lambertian(pertext)))
    world.add(Sphere(Vec3(0.0, 2.0, 0.0), 2.0, Lambertian(pertext)))
    return world
}

fun quadsWorld(): HittableList {
    val world = HittableList()

    val leftRed = Lambertian(Color(1.0, 0.2, 0.2))
    val backGreen = Lambertian(Color(0.2, 1.0, 0.2))
    val rightBlue = Lambertian(Color(0.2, 0.2, 1.0))
    val upperOrange = Lambertian(Color(1.0, 0.5, 0.0))
    val lowerTeal = Lambertian(Color(0.2, 0.8, 0.8))

    world.add(Quadrilateral(Vec3(-3.0, -2.0, 5.0), Vec3(0.0, 0.0, -4.0), Vec3(0.0, 4.0, 0.0), leftRed))
    world.add(Quadrilateral(Vec3(-2.0, -2.0, 0.0), Vec3(4.0, 0.0, 0.0), Vec3(0.0, 4.0, 0.0), backGreen))
    world.add(Quadrilateral(Vec3(3.0, -2.0, 1.0), Vec3(0.0, 0.0, 4.0), Vec3(0.0, 4.0, 0.0), rightBlue))
    world.add(Quadrilateral(Vec3(-2.0, 3.0, 1.0), Vec3(4.0, 0.0, 0.0), Vec3(0.0, 0.0, 4.0), upperOrange))
    world.add(Quadrilateral(Vec3(-2.0, -3.0, 5.0), Vec3(4.0, 0.0, 0.0), Vec3(0.0, 0.0, -4.0), lowerTeal))

    return world
}

fun simpleLightWorld(): HittableList {
    val world = HittableList()
    val perText = Noise(4.0)
    world.add(Sphere(Vec3(0.0, -1000.0, 0.0), 1000.0, Lambertian(perText)))
    world.add(Sphere(Vec3(0.0, 2.0, 0.0), 2.0, Lambertian(perText)))

    val diffLight = DiffuseLight(Color(4.0, 4.0, 4.0))
    world.add(Sphere(Vec3(0.0, 7.0, 0.0), 2.0, diffLight))
    world.add(Quadrilateral(Vec3(3.0, 1.0, -2.0), Vec3(2.0, 0.0, 0.0), Vec3(0.0, 2.0, 0.0), diffLight))

    return world
}

fun cornellBoxWorld(): HittableList {
    val world = HittableList()

    val red = Lambertian(Color(0.65, 0.05, 0.05))
    val white = Lambertian(Color(0.73, 0.73, 0.73))
    val green = Lambertian(Color(0.12, 0.45, 0.15))
    val light = DiffuseLight(Color(15.0, 15.0, 15.0))

    world.add(Quadrilateral(Vec3(555.0, 0.0, 0.0), Vec3(0.0, 555.0, 0.0), Vec3(0.0, 0.0, 555.0), green))
    world.add(Quadrilateral(Vec3(0.0, 0.0, 0.0), Vec3(0.0, 555.0, 0.0), Vec3(0.0, 0.0, 555.0), red))
    world.add(Quadrilateral(Vec3(343.0, 554.0, 332.0), Vec3(-130.0, 0.0, 0.0), Vec3(0.0, 0.0, -105.0), light))
    world.add(Quadrilateral(Vec3(0.0, 0.0, 0.0), Vec3(555.0, 0.0, 0.0), Vec3(0.0, 0.0, 555.0), white))
    world.add(Quadrilateral(Vec3(555.0, 555.0, 555.0), Vec3(-555.0, 0.0, 0.0), Vec3(0.0, 0.0, -555.0), white))
    world.add(Quadrilateral(Vec3(0.0, 0.0, 555.0), Vec3(555.0, 0.0, 0.0), Vec3(0.0, 555.0, 0.0), white))

    var box1: Hittable = box(Vec3(0.0, 0.0, 0.0), Vec3(165.0, 330.0, 165.0), white)
    box1 = RotateY(box1, 15.0)
    box1 = Translate(box1, Vec3(265.0, 0.0, 295.0))
    world.add(box1)

    var box2: Hittable = box(Vec3(0.0, 0.0, 0.0), Vec3(165.0, 165.0, 165.0), white)
    box2 = RotateY(box2, -18.0)
    box2 = Translate(box2, Vec3(130.0, 0.0, 65.0))
    world.add(box2)

    return world
}

fun cornellSmokeWorld(): HittableList {
    val world = HittableList()

    val red = Lambertian(Color(0.65, 0.05, 0.05))
    val white = Lambertian(Color(0.73, 0.73, 0.73))
    val green = Lambertian(Color(0.12, 0.45, 0.15))
    val light = DiffuseLight(Color(7.0, 7.0, 7.0))

    world.add(Quadrilateral(Vec3(555.0, 0.0, 0.0), Vec3(0.0, 555.0, 0.0), Vec3(0.0, 0.0, 555.0), green))
    world.add(Quadrilateral(Vec3(0.0, 0.0, 0.0), Vec3(0.0, 555.0, 0.0), Vec3(0.0, 0.0, 555.0), red))
    world.add(Quadrilateral(Vec3(113.0, 554.0, 127.0), Vec3(330.0, 0.0, 0.0), Vec3(0.0, 0.0, 305.0), light))
    world.add(Quadrilateral(Vec3(0.0, 555.0, 0.0), Vec3(555.0, 0.0, 0.0), Vec3(0.0, 0.0, 555.0), white))
    world.add(Quadrilateral(Vec3(0.0, 0.0, 0.0), Vec3(555.0, 0.0, 0.0), Vec3(0.0, 0.0, 555.0), white))
    world.add(Quadrilateral(Vec3(0.0, 0.0, 555.0), Vec3(555.0, 0.0, 0.0), Vec3(0.0, 555.0, 0.0), white))

    val box1 = Translate(
        RotateY(box(Vec3(), Vec3(165.0, 330.0, 165.0), white), 15.0),
        Vec3(265.0, 0.0, 295.0)
    )
    val box2 = Translate(
        RotateY(box(Vec3(), Vec3(165.0, 165.0, 165.0), white), -18.0),
        Vec3(130.0, 0.0, 65.0)
    )

    // Turn the boxes into smoke and fog
    world.add(ConstantMedium(box1, 0.01, Color(0.0, 0.0, 0.0)))
    world.add(ConstantMedium(box2, 0.01, Color(1.0, 1.0, 1.0)))

    return world
}

fun finalSceneWorld(imageWidth: Int, samplesPerPixel: Int, maxDepth: Int): HittableList {
    val boxes1 = HittableList()
    val ground = Lambertian(Color(0.48, 0.83, 0.53))

    val boxesPerSide = 20
    for (i in 0..<boxesPerSide) {
        for (j in 0..<boxesPerSide) {
            val w = 100.0
            val x0 = -1000.0 + i * w
            val z0 = -1000.0 + j * w
            val y1 = Random.nextDouble(1.0, 101.0)

            boxes1.add(box(Vec3(x0, 0.0, z0), Vec3(x0 + w, y1, z0 + w), ground))
        }
    }

    val world = HittableList()
    world.add(BVHNode(boxes1))

    val light = DiffuseLight(Color(7.0, 7.0, 7.0))
    world.add(Quadrilateral(Vec3(123.0, 554.0, 147.0), Vec3(300.0, 0.0, 0.0), Vec3(0.0, 0.0, 265.0), light))

    val center1 = Vec3(400.0, 400.0, 200.0)
    val center2 = center1 + Vec3(30.0, 0.0, 0.0)
    world.add(Sphere(center1, center2, 50.0, Lambertian(Color(0.7, 0.3, 0.1))))

    world.add(Sphere(Vec3(260.0, 150.0, 45.0), 50.0, Dielectric(1.5)))
    world.add(Sphere(Vec3(0.0, 150.0, 145.0), 50.0, Metal(Color(0.8, 0.8, 0.9), 1.0)))

    val boundary = Sphere(Vec3(360.0, 150.0, 145.0), 70.0, Dielectric(1.5))
    world.add(boundary)
    world.add(ConstantMedium(boundary, 0.2, Color(0.2, 0.4, 0.9)))
    val mist = Sphere(Vec3(), 5000.0, Dielectric(1.5))
    world.add(ConstantMedium(mist, 0.0001, Color(1.0, 1.0, 1.0)))

    val perText = Noise(0.2)
    world.add(Sphere(Vec3(220.0, 280.0, 300.0), 80.0, Lambertian(perText)))

    val boxes2 = HittableList()
    val white = Lambertian(Color(0.73, 0.73, 0.73))
    repeat(1000) {
        boxes2.add(Sphere(randomVec3(0.0, 165.0), 10.0, white))
    }
    world.add(Translate(RotateY(BVHNode(boxes2), 15.0), Vec3(-100.0, 270.0, 395.0)))

    return world
}

// ============================================================================
// Camera settings (match the original render functions exactly)
// ============================================================================

fun bouncingBallsCamera() = SceneCamera(
    16.0 / 9.0, 400, 225, 100, 50,
    20.0, Vec3(13.0, 2.0, 3.0), Vec3(0.0, 0.0, 0.0), Vec3(0.0, 1.0, 0.0),
    0.6, 10.0, Color(0.7, 0.8, 1.0)
)

fun checkeredSpheresCamera() = SceneCamera(
    16.0 / 9.0, 400, 225, 100, 50,
    20.0, Vec3(13.0, 2.0, 3.0), Vec3(0.0, 0.0, 0.0), Vec3(0.0, 1.0, 0.0),
    0.0, 10.0, Color(0.7, 0.8, 1.0)
)

fun perlinSpheresCamera() = SceneCamera(
    16.0 / 9.0, 400, 225, 100, 50,
    20.0, Vec3(13.0, 2.0, 3.0), Vec3(0.0, 0.0, 0.0), Vec3(0.0, 1.0, 0.0),
    0.0, 10.0, Color(0.7, 0.8, 1.0)
)

fun quadsCamera() = SceneCamera(
    1.0, 400, 400, 100, 50,
    80.0, Vec3(0.0, 0.0, 9.0), Vec3(0.0, 0.0, 0.0), Vec3(0.0, 1.0, 0.0),
    0.0, 10.0, Color(0.7, 0.8, 1.0)
)

fun simpleLightCamera() = SceneCamera(
    16.0 / 9.0, 400, 225, 100, 50,
    20.0, Vec3(26.0, 3.0, 6.0), Vec3(0.0, 2.0, 0.0), Vec3(0.0, 1.0, 0.0),
    0.0, 10.0, Color(0.0, 0.0, 0.0)
)

fun cornellBoxCamera() = SceneCamera(
    1.0, 600, 600, 200, 50,
    40.0, Vec3(278.0, 278.0, -800.0), Vec3(278.0, 278.0, 0.0), Vec3(0.0, 1.0, 0.0),
    0.0, 10.0, Color(0.0, 0.0, 0.0)
)

fun cornellSmokeCamera() = SceneCamera(
    1.0, 600, 600, 200, 50,
    40.0, Vec3(278.0, 278.0, -800.0), Vec3(278.0, 278.0, 0.0), Vec3(0.0, 1.0, 0.0),
    0.0, 10.0, Color(0.0, 0.0, 0.0)
)

fun finalSceneCamera(imageWidth: Int) = SceneCamera(
    1.0, imageWidth, imageWidth, 10000, 40,
    40.0, Vec3(478.0, 278.0, -600.0), Vec3(278.0, 278.0, 0.0), Vec3(0.0, 1.0, 0.0),
    0.0, 10.0, Color(0.0, 0.0, 0.0)
)

// ============================================================================
// Original render functions (kept for Main.kt / backward compatibility)
// ============================================================================

fun bouncingBalls() {
    val world = bouncingBallsWorld()
    val cam = bouncingBallsCamera()
    val bvhWorld = HittableList(BVHNode(world))
    val camera = Camera(
        cam.aspectRatio, cam.imageWidth, cam.samplesPerPixel, cam.maxDepth,
        cam.vfov, cam.lookFrom, cam.lookAt, cam.vup,
        cam.defocusAngle, cam.focusDist, cam.background
    )
    camera.render(bvhWorld)
}

fun checkeredSpheres() {
    val world = checkeredSpheresWorld()
    val cam = checkeredSpheresCamera()
    val camera = Camera(
        cam.aspectRatio, cam.imageWidth, cam.samplesPerPixel, cam.maxDepth,
        cam.vfov, cam.lookFrom, cam.lookAt, cam.vup,
        cam.defocusAngle, cam.focusDist, cam.background
    )
    camera.render(world)
}

fun perlinSpheres() {
    val world = perlinSpheresWorld()
    val cam = perlinSpheresCamera()
    val camera = Camera(
        cam.aspectRatio, cam.imageWidth, cam.samplesPerPixel, cam.maxDepth,
        cam.vfov, cam.lookFrom, cam.lookAt, cam.vup,
        cam.defocusAngle, cam.focusDist, cam.background
    )
    camera.render(world)
}

fun quads() {
    val world = quadsWorld()
    val cam = quadsCamera()
    val camera = Camera(
        cam.aspectRatio, cam.imageWidth, cam.samplesPerPixel, cam.maxDepth,
        cam.vfov, cam.lookFrom, cam.lookAt, cam.vup,
        cam.defocusAngle, cam.focusDist, cam.background
    )
    camera.render(world)
}

fun simpleLight() {
    val world = simpleLightWorld()
    val cam = simpleLightCamera()
    val camera = Camera(
        cam.aspectRatio, cam.imageWidth, cam.samplesPerPixel, cam.maxDepth,
        cam.vfov, cam.lookFrom, cam.lookAt, cam.vup,
        cam.defocusAngle, cam.focusDist, cam.background
    )
    camera.render(world)
}

fun cornellBox() {
    val world = cornellBoxWorld()
    val cam = cornellBoxCamera()
    val camera = Camera(
        cam.aspectRatio, cam.imageWidth, cam.samplesPerPixel, cam.maxDepth,
        cam.vfov, cam.lookFrom, cam.lookAt, cam.vup,
        cam.defocusAngle, cam.focusDist, cam.background
    )
    camera.render(world)
}

fun cornellSmoke() {
    val world = cornellSmokeWorld()
    val cam = cornellSmokeCamera()
    val camera = Camera(
        cam.aspectRatio, cam.imageWidth, cam.samplesPerPixel, cam.maxDepth,
        cam.vfov, cam.lookFrom, cam.lookAt, cam.vup,
        cam.defocusAngle, cam.focusDist, cam.background
    )
    camera.render(world)
}

fun finalScene(imageWidth: Int, samplesPerPixel: Int, maxDepth: Int) {
    val world = finalSceneWorld(imageWidth, samplesPerPixel, maxDepth)
    val cam = finalSceneCamera(imageWidth)
    val camera = Camera(
        cam.aspectRatio, cam.imageWidth, cam.samplesPerPixel, cam.maxDepth,
        cam.vfov, cam.lookFrom, cam.lookAt, cam.vup,
        cam.defocusAngle, cam.focusDist, cam.background
    )
    camera.render(world)
}

// ============================================================================
// Predefined scene specs (for the GUI)
// ============================================================================

val predefinedScenes: List<SceneSpec> = listOf(
    SceneSpec(
        "Cornell box",
        cornellBoxCamera(),
        "image_cornell_box.ppm",
        { cornellBoxWorld() }
    ),
    SceneSpec(
        "Cornell box smoke",
        cornellSmokeCamera(),
        "image_cornell_smoke.ppm",
        { cornellSmokeWorld() }
    ),
    SceneSpec(
        "Bouncing balls",
        bouncingBallsCamera(),
        "image_bouncing_balls.ppm",
        { bouncingBallsWorld() }
    ),
    SceneSpec(
        "Checkered spheres",
        checkeredSpheresCamera(),
        "image_checkered_spheres.ppm",
        { checkeredSpheresWorld() }
    ),
    SceneSpec(
        "Perlin spheres",
        perlinSpheresCamera(),
        "image_perlin_spheres.ppm",
        { perlinSpheresWorld() }
    ),
    SceneSpec(
        "Quads",
        quadsCamera(),
        "image_quads.ppm",
        { quadsWorld() }
    ),
    SceneSpec(
        "Simple light",
        simpleLightCamera(),
        "image_simple_light.ppm",
        { simpleLightWorld() }
    )
)

fun findSpecByName(name: String): SceneSpec? = predefinedScenes.find { it.name == name }
