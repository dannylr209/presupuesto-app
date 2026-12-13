package com.dannylr.presupuesto.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.dannylr.presupuesto.data.AppDatabase
import com.dannylr.presupuesto.data.ExpenseParser
import com.dannylr.presupuesto.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Escucha TODAS las notificaciones del sistema (eso es lo que Android permite:
 * no se puede filtrar por "solo bancos" antes de que el permiso se conceda).
 * Una vez concedido el permiso de "Acceso a notificaciones" en Ajustes, filtramos
 * aquí mismo por las apps que el usuario marcó como "vigiladas" en la pantalla de Ajustes
 * de esta app, para no procesar notificaciones de WhatsApp, redes sociales, etc.
 */
class BankNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val CHANNEL_ID = "gastos_detectados"

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        super.onNotificationPosted(sbn)

        // Ignorar nuestras propias notificaciones para no crear un ciclo
        if (sbn.packageName == applicationContext.packageName) return

        scope.launch {
            val settings = SettingsRepository(applicationContext)
            val watched = settings.watchedPackages.first()

            if (watched.isEmpty() || sbn.packageName !in watched) return@launch

            val extras = sbn.notification.extras
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""
            val fullText = listOf(title, text, bigText).filter { it.isNotBlank() }.joinToString(" | ")

            if (fullText.isBlank()) return@launch

            val db = AppDatabase.getInstance(applicationContext)
            val categories = db.categoryDao().observeAll().first()

            val parsed = ExpenseParser.parse(fullText, categories) ?: return@launch

            postDetectedExpenseNotification(parsed, fullText)
        }
    }

    private fun postDetectedExpenseNotification(
        parsed: com.dannylr.presupuesto.data.ParsedExpense,
        rawText: String
    ) {
        val requestCode = System.currentTimeMillis().toInt()

        val addIntent = Intent(this, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_ADD
            putExtra(NotificationActionReceiver.EXTRA_AMOUNT, parsed.amount)
            putExtra(NotificationActionReceiver.EXTRA_CATEGORY_ID, parsed.guessedCategoryId)
            putExtra(NotificationActionReceiver.EXTRA_DESC, parsed.merchant ?: "")
            putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, requestCode)
        }
        val addPendingIntent = PendingIntent.getBroadcast(
            this, requestCode, addIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_DISMISS
            putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, requestCode)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            this, requestCode + 1, dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val merchantPart = parsed.merchant?.let { " en $it" } ?: ""
        val amountText = "Q%.2f".format(parsed.amount)

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Gasto detectado: $amountText")
            .setContentText("¿Agregarlo a tu presupuesto$merchantPart?")
            .setStyle(NotificationCompat.BigTextStyle().bigText(rawText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "Agregar", addPendingIntent)
            .addAction(0, "Descartar", dismissPendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(requestCode, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Gastos detectados",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avisos cuando se detecta un posible gasto en una notificación bancaria"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}
