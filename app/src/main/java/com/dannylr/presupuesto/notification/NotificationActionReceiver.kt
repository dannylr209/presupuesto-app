package com.dannylr.presupuesto.notification

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dannylr.presupuesto.data.AppDatabase
import com.dannylr.presupuesto.data.ExpenseEntity
import com.dannylr.presupuesto.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Recibe el toque en los botones "Agregar" / "Descartar" de la notificación
 * de "gasto detectado" y guarda (o no) el gasto en la base de datos local.
 */
class NotificationActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_ADD = "com.dannylr.presupuesto.ACTION_ADD"
        const val ACTION_DISMISS = "com.dannylr.presupuesto.ACTION_DISMISS"
        const val EXTRA_AMOUNT = "extra_amount"
        const val EXTRA_CATEGORY_ID = "extra_category_id"
        const val EXTRA_DESC = "extra_desc"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, -1)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (notifId != -1) manager.cancel(notifId)

        if (intent.action != ACTION_ADD) return

        val amount = intent.getDoubleExtra(EXTRA_AMOUNT, 0.0)
        val categoryId = intent.getStringExtra(EXTRA_CATEGORY_ID) ?: "otros"
        val desc = intent.getStringExtra(EXTRA_DESC) ?: ""
        if (amount <= 0.0) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val settings = SettingsRepository(context)
                val monthKey = settings.monthKey.first()

                db.expenseDao().insert(
                    ExpenseEntity(
                        amount = amount,
                        categoryId = categoryId,
                        desc = desc,
                        timestamp = System.currentTimeMillis(),
                        monthKey = monthKey,
                        fromNotification = true
                    )
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
