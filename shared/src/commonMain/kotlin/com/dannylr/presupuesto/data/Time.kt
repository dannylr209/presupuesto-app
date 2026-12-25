package com.dannylr.presupuesto.data

import kotlinx.datetime.Clock

/** Reemplazo multiplataforma de `System.currentTimeMillis()`. */
@Suppress("DEPRECATION")
fun nowEpochMillis(): Long = Clock.System.now().toEpochMilliseconds()
