package com.quickactions.mobile

internal fun nextMediaVolume(currentVolume: Int, maxVolume: Int, lastNonZeroVolume: Int): Int {
    if (maxVolume <= 0 || currentVolume > 0) return 0
    return lastNonZeroVolume.coerceIn(1, maxVolume)
}

internal fun adjustMediaVolume(currentVolume: Int, maxVolume: Int, direction: Int): Int {
    if (maxVolume <= 0) return 0
    return (currentVolume + direction.coerceIn(-1, 1)).coerceIn(0, maxVolume)
}
