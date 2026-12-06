package com.fyp.artryon

import kotlin.math.abs

/**
 * One Euro filter: heavy smoothing when the body is still (kills jitter),
 * light smoothing when it moves fast (no lag). Without this the clothes shake.
 *
 * Works on normalized (0..1) landmark coordinates.
 * Tune: raise [minCutoff] = less smoothing when still; raise [beta] = less lag when moving.
 */
class OneEuroFilter(
    private val minCutoff: Double = 1.5,
    private val beta: Double = 30.0,
    private val dCutoff: Double = 1.0,
) {
    private var xPrev = 0.0
    private var dxPrev = 0.0
    private var tPrev = -1.0

    private fun alpha(cutoff: Double, dt: Double): Double {
        val tau = 1.0 / (2.0 * Math.PI * cutoff)
        return 1.0 / (1.0 + tau / dt)
    }

    fun filter(x: Double, tSeconds: Double): Double {
        if (tPrev < 0) {
            tPrev = tSeconds
            xPrev = x
            dxPrev = 0.0
            return x
        }
        val dt = (tSeconds - tPrev).coerceAtLeast(1e-3)
        tPrev = tSeconds

        val dx = (x - xPrev) / dt
        val aD = alpha(dCutoff, dt)
        val dxHat = aD * dx + (1 - aD) * dxPrev
        dxPrev = dxHat

        val cutoff = minCutoff + beta * abs(dxHat)
        val a = alpha(cutoff, dt)
        val xHat = a * x + (1 - a) * xPrev
        xPrev = xHat
        return xHat
    }

    fun reset() {
        tPrev = -1.0
        dxPrev = 0.0
    }
}
