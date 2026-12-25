package com.dannylr.presupuesto.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Swift no entiende un `Flow` de Kotlin de forma nativa (no es una `AsyncSequence`),
 * así que acá le damos una manera simple de "escucharlo" sin depender de librerías
 * extra: `watch` arranca la colecta y llama a `onEach` con cada valor nuevo.
 *
 * Desde Swift:
 *   let job = repo.uiState.watch(scope: scope) { state in ... }
 *   // al desaparecer la vista: job.cancel(cause: nil)
 */
fun <T> Flow<T>.watch(scope: CoroutineScope, onEach: (T) -> Unit): Job =
    this.onEach { onEach(it) }.launchIn(scope)

/** Crea un `CoroutineScope` para que Swift lo use y lo cancele cuando corresponda. */
fun createRepositoryScope(): CoroutineScope =
    CoroutineScope(SupervisorJob() + Dispatchers.Main)

fun cancelScope(scope: CoroutineScope) {
    scope.cancel()
}
