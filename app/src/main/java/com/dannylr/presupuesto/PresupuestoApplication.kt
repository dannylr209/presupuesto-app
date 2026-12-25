package com.dannylr.presupuesto

import android.app.Application
import com.dannylr.presupuesto.data.AndroidPlatformContext

/**
 * Inicializa el Context que el módulo compartido (`:shared`) necesita para Room y
 * SharedPreferences. Corre antes que cualquier otro componente del proceso — incluido
 * `BankNotificationListenerService`, que Android puede arrancar solo (p.ej. después de
 * un reinicio) sin que `MainActivity` se haya abierto todavía.
 */
class PresupuestoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidPlatformContext.init(this)
    }
}
