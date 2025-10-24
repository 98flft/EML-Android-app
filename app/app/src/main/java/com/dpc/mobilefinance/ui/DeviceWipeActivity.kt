package com.dpc.mobilefinance.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.dpc.mobilefinance.R
import com.dpc.mobilefinance.adapter.WipeCommandAdapter
import com.dpc.mobilefinance.databinding.ActivityDeviceWipeBinding
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.viewmodel.DeviceWipeViewModel

class DeviceWipeActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityDeviceWipeBinding
    private lateinit var viewModel: DeviceWipeViewModel
    private lateinit var wipeCommandAdapter: WipeCommandAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDeviceWipeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupViewModel()
        setupUI()
        observeViewModel()
        loadData()
    }
    
    private fun setupViewModel() {
        viewModel = ViewModelProvider(this)[DeviceWipeViewModel::class.java]
    }
    
    private fun setupUI() {
        // Setup toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Device Wipe Management"
        
        // Setup RecyclerView
        wipeCommandAdapter = WipeCommandAdapter { command ->
            onWipeCommandClick(command)
        }
        binding.recyclerViewWipeCommands.apply {
            layoutManager = LinearLayoutManager(this@DeviceWipeActivity)
            adapter = wipeCommandAdapter
        }
        
        // Setup refresh
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshData()
        }
        
        // Setup action buttons
        binding.btnEmergencyWipe.setOnClickListener {
            showEmergencyWipeDialog()
        }
        
        binding.btnSafetyCheck.setOnClickListener {
            viewModel.performSafetyCheck()
        }
        
        binding.btnRefresh.setOnClickListener {
            viewModel.refreshData()
        }
    }
    
    private fun observeViewModel() {
        viewModel.pendingWipeCommands.observe(this) { commands ->
            wipeCommandAdapter.submitList(commands)
            updateWipeCommandsUI(commands)
        }
        
        viewModel.wipeHistory.observe(this) { history ->
            updateWipeHistoryUI(history)
        }
        
        viewModel.safetyCheck.observe(this) { safetyCheck ->
            updateSafetyCheckUI(safetyCheck)
        }
        
        viewModel.confirmationRequired.observe(this) { command ->
            if (command != null) {
                showWipeConfirmationDialog(command)
            }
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
        
        viewModel.wipeResult.observe(this) { result ->
            if (result != null) {
                showWipeResultDialog(result)
                viewModel.clearError()
            }
        }
    }
    
    private fun loadData() {
        viewModel.refreshData()
    }
    
    private fun updateWipeCommandsUI(commands: List<DeviceWipeCommand>) {
        if (commands.isEmpty()) {
            binding.tvNoCommands.visibility = android.view.View.VISIBLE
            binding.recyclerViewWipeCommands.visibility = android.view.View.GONE
        } else {
            binding.tvNoCommands.visibility = android.view.View.GONE
            binding.recyclerViewWipeCommands.visibility = android.view.View.VISIBLE
        }
        
        binding.tvPendingCount.text = "${commands.size}"
    }
    
    private fun updateWipeHistoryUI(history: List<WipeResult>) {
        binding.tvHistoryCount.text = "${history.size}"
        
        val completedCount = history.count { it.status == WipeStatus.COMPLETED }
        val failedCount = history.count { it.status == WipeStatus.FAILED }
        
        binding.tvCompletedCount.text = "$completedCount"
        binding.tvFailedCount.text = "$failedCount"
    }
    
    private fun updateSafetyCheckUI(safetyCheck: WipeSafetyCheck) {
        binding.tvBatteryLevel.text = "${safetyCheck.batteryLevel}%"
        binding.tvChargingStatus.text = if (safetyCheck.isCharging) "Charging" else "Not Charging"
        binding.tvNetworkStatus.text = if (safetyCheck.networkConnected) "Connected" else "Disconnected"
        binding.tvStorageSpace.text = "${safetyCheck.storageSpace / (1024 * 1024)} MB"
        
        if (safetyCheck.canPerformWipe) {
            binding.tvSafetyStatus.text = "Safe to Wipe"
            binding.tvSafetyStatus.setTextColor(getColor(R.color.status_paid))
        } else {
            binding.tvSafetyStatus.text = "Not Safe to Wipe"
            binding.tvSafetyStatus.setTextColor(getColor(R.color.status_overdue))
        }
        
        // Show warnings
        if (safetyCheck.warnings.isNotEmpty()) {
            binding.tvWarnings.text = safetyCheck.warnings.joinToString("\n")
            binding.tvWarnings.visibility = android.view.View.VISIBLE
        } else {
            binding.tvWarnings.visibility = android.view.View.GONE
        }
    }
    
    private fun onWipeCommandClick(command: DeviceWipeCommand) {
        when (command.status) {
            WipeStatus.CONFIRMATION_REQUIRED -> {
                showWipeConfirmationDialog(command)
            }
            WipeStatus.PENDING -> {
                showWipeCommandDetailsDialog(command)
            }
            else -> {
                showWipeCommandDetailsDialog(command)
            }
        }
    }
    
    private fun showWipeConfirmationDialog(command: DeviceWipeCommand) {
        val dialog = WipeConfirmationDialogFragment.newInstance(command)
        dialog.setOnWipeConfirmedListener { confirmationCode ->
            viewModel.confirmWipeCommand(
                commandId = command.id,
                confirmationCode = confirmationCode,
                confirmedBy = "mobile_app"
            )
        }
        dialog.setOnWipeCancelledListener {
            viewModel.cancelWipeCommand(
                commandId = command.id,
                reason = "User cancelled",
                cancelledBy = "mobile_app"
            )
        }
        dialog.show(supportFragmentManager, "wipe_confirmation_dialog")
    }
    
    private fun showWipeCommandDetailsDialog(command: DeviceWipeCommand) {
        val message = buildString {
            appendLine("Wipe Type: ${viewModel.formatWipeType(command.wipeType)}")
            appendLine("Reason: ${viewModel.formatWipeReason(command.reason)}")
            appendLine("Status: ${viewModel.formatWipeStatus(command.status)}")
            appendLine("Initiated by: ${command.initiatedBy}")
            appendLine("Initiated at: ${viewModel.formatTimestamp(command.initiatedAt)}")
            if (!command.customMessage.isNullOrEmpty()) {
                appendLine("Message: ${command.customMessage}")
            }
        }
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Wipe Command Details")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
    
    private fun showWipeResultDialog(result: WipeResult) {
        val message = buildString {
            appendLine("Status: ${viewModel.formatWipeStatus(result.status)}")
            appendLine("Duration: ${result.duration}ms")
            appendLine("Completed at: ${viewModel.formatTimestamp(result.completedAt)}")
            if (!result.errorDetails.isNullOrEmpty()) {
                appendLine("Error: ${result.errorDetails}")
            }
            if (result.dataWiped != null) {
                appendLine("Data wiped: ${result.dataWiped.filesDeleted} files")
            }
        }
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Wipe Result")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
    
    private fun showEmergencyWipeDialog() {
        val reasons = arrayOf(
            "Device Stolen",
            "Device Lost",
            "Security Breach",
            "Payment Default"
        )
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Emergency Wipe")
            .setMessage("Select the reason for emergency wipe:")
            .setItems(reasons) { _, which ->
                val reason = when (which) {
                    0 -> WipeReason.THEFT
                    1 -> WipeReason.LOSS
                    2 -> WipeReason.SECURITY_BREACH
                    3 -> WipeReason.PERMANENT_DEFAULT
                    else -> WipeReason.THEFT
                }
                
                showEmergencyWipeConfirmation(reason)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showEmergencyWipeConfirmation(reason: WipeReason) {
        val message = "Are you sure you want to initiate an EMERGENCY WIPE? This will immediately erase all data on the device and cannot be undone!"
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("⚠️ EMERGENCY WIPE CONFIRMATION")
            .setMessage(message)
            .setPositiveButton("YES, EMERGENCY WIPE") { _, _ ->
                viewModel.sendEmergencyWipeRequest(
                    reason = reason,
                    emergencyCode = "WIPE123",
                    contactInfo = "Emergency Contact: +91-XXXX-XXXX"
                )
            }
            .setNegativeButton("Cancel", null)
            .setCancelable(false)
            .show()
    }
    
    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}

