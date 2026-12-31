package utils

class Ray(
    val origin: Vec3,
    val direction: Vec3,
    val time: Double
) {
    constructor(origin: Vec3, direction: Vec3) : this(origin, direction, 0.0)

    fun at(t: Double) = origin + t * direction
}