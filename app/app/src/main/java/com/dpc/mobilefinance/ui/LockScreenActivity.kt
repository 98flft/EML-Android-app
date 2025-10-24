package com.dpc.mobilefinance.ui

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.dpc.mobilefinance.R
import com.dpc.mobilefinance.databinding.ActivityLockScreenBinding
import com.dpc.mobilefinance.model.LockScreenMessage
import java.text.SimpleDateFormat
import java.util.*

class LockScreenActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityLockScreenBinding
    private var lockScreenMessage: LockScreenMessage? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Make this activity appear over the lock screen
        setupLockScreenMode()
        
        binding = ActivityLockScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        loadLockScreenMessage()
        setupUI()
    }
    
    private fun setupLockScreenMode() {
        // Make the activity appear over the lock screen
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
        
        // Hide system UI
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        )
    }
    
    private fun loadLockScreenMessage() {
        val prefs = getSharedPreferences("lock_screen", Context.MODE_PRIVATE)
        
        lockScreenMessage = LockScreenMessage(
            title = prefs.getString("title", "Device Locked") ?: "Device Locked",
            message = prefs.getString("message", "Your device has been locked") ?: "Your device has been locked",
            contactInfo = prefs.getString("contact_info", null),
            paymentAmount = prefs.getFloat("payment_amount", 0f).toDouble().takeIf { it > 0 },
            dueDate = prefs.getLong("due_date", 0L).takeIf { it > 0 },
            showPaymentButton = prefs.getBoolean("show_payment_button", false),
            backgroundColor = prefs.getString("background_color", "#FF000000") ?: "#FF000000",
            textColor = prefs.getString("text_color", "#FFFFFFFF") ?: "#FFFFFFFF",
            buttonColor = prefs.getString("button_color", "#FF4CAF50") ?: "#FF4CAF50"
        )
    }
    
    private fun setupUI() {
        lockScreenMessage?.let { message ->
            // Set background color
            try {
                val backgroundColor = Color.parseColor(message.backgroundColor)
                binding.root.setBackgroundColor(backgroundColor)
            } catch (e: Exception) {
                binding.root.setBackgroundColor(Color.BLACK)
            }
            
            // Set text color
            try {
                val textColor = Color.parseColor(message.textColor)
                binding.tvTitle.setTextColor(textColor)
                binding.tvMessage.setTextColor(textColor)
                binding.tvContactInfo.setTextColor(textColor)
                binding.tvPaymentAmount.setTextColor(textColor)
                binding.tvDueDate.setTextColor(textColor)
            } catch (e: Exception) {
                // Use default white color
            }
            
            // Set content
            binding.tvTitle.text = message.title
            binding.tvMessage.text = message.message
            
            // Contact information
            if (!message.contactInfo.isNullOrEmpty()) {
                binding.tvContactInfo.text = message.contactInfo
                binding.tvContactInfo.visibility = View.VISIBLE
            } else {
                binding.tvContactInfo.visibility = View.GONE
            }
            
            // Payment amount
            if (message.paymentAmount != null && message.paymentAmount > 0) {
                binding.tvPaymentAmount.text = "Amount: ₹${String.format("%.2f", message.paymentAmount)}"
                binding.tvPaymentAmount.visibility = View.VISIBLE
            } else {
                binding.tvPaymentAmount.visibility = View.GONE
            }
            
            // Due date
            if (message.dueDate != null && message.dueDate > 0) {
                val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                val dueDateStr = dateFormat.format(Date(message.dueDate))
                binding.tvDueDate.text = "Due Date: $dueDateStr"
                binding.tvDueDate.visibility = View.VISIBLE
            } else {
                binding.tvDueDate.visibility = View.GONE
            }
            
            // Payment button
            if (message.showPaymentButton) {
                binding.btnMakePayment.visibility = View.VISIBLE
                try {
                    val buttonColor = Color.parseColor(message.buttonColor)
                    binding.btnMakePayment.setBackgroundColor(buttonColor)
                } catch (e: Exception) {
                    // Use default color
                }
                
                binding.btnMakePayment.setOnClickListener {
                    makePayment()
                }
            } else {
                binding.btnMakePayment.visibility = View.GONE
            }
            
            // Emergency contact button
            binding.btnEmergencyContact.setOnClickListener {
                contactSupport()
            }
            
            // Show current time
            updateCurrentTime()
            
            // Update time every minute
            val timer = Timer()
            timer.scheduleAtFixedRate(object : TimerTask() {
                override fun run() {
                    runOnUiThread {
                        updateCurrentTime()
                    }
                }
            }, 0, 60000) // Update every minute
        }
    }
    
    private fun updateCurrentTime() {
        val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val currentDate = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        binding.tvCurrentTime.text = currentTime
        binding.tvCurrentDate.text = currentDate
    }
    
    private fun makePayment() {
        // This would typically open a payment gateway or redirect to payment app
        Toast.makeText(this, "Redirecting to payment...", Toast.LENGTH_SHORT).show()
        
        // For now, just show a message
        // In a real implementation, you would:
        // 1. Open payment gateway
        // 2. Handle payment success/failure
        // 3. Send payment confirmation to backend
        // 4. Unlock device on successful payment
    }
    
    private fun contactSupport() {
        // This would typically open phone dialer or messaging app
        Toast.makeText(this, "Opening contact options...", Toast.LENGTH_SHORT).show()
        
        // For now, just show a message
        // In a real implementation, you would:
        // 1. Open phone dialer with support number
        // 2. Open messaging app with pre-filled message
        // 3. Open email client with support email
    }
    
    override fun onBackPressed() {
        // Prevent back button from dismissing the lock screen
        // The lock screen should only be dismissed when device is unlocked
    }
    
    override fun onUserLeaveHint() {
        // Prevent the activity from being minimized
        // Keep it in foreground
    }
    
    companion object {
        fun start(context: Context) {
            val intent = Intent(context, LockScreenActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}

