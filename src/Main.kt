import java.io.File
import kotlin.math.sqrt

fun main() {
    val world = HittableList()

    val matGround = Lambertian(Color(0.8, 0.8, 0.0))
    val matCenter = Lambertian(Color(0.1, 0.2, 0.5))
    val matLeft = Dielectric(1.5)
    val matBubble = Dielectric(1.00 / 1.50)
    val matRight = Metal(Color(0.8, 0.6, 0.2), 1.0)

    world.add(Sphere(Vec3(0.0, -100.5, -1.0), 100.0, matGround))
    world.add(Sphere(Vec3(0.0, 0.0, -1.2), 0.5, matCenter))
    world.add(Sphere(Vec3(-1.0, 0.0, -1.0), 0.5, matLeft))
    world.add(Sphere(Vec3(-1.0, 0.0, -1.0), 0.4, matBubble))
    world.add(Sphere(Vec3(1.0, 0.0, -1.0), 0.5, matRight))

    val cam = Camera(
        16.0 / 9.0,
        400,
        100,
        50,

        20.0,
        Vec3(-2.0, 2.0, 1.0),
        Vec3(0.0, 0.0, -1.0),
        Vec3(0.0, 1.0, 0.0),

        10.0,
        3.4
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