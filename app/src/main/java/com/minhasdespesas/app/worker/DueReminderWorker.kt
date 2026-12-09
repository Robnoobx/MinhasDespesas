package com.minhasdespesas.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.minhasdespesas.app.MinhasDespesasApp
import com.minhasdespesas.app.util.formatCurrency
import com.minhasdespesas.app.util.resolveDueDate
import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

class DueReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MinhasDespesasApp ?: return Result.success()
        val today = LocalDate.now()
        val unpaid = app.container.expenseRepository.getUnpaidByMonth(today.monthValue, today.year)

        val dueSoonOrOverdue = unpaid.filter { expense ->
            val dueDate = resolveDueDate(expense.mesReferencia, expense.anoReferencia, expense.diaVencimento)
            val days = ChronoUnit.DAYS.between(today, dueDate)
            days <= 3
        }

        if (dueSoonOrOverdue.isNotEmpty()) {
            val total = dueSoonOrOverdue.fold(BigDecimal.ZERO) { acc, e -> acc.add(e.valor) }
            showNotification(
                count = dueSoonOrOverdue.size,
                totalFormatted = formatCurrency(total)
            )
        }

        return Result.success()
    }

    private fun showNotification(count: Int, totalFormatted: String) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Lembretes de Vencimento",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifica sobre contas próximas do vencimento ou atrasadas"
        }
        manager.createNotificationChannel(channel)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Contas próximas do vencimento")
            .setContentText("Você possui $count conta(s) pendente(s) totalizando $totalFormatted.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val CHANNEL_ID = "due_reminders_channel"
        private const val NOTIFICATION_ID = 1001
        private const val WORK_NAME = "due_reminder_daily_work"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DueReminderWorker>(1, TimeUnit.DAYS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
