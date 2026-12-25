package com.dannylr.presupuesto.data

// kotlinx.datetime.Clock es un typealias deprecado hacia kotlin.time.Clock, pero no
// expone bien el companion `System` a través del alias — importamos el de verdad.
import kotlin.time.Clock

/** Reemplazo multiplataforma de `System.currentTimeMillis()`. */
fun nowEpochMillis(): Long = Clock.System.now().toEpochMilliseconds()
