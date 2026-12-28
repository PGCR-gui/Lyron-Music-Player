package com.tolete.player

/**
 * Peça solta em cima de cada barra do equalizador: é jogada quando a barra sobe e cai com uma
 * gravidade baixa. Alturas de 0 a 1 (1 = barra máxima).
 */
class LedCaps {
    var pos = FloatArray(0)
        private set
    private var vel = FloatArray(0)
    private var last = FloatArray(0)
    private var lastMs = 0L

    /** Avança até [nowMs]. Devolve true enquanto alguma peça ainda está no ar. */
    fun step(count: Int, nowMs: Long, height: (Int) -> Float): Boolean {
        if (pos.size != count) {
            pos = FloatArray(count)
            vel = FloatArray(count)
            last = FloatArray(count)
        }
        val dt = ((nowMs - lastMs) / 1000f).coerceIn(0f, 0.05f)
        lastMs = nowMs
        var flying = false
        for (i in 0 until count) {
            val h = height(i).coerceIn(0f, 1f)
            val rise = h - last[i]
            if (rise > 0.03f && h >= pos[i] - 0.03f) {
                pos[i] = maxOf(pos[i], h)
                vel[i] = (0.3f + rise * 1.5f).coerceAtMost(0.75f)
            }
            vel[i] -= 1.6f * dt
            pos[i] += vel[i] * dt
            if (pos[i] <= h) {
                pos[i] = h
                if (vel[i] < 0f) vel[i] = 0f
            }
            if (pos[i] > h + 0.005f) flying = true
            last[i] = h
        }
        return flying
    }
}
