import java.io.File
import kotlin.math.sqrt
import kotlin.random.Random

fun main() {
    val world = HittableList()

    val groundMaterial = Lambertian(Color(0.5, 0.5, 0.5))
    world.add(Sphere(Vec3(0.0, -1000.0, 0.0), 1000.0, groundMaterial))

    for (a in -11..<11) {
        for (b in -11..<11) {
            val chooseMat = Random.nextDouble()
            val center = Vec3(a + 0.9 * Random.nextDouble(), 0.2, b + 0.9 * Random.nextDouble())

            if ((center - Vec3(4.0, 0.2, 0.0)).length() > 0.9) {
                val sphereMaterial: Material = when {
                    chooseMat < 0.8 -> {
                        // diffuse
                        Lambertian(randomVec3() * randomVec3())
                    }
                    chooseMat < 0.95 -> {
                        // metal
                        Metal(randomVec3(0.5, 1.0), Random.nextDouble(0.0, 0.5))
                    }
                    else -> {
                        // glass
                        Dielectric(1.5)
                    }
                }
                world.add(Sphere(center, 0.2, sphereMaterial))
            }
        }
    }

    world.add(Sphere(Vec3(0.0, 1.0, 0.0), 1.0, Dielectric(1.5)))
    world.add(Sphere(Vec3(-4.0, 1.0, 0.0), 1.0, Lambertian(Color(0.4, 0.2, 0.1))))
    world.add(Sphere(Vec3(4.0, 1.0, 0.0), 1.0, Metal(Color(0.7, 0.6, 0.5), 0.0)))

    val cam = Camera(
        16.0 / 9.0,
        1200,
        500,
        50,

        20.0,
        Vec3(13.0, 2.0, 3.0),
        Vec3(0.0, 0.0, 0.0),
        Vec3(0.0, 1.0, 0.0),

        0.6,
        10.0
    )

    cam.render(world)

}

fun hitSphere(center: Vec3, radius: Double, r: Ray) : Double {
    val oc = center - r.origin
    val a = r.direction.dot(r.direction)
    val b = -2.0 * r.direction.dot(oc)
    val c = oc.dot(oc) - radius * radius

    val discriminant = b * b - 4 * a * c

    return if (discriminant < 0) {
        -1.0
    } else {
        (-b - sqrt(discriminant)) / (2.0 * a)
    }
}