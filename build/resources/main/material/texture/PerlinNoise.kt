package material.texture

import utils.Vec3
import utils.randomVec3
import kotlin.math.abs
import kotlin.math.floor
import kotlin.random.Random

class PerlinNoise() {
    private val pointCount = 256
    private val randVec = Array(pointCount) { randomVec3(-1.0, 1.0).unitVector() }
    private val permX = IntArray(pointCount)
    private val permY = IntArray(pointCount)
    private val permZ = IntArray(pointCount)

    init {
        perlinGeneratePerm(permX)
        perlinGeneratePerm(permY)
        perlinGeneratePerm(permZ)
    }

    fun noise(p: Vec3) : Double {
        val u = p.x - floor(p.x)
        val v = p.y - floor(p.y)
        val w = p.z - floor(p.z)

        val i = floor(p.x).toInt()
        val j = floor(p.y).toInt()
        val k = floor(p.z).toInt()

        val c = Array(2) { Array(2) { Array(2) { Vec3() } } }

        for (di in 0..1) {
            for (dj in 0..1) {
                for (dk in 0..1) {
                    c[di][dj][dk] = randVec[
                                permX[(i+di) and 255] xor
                                permY[(j+dj) and 255] xor
                                permZ[(k+dk) and 255]
                    ]
                }
            }
        }

        return perlinInterpolation(c, u, v, w)
    }

    fun turb(p: Vec3, depth: Int) : Double {
        var accum = 0.0
        var temp = p
        var weight = 1.0

        for (i in 0..<depth) {
            accum += weight * noise(temp)
            weight *= 0.5
            temp *= 2
        }

        return abs(accum)
    }

    companion object {
        private fun perlinGeneratePerm(p: IntArray) {
            for (i in p.indices) {
                p[i] = i
            }

            permute(p, p.size)
        }

        private fun permute(p: IntArray, n: Int) {
            for (i in n-1 downTo 1) {
                val target = Random.nextInt(i+1)
                val tmp = p[i]
                p[i] = p[target]
                p[target] = tmp
            }
        }

        private fun trilinearInterpolation(c: Array<Array<DoubleArray>>, u: Double, v: Double, w: Double) : Double {
            var accum = 0.0

            for (i in 0..1) {
                for (j in 0..1) {
                    for (k in 0..1) {
                        accum += (i * u + (1 - i) * (1 - u)) *
                                (j * v + (1 - j) * (1 - v)) *
                                (k * w + (1 - k) * (1 - w)) *
                                c[i][j][k]
                    }
                }
            }

            return accum
        }

        private fun perlinInterpolation(c: Array<Array<Array<Vec3>>>, u: Double, v: Double, w: Double) : Double {
            val uu = u * u * (3 - 2 * u)
            val vv = v * v * (3 - 2 * v)
            val ww = w * w * (3 - 2 * w)
            var accum = 0.0

            for (i in 0..1) {
                for (j in 0..1) {
                    for (k in 0..1) {
                        val weightV = Vec3(u - i, v - j, w - k)
                        accum += (i * uu + (1 - i) * (1 - uu)) *
                                (j * vv + (1 - j) * (1 - vv)) *
                                (k * ww + (1 - k) * (1 - ww)) *
                                weightV.dot(c[i][j][k])
                    }
                }
            }

            return accum
        }
    }
}