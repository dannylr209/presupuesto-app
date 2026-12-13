package com.dannylr.presupuesto.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dannylr.presupuesto.data.AppDatabase
import com.dannylr.presupuesto.data.SettingsRepository
import com.dannylr.presupuesto.data.currencySymbolFor
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

private fun formatQ(value: Double, symbol: String): String = "$symbol%.2f".format(value)

private const val CHANNEL_ID = "recordatorios_pago"
private const val DAYS_BEFORE_TO_WARN = 3
private const val WORK_NAME = "payment_reminder_worker"

class PaymentReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val settings = SettingsRepository(applicationContext)
        val symbol = currencySymbolFor(settings.mainCurrencyCode.first())
        createChannel()

        val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)

        // Deudas con cuota y día de pago
        run {
            val debts = db.debtDao().observeAll().first()
            debts.filter { !it.isPaidOff && it.dueDay in 1..31 }.forEach { debt ->
                val daysUntil = daysUntilDue(today, debt.dueDay)
                if (daysUntil in 0..DAYS_BEFORE_TO_WARN) {
                    notify(
                        id = ("debt_" + debt.id).hashCode(),
                        title = "Pago próximo: ${debt.name}",
                        text = "Vence " + whenText(daysUntil) + " · " +
                            formatQ(if (debt.monthlyPayment > 0) debt.monthlyPayment else debt.remaining, symbol)
                    )
                }
            }
        }

        // Gastos recurrentes activos con día de cobro
        db.recurringExpenseDao().getActive().filter { it.dayOfMonth in 1..31 }.forEach { item ->
            val daysUntil = daysUntilDue(today, item.dayOfMonth)
            if (daysUntil in 0..DAYS_BEFORE_TO_WARN) {
                notify(
                    id = ("recurring_" + item.id).hashCode(),
                    title = "Pago próximo: ${item.name}",
                    text = "Vence " + whenText(daysUntil) + " · " + formatQ(item.amount, symbol)
                )
            }
        }

        return Result.success()
    }

    private fun daysUntilDue(today: Int, dueDay: Int): Int {
        // Aproximación simple dentro del mismo mes; si ya pasó, lo tratamos
        // como que vence el día dueDay del mes siguiente (no avisa hasta estar cerca).
        return if (dueDay >= today) {
            dueDay - today
        } else {
            999 // ya pasó este mes, no molestamos hasta que se acerque el próximo ciclo
        }
    }

    private fun whenText(daysUntil: Int): String = when (daysUntil) {
        0 -> "hoy"
        1 -> "mañana"
        else -> "en $daysUntil días"
    }

    private fun notify(id: Int, title: String, text: String) {
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, notification)
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Recordatorios de pago",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Avisos antes de que venza una deuda o un gasto recurrente"
        }
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<PaymentReminderWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
