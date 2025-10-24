package com.dpc.mobilefinance

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.dpc.mobilefinance.databinding.ActivityMainBinding
import com.dpc.mobilefinance.receiver.DeviceAdminReceiver
import com.dpc.mobilefinance.ui.*
import com.dpc.mobilefinance.viewmodel.MainViewModel
import com.dpc.mobilefinance.viewmodel.DeviceControlViewModel
import com.dpc.mobilefinance.security.TokenManager

class MainActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityMainBinding
    private lateinit var devicePolicyManager: DevicePolicyManager
    private lateinit var adminComponent: ComponentName
    private lateinit var viewModel: MainViewModel
    private lateinit var deviceControlViewModel: DeviceControlViewModel
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Check authentication first
        if (!isUserAuthenticated()) {
            navigateToLogin()
            return
        }
        
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        initializeComponents()
        setupViewModel()
        setupUI()
        checkDeviceAdminStatus()
    }
    
    private fun initializeComponents() {
        devicePolicyManager = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponent = ComponentName(this, DeviceAdminReceiver::class.java)
    }
    
    private fun setupViewModel() {
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        deviceControlViewModel = ViewModelProvider(this)[DeviceControlViewModel::class.java]
        
        // Observe device admin status
        viewModel.isDeviceAdminActive.observe(this) { isActive ->
            updateDeviceAdminUI(isActive)
        }
        
        // Observe EMI payment status
        viewModel.emiPaymentStatus.observe(this) { status ->
            updatePaymentStatusUI(status)
        }
        
        // Observe device status
        viewModel.deviceStatus.observe(this) { status ->
            updateDeviceStatusUI(status)
        }
    }
    
    private fun setupUI() {
        binding.btnActivateAdmin.setOnClickListener {
            if (!devicePolicyManager.isAdminActive(adminComponent)) {
                activateDeviceAdmin()
            }
        }
        
        binding.btnLockDevice.setOnClickListener {
            if (devicePolicyManager.isAdminActive(adminComponent)) {
                lockDevice()
            } else {
                Toast.makeText(this, "Device Admin not activated", Toast.LENGTH_SHORT).show()
            }
        }
        
        binding.btnUnlockDevice.setOnClickListener {
            if (devicePolicyManager.isAdminActive(adminComponent)) {
                unlockDevice()
            } else {
                Toast.makeText(this, "Device Admin not activated", Toast.LENGTH_SHORT).show()
            }
        }
        
        binding.btnEnrollDevice.setOnClickListener {
            // Navigate to device enrollment
            startActivity(Intent(this, DeviceEnrollmentActivity::class.java))
        }
        
        binding.btnViewEmiPayments.setOnClickListener {
            // Navigate to EMI payments (you'll need to pass device ID)
            val intent = Intent(this, EmiPaymentActivity::class.java)
            intent.putExtra("device_id", "current_device_id") // Replace with actual device ID
            startActivity(intent)
        }
        
        binding.btnTestLock.setOnClickListener {
            // Test device lock functionality
            if (devicePolicyManager.isAdminActive(adminComponent)) {
                deviceControlViewModel.lockDevice("Test Lock", "This is a test lock for demonstration purposes")
            } else {
                Toast.makeText(this, "Device Admin not activated", Toast.LENGTH_SHORT).show()
            }
        }
        
        binding.btnTestUnlock.setOnClickListener {
            // Test device unlock functionality
            if (devicePolicyManager.isAdminActive(adminComponent)) {
                deviceControlViewModel.unlockDevice()
            } else {
                Toast.makeText(this, "Device Admin not activated", Toast.LENGTH_SHORT).show()
            }
        }
        
        binding.btnTestWipe.setOnClickListener {
            // Test device wipe functionality
            if (devicePolicyManager.isAdminActive(adminComponent)) {
                val intent = Intent(this, DeviceWipeActivity::class.java)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Device Admin not activated", Toast.LENGTH_SHORT).show()
            }
        }
        
        binding.btnLocationTracking.setOnClickListener {
            // Navigate to location tracking
            val intent = Intent(this, LocationTrackingActivity::class.java)
            startActivity(intent)
        }
        
        binding.btnNotifications.setOnClickListener {
            // Navigate to notifications
            val intent = Intent(this, NotificationActivity::class.java)
            startActivity(intent)
        }
        
        binding.btnDataSync.setOnClickListener {
            // Navigate to data sync
            val intent = Intent(this, DataSyncActivity::class.java)
            startActivity(intent)
        }
    }
    
    private fun checkDeviceAdminStatus() {
        val isActive = devicePolicyManager.isAdminActive(adminComponent)
        viewModel.updateDeviceAdminStatus(isActive)
    }
    
    private fun activateDeviceAdmin() {
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
        intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
        intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, 
            getString(R.string.device_admin_description))
        startActivityForResult(intent, REQUEST_CODE_ENABLE_ADMIN)
    }
    
    private fun lockDevice() {
        try {
            devicePolicyManager.lockNow()
            Toast.makeText(this, getString(R.string.device_locked), Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            Toast.makeText(this, "Failed to lock device: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun unlockDevice() {
        // Note: Unlocking requires user interaction or biometric authentication
        // This is a placeholder for unlock logic
        Toast.makeText(this, getString(R.string.device_unlocked), Toast.LENGTH_SHORT).show()
    }
    
    private fun updateDeviceAdminUI(isActive: Boolean) {
        binding.btnActivateAdmin.isEnabled = !isActive
        binding.btnActivateAdmin.text = if (isActive) {
            getString(R.string.device_admin_activated)
        } else {
            getString(R.string.activate_device_admin)
        }
        
        binding.btnLockDevice.isEnabled = isActive
        binding.btnUnlockDevice.isEnabled = isActive
    }
    
    private fun updatePaymentStatusUI(status: String) {
        binding.tvPaymentStatus.text = status
        // Update UI based on payment status
        when (status.lowercase()) {
            "paid" -> binding.tvPaymentStatus.setTextColor(getColor(R.color.status_paid))
            "overdue" -> binding.tvPaymentStatus.setTextColor(getColor(R.color.status_overdue))
            "due" -> binding.tvPaymentStatus.setTextColor(getColor(R.color.status_due))
        }
    }
    
    private fun updateDeviceStatusUI(status: String) {
        binding.tvDeviceStatus.text = status
        // Update UI based on device status
        when (status.lowercase()) {
            "locked" -> binding.tvDeviceStatus.setTextColor(getColor(R.color.status_locked))
            "unlocked" -> binding.tvDeviceStatus.setTextColor(getColor(R.color.status_unlocked))
        }
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        when (requestCode) {
            REQUEST_CODE_ENABLE_ADMIN -> {
                if (resultCode == RESULT_OK) {
                    Toast.makeText(this, getString(R.string.device_admin_activated), Toast.LENGTH_SHORT).show()
                    checkDeviceAdminStatus()
                } else {
                    Toast.makeText(this, "Device Admin activation cancelled", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun isUserAuthenticated(): Boolean {
        val tokenManager = TokenManager.getInstance(this)
        return tokenManager.isLoggedIn()
    }
    
    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
    
    companion object {
        private const val REQUEST_CODE_ENABLE_ADMIN = 1001
    }
}
