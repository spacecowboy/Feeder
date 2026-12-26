package com.nononsenseapps.feeder.util

import android.content.SharedPreferences

/**
 * Database settings
 */
const val PREF_MAX_ITEM_COUNT_PER_FEED = "pref_max_item_count_per_feed"
const val PREF_MARK_AS_READ_AFTER_DAYS = "pref_mark_as_read_after_days"

fun SharedPreferences.getStringNonNull(
    key: String,
    defaultValue: String,
): String = getString(key, defaultValue) ?: defaultValue
