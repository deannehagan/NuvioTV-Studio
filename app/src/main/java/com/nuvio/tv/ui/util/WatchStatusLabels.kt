package com.nuvio.tv.ui.util

import com.nuvio.tv.R
import com.nuvio.tv.domain.model.WatchStatus

val WatchStatus.labelRes: Int
    get() = when (this) {
        WatchStatus.PLANNING -> R.string.library_status_planning
        WatchStatus.WATCHING -> R.string.library_status_watching
        WatchStatus.COMPLETED -> R.string.library_status_completed
        WatchStatus.ON_HOLD -> R.string.library_status_on_hold
        WatchStatus.DROPPED -> R.string.library_status_dropped
    }
