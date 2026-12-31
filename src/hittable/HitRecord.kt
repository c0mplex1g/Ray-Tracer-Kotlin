package hittable

import utils.Ray
import utils.Vec3
import material.Material

data class HitRecord(
    val p: Vec3,
    var normal: Vec3,
    val mat: Material,
    val t: Double,
    var frontFace: Boolean,
    val u: Double,
    val v: Double
) {


    fun setFaceNormal(r: Ray, outwardNormal: Vec3) {
        frontFace = r.direction.dot(outwardNormal) < 0
        normal = if (frontFace) outwardNormal else -outwardNormal
    }
}