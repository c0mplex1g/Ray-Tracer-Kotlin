data class HitRecord(
    val p: Vec3,
    var normal: Vec3,
    val mat: Material,
    val t: Double,
    var frontFace: Boolean
) {
    fun setFaceNormal(r: Ray, outwardNormal: Vec3) {
        frontFace = r.direction.dot(outwardNormal) < 0
        normal = if (frontFace) outwardNormal else -outwardNormal
    }
}

interface Hittable {
    fun hit(r: Ray, rayT: Interval) : HitRecord?

    fun boundingBox() : AABB
}