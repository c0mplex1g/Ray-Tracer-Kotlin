class Interval(
    val min: Double = Double.POSITIVE_INFINITY,
    val max: Double = Double.NEGATIVE_INFINITY
) {
    fun size() : Double = max - min

    fun contains(x: Double) : Boolean = x in min..max

    fun surrounds(x: Double) : Boolean = min < x && x < max

    fun clamp(x: Double) : Double {
        if (x < min) return min
        if (x > max) return max
        return x
    }
}

val empty = Interval()
val universe = Interval(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY)