package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.entity.ClothingOrderEntity
import com.example.domain.model.OrderStatus
import com.example.util.Formatters

class DeliveryReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val orderNumber = intent.getStringExtra(EXTRA_ORDER_NUMBER) ?: return
        val customerName = intent.getStringExtra(EXTRA_CUSTOMER_NAME) ?: "Customer"
        val dueLabel = intent.getStringExtra(EXTRA_DUE_LABEL) ?: "Upcoming delivery"
        val orderId = intent.getLongExtra(EXTRA_ORDER_ID, 0L)
        DeliveryReminderManager.showNotification(
            context = context,
            notificationId = orderId.toInt(),
            title = "Delivery Reminder: $orderNumber",
            body = "$customerName • $dueLabel"
        )
    }

    companion object {
        const val EXTRA_ORDER_ID = "order_id"
        const val EXTRA_ORDER_NUMBER = "order_number"
        const val EXTRA_CUSTOMER_NAME = "customer_name"
        const val EXTRA_DUE_LABEL = "due_label"
    }
}

object DeliveryReminderManager {
    private const val CHANNEL_ID = "stitchpro_deliveries"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Order Delivery Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts for upcoming and overdue garment deliveries"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun scheduleOrderReminder(
        context: Context,
        order: ClothingOrderEntity,
        customerName: String,
        daysBefore: Int,
        enabled: Boolean
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DeliveryReminderReceiver::class.java).apply {
            putExtra(DeliveryReminderReceiver.EXTRA_ORDER_ID, order.id)
            putExtra(DeliveryReminderReceiver.EXTRA_ORDER_NUMBER, order.orderNumber)
            putExtra(DeliveryReminderReceiver.EXTRA_CUSTOMER_NAME, customerName)
            putExtra(
                DeliveryReminderReceiver.EXTRA_DUE_LABEL,
                "${order.clothingCategory} due ${Formatters.formatDate(order.expectedDeliveryDate)}"
            )
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            order.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val status = OrderStatus.fromName(order.status)
        if (!enabled || status == OrderStatus.DELIVERED || status == OrderStatus.CANCELLED) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val triggerAt = (order.expectedDeliveryDate - daysBefore * 24L * 60L * 60L * 1000L)
        if (triggerAt > System.currentTimeMillis()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun sendDueSummaryNotification(
        context: Context,
        dueTodayCount: Int,
        overdueCount: Int
    ) {
        if (dueTodayCount == 0 && overdueCount == 0) return
        val summary = buildString {
            if (overdueCount > 0) append("$overdueCount overdue")
            if (overdueCount > 0 && dueTodayCount > 0) append(" • ")
            if (dueTodayCount > 0) append("$dueTodayCount due today")
        }
        showNotification(
            context = context,
            notificationId = 9001,
            title = "StitchPro Delivery Schedule",
            body = "$summary. Open Delivery Calendar to review."
        )
    }
}
