package com.gtpanel.module.ui

import android.content.Context

internal fun Context.dp(value: Float): Float = value * resources.displayMetrics.density

internal fun Context.dpInt(value: Float): Int = Math.round(dp(value))
