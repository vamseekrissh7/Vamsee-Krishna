package com.quickactions.mobile

enum class CallRingerMode {
    NORMAL,
    VIBRATE,
    SILENT,
}

internal fun nextCallRingerMode(mode: CallRingerMode): CallRingerMode =
    when (mode) {
        CallRingerMode.NORMAL -> CallRingerMode.VIBRATE
        CallRingerMode.VIBRATE -> CallRingerMode.SILENT
        CallRingerMode.SILENT -> CallRingerMode.NORMAL
    }
