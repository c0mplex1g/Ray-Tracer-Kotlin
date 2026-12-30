import kotlin.math.max
import kotlin.math.min

class Interval(
    var min: Double = Double.POSITIVE_INFINITY,
    var max: Double = Double.NEGATIVE_INFINITY
) {
    constructor(a: Interval, b: Interval) : this(
        min(a.min, b.min),
        max(a.max, b.max)
    )

    fun size() : Double = max - min

    fun contains(x: Double) : Boolean = x in min..max

    fun surrounds(x: Double) : Boolean = min < x && x < max

    fun clamp(x: Double) : Double {
        if (x < min) return min
        if (x > max) return max
        return x
    }

    fun expand(delta: Double) : Interval {
        val padding = delta / 2
        return Interval(min - padding, max + padding)
    }
}

val empty = Interval()
val universe = Interval(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY)