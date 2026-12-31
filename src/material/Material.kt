package material

import hittable.HitRecord
import utils.Ray

interface Material {
    fun scatter(rIn: Ray, rec: HitRecord) : ScatterResult? = null
}