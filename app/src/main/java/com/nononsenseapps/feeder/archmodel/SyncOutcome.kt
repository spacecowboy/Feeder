package com.nononsenseapps.feeder.archmodel

/**
 * The result of the most recent feed sync, as far as the UI is concerned.
 *
 * `null` means no sync has completed since the current refresh was requested.
 */
enum class SyncOutcome {
    Success,
    Failure,
}
