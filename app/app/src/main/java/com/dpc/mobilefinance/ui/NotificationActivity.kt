package com.dpc.mobilefinance.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.dpc.mobilefinance.R
import com.dpc.mobilefinance.adapter.NotificationAdapter
import com.dpc.mobilefinance.databinding.ActivityNotificationBinding
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.viewmodel.NotificationViewModel

class NotificationActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityNotificationBinding
    private lateinit var viewModel: NotificationViewModel
    private lateinit var notificationAdapter: NotificationAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotificationBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupViewModel()
        setupUI()
        observeViewModel()
        loadData()
    }
    
    private fun setupViewModel() {
        viewModel = ViewModelProvider(this)[NotificationViewModel::class.java]
    }
    
    private fun setupUI() {
        // Setup toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Notifications"
        
        // Setup RecyclerView
        notificationAdapter = NotificationAdapter { notification ->
            onNotificationClick(notification)
        }
        binding.recyclerViewNotifications.apply {
            layoutManager = LinearLayoutManager(this@NotificationActivity)
            adapter = notificationAdapter
        }
        
        // Setup refresh
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshData()
        }
        
        // Setup action buttons
        binding.btnMarkAllRead.setOnClickListener {
            viewModel.markAllNotificationsAsRead()
        }
        
        binding.btnNotificationSettings.setOnClickListener {
            showNotificationSettingsDialog()
        }
        
        binding.btnTestEmiReminder.setOnClickListener {
            showTestEmiReminderDialog()
        }
        
        binding.btnTestOverdueAlert.setOnClickListener {
            showTestOverdueAlertDialog()
        }
        
        binding.btnTestDeviceLock.setOnClickListener {
            showTestDeviceLockDialog()
        }
        
        binding.btnTestEmergency.setOnClickListener {
            showTestEmergencyDialog()
        }
    }
    
    private fun observeViewModel() {
        viewModel.notificationHistory.observe(this) { notifications ->
            notificationAdapter.submitList(notifications)
            updateNotificationsUI(notifications)
        }
        
        viewModel.notificationSettings.observe(this) { settings ->
            updateSettingsUI(settings)
        }
        
        viewModel.fcmToken.observe(this) { token ->
            updateFCMTokenUI(token)
        }
        
        viewModel.isLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) android.view.View.VISIBLE else android.view.View.GONE
            binding.swipeRefresh.isRefreshing = isLoading
        }
        
        viewModel.errorMessage.observe(this) { errorMessage ->
            if (errorMessage != null) {
                Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }
    }
    
    private fun loadData() {
        viewModel.refreshData()
    }
    
    private fun updateNotificationsUI(notifications: List<NotificationData>) {
        if (notifications.isEmpty()) {
            binding.tvNoNotifications.visibility = android.view.View.VISIBLE
            binding.recyclerViewNotifications.visibility = android.view.View.GONE
        } else {
            binding.tvNoNotifications.visibility = android.view.View.GONE
            binding.recyclerViewNotifications.visibility = android.view.View.VISIBLE
        }
        
        val unreadCount = notifications.count { it.readAt == null }
        val totalCount = notifications.size
        
        binding.tvTotalCount.text = "$totalCount"
        binding.tvUnreadCount.text = "$unreadCount"
        
        // Update type breakdown
        val emiReminders = notifications.count { it.type == NotificationType.EMI_REMINDER }
        val overdueAlerts = notifications.count { it.type == NotificationType.EMI_OVERDUE }
        val deviceAlerts = notifications.count { it.type in listOf(NotificationType.DEVICE_LOCKED, NotificationType.DEVICE_UNLOCKED) }
        val locationAlerts = notifications.count { it.type in listOf(NotificationType.GEOFENCE_ALERT, NotificationType.LOCATION_ALERT) }
        val customMessages = notifications.count { it.type == NotificationType.CUSTOM_MESSAGE }
        
        binding.tvEmiRemindersCount.text = "$emiReminders"
        binding.tvOverdueAlertsCount.text = "$overdueAlerts"
        binding.tvDeviceAlertsCount.text = "$deviceAlerts"
        binding.tvLocationAlertsCount.text = "$locationAlerts"
        binding.tvCustomMessagesCount.text = "$customMessages"
    }
    
    private fun updateSettingsUI(settings: NotificationSettings?) {
        settings?.let {
            binding.tvEmiRemindersEnabled.text = if (it.emiRemindersEnabled) "Enabled" else "Disabled"
            binding.tvOverdueAlertsEnabled.text = if (it.overdueAlertsEnabled) "Enabled" else "Disabled"
            binding.tvDeviceAlertsEnabled.text = if (it.deviceAlertsEnabled) "Enabled" else "Disabled"
            binding.tvLocationAlertsEnabled.text = if (it.locationAlertsEnabled) "Enabled" else "Disabled"
            binding.tvPromotionalEnabled.text = if (it.promotionalEnabled) "Enabled" else "Disabled"
            binding.tvSystemUpdatesEnabled.text = if (it.systemUpdatesEnabled) "Enabled" else "Disabled"
            
            binding.tvSoundEnabled.text = if (it.soundEnabled) "Enabled" else "Disabled"
            binding.tvVibrationEnabled.text = if (it.vibrationEnabled) "Enabled" else "Disabled"
            binding.tvLedEnabled.text = if (it.ledEnabled) "Enabled" else "Disabled"
            binding.tvShowOnLockScreen.text = if (it.showOnLockScreen) "Enabled" else "Disabled"
            
            binding.tvQuietHoursEnabled.text = if (it.quietHoursEnabled) "Enabled" else "Disabled"
            binding.tvQuietHoursTime.text = "${it.quietHoursStart} - ${it.quietHoursEnd}"
            binding.tvReminderFrequency.text = it.reminderFrequency.name
            binding.tvMaxRemindersPerDay.text = "${it.maxRemindersPerDay}"
        }
    }
    
    private fun updateFCMTokenUI(token: String?) {
        if (token != null) {
            binding.tvFCMToken.text = token.take(20) + "..."
            binding.tvFCMStatus.text = "Connected"
            binding.tvFCMStatus.setTextColor(getColor(R.color.status_paid))
        } else {
            binding.tvFCMToken.text = "Not available"
            binding.tvFCMStatus.text = "Disconnected"
            binding.tvFCMStatus.setTextColor(getColor(R.color.status_overdue))
        }
    }
    
    private fun onNotificationClick(notification: NotificationData) {
        // Mark as read if not already read
        if (notification.readAt == null) {
            viewModel.markNotificationAsRead(notification.id)
        }
        
        // Track notification click
        viewModel.trackNotificationAction(
            notification.id,
            NotificationActionType.VIEW_PAYMENT,
            mapOf("notification_type" to notification.type.name)
        )
        
        // Handle notification action based on type
        when (notification.type) {
            NotificationType.EMI_REMINDER, NotificationType.EMI_OVERDUE -> {
                val intent = Intent(this, EmiPaymentActivity::class.java)
                intent.putExtra("emiPaymentId", notification.emiPaymentId)
                startActivity(intent)
            }
            NotificationType.DEVICE_LOCKED -> {
                val intent = Intent(this, LockScreenActivity::class.java)
                intent.putExtra("lockReason", "EMI Overdue")
                startActivity(intent)
            }
            NotificationType.GEOFENCE_ALERT, NotificationType.LOCATION_ALERT -> {
                val intent = Intent(this, LocationTrackingActivity::class.java)
                startActivity(intent)
            }
            else -> {
                // Show notification details
                showNotificationDetailsDialog(notification)
            }
        }
    }
    
    private fun showNotificationDetailsDialog(notification: NotificationData) {
        val message = buildString {
            appendLine("Type: ${viewModel.formatNotificationType(notification.type)}")
            appendLine("Priority: ${viewModel.formatNotificationPriority(notification.priority)}")
            appendLine("Message: ${notification.message}")
            appendLine("Created: ${viewModel.formatTimestamp(notification.createdAt)}")
            if (notification.sentAt != null) {
                appendLine("Sent: ${viewModel.formatTimestamp(notification.sentAt)}")
            }
            if (notification.deliveredAt != null) {
                appendLine("Delivered: ${viewModel.formatTimestamp(notification.deliveredAt)}")
            }
            if (notification.readAt != null) {
                appendLine("Read: ${viewModel.formatTimestamp(notification.readAt)}")
            }
            if (notification.actionRequired) {
                appendLine("Action Required: Yes")
            }
        }
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Notification Details")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
    
    private fun showNotificationSettingsDialog() {
        // TODO: Implement notification settings dialog
        Toast.makeText(this, "Notification Settings dialog - To be implemented", Toast.LENGTH_SHORT).show()
    }
    
    private fun showTestEmiReminderDialog() {
        val message = "Send test EMI reminder notification?"
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Test EMI Reminder")
            .setMessage(message)
            .setPositiveButton("Send") { _, _ ->
                viewModel.sendEmiReminder(
                    emiPaymentId = "test_emi_${System.currentTimeMillis()}",
                    dueDate = System.currentTimeMillis() + 86400000, // 1 day from now
                    amount = 1500.0
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showTestOverdueAlertDialog() {
        val message = "Send test EMI overdue alert notification?"
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Test EMI Overdue Alert")
            .setMessage(message)
            .setPositiveButton("Send") { _, _ ->
                viewModel.sendEmiOverdueAlert(
                    emiPaymentId = "test_emi_${System.currentTimeMillis()}",
                    overdueDays = 5,
                    amount = 1500.0,
                    lateFee = 150.0
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showTestDeviceLockDialog() {
        val message = "Send test device lock notification?"
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Test Device Lock")
            .setMessage(message)
            .setPositiveButton("Send") { _, _ ->
                viewModel.sendDeviceLockNotification(
                    lockReason = "EMI Overdue",
                    message = "Your device has been locked due to overdue EMI payment. Please make the payment to unlock your device.",
                    unlockInstructions = "Contact customer support or make payment through the app"
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showTestEmergencyDialog() {
        val message = "Send test emergency notification?"
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Test Emergency Notification")
            .setMessage(message)
            .setPositiveButton("Send") { _, _ ->
                viewModel.sendEmergencyNotification(
                    emergencyType = "Test Emergency",
                    message = "This is a test emergency notification. Please ignore.",
                    contactInfo = "Emergency Contact: +91-XXXX-XXXX"
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}

