import kotlin.math.sqrt

class Sphere(
    val center: Vec3,
    val radius: Double,
    val mat: Material
) : Hittable {

    override fun hit(r: Ray, rayT: Interval): HitRecord? {
        val oc = center - r.origin
        val a = r.direction.lengthSquared()
        val h = r.direction.dot(oc)
        val c = oc.lengthSquared() - radius * radius

        val discriminant = h * h - a * c
        if (discriminant < 0) return null

        val sqrtd = sqrt(discriminant)

        var root = (h - sqrtd) / a
        if (!rayT.surrounds(root)) {
            root = (h + sqrtd) / a
            if (!rayT.surrounds(root)) {
                return null
            }
        }

        val p = r.at(root)
        val outwardNormal = (p - center) / radius

        val hr = HitRecord(p, outwardNormal, mat, root, true)
        hr.setFaceNormal(r, outwardNormal)

        return hr
    }
}