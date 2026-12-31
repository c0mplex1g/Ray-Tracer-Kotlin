package material

import hittable.HitRecord
import utils.Color
import utils.Ray
import utils.Vec3

interface Material {
    fun scatter(rIn: Ray, rec: HitRecord) : ScatterResult? = null

    fun emitted(u: Double, v: Double, p: Vec3) : Color = Color(0.0, 0.0, 0.0)
}