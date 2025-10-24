package com.dpc.mobilefinance.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.dpc.mobilefinance.R
import com.dpc.mobilefinance.adapter.PendingActionAdapter
import com.dpc.mobilefinance.adapter.RealTimeUpdateAdapter
import com.dpc.mobilefinance.adapter.SyncEventAdapter
import com.dpc.mobilefinance.databinding.ActivityDataSyncBinding
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.viewmodel.SyncViewModel

class DataSyncActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityDataSyncBinding
    private lateinit var viewModel: SyncViewModel
    private lateinit var pendingActionAdapter: PendingActionAdapter
    private lateinit var realTimeUpdateAdapter: RealTimeUpdateAdapter
    private lateinit var syncEventAdapter: SyncEventAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDataSyncBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupViewModel()
        setupUI()
        observeViewModel()
        loadData()
    }
    
    private fun setupViewModel() {
        viewModel = ViewModelProvider(this)[SyncViewModel::class.java]
    }
    
    private fun setupUI() {
        // Setup toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Data Synchronization"
        
        // Setup RecyclerViews
        setupRecyclerViews()
        
        // Setup refresh
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshData()
        }
        
        // Setup action buttons
        binding.btnFullSync.setOnClickListener {
            viewModel.performFullSync()
        }
        
        binding.btnIncrementalSync.setOnClickListener {
            viewModel.performIncrementalSync()
        }
        
        binding.btnSyncDeviceStatus.setOnClickListener {
            viewModel.syncDeviceStatus()
        }
        
        binding.btnSyncEmiPayment.setOnClickListener {
            viewModel.syncEmiPayment()
        }
        
        binding.btnSyncLocation.setOnClickListener {
            viewModel.syncLocation()
        }
        
        binding.btnStartSyncService.setOnClickListener {
            viewModel.startSyncService()
        }
        
        binding.btnStopSyncService.setOnClickListener {
            viewModel.stopSyncService()
        }
        
        binding.btnForceSync.setOnClickListener {
            viewModel.forceSync()
        }
        
        binding.btnSyncSettings.setOnClickListener {
            showSyncSettingsDialog()
        }
    }
    
    private fun setupRecyclerViews() {
        // Pending Actions RecyclerView
        pendingActionAdapter = PendingActionAdapter { action ->
            onPendingActionClick(action)
        }
        binding.recyclerViewPendingActions.apply {
            layoutManager = LinearLayoutManager(this@DataSyncActivity)
            adapter = pendingActionAdapter
        }
        
        // Real-time Updates RecyclerView
        realTimeUpdateAdapter = RealTimeUpdateAdapter { update ->
            onRealTimeUpdateClick(update)
        }
        binding.recyclerViewRealTimeUpdates.apply {
            layoutManager = LinearLayoutManager(this@DataSyncActivity)
            adapter = realTimeUpdateAdapter
        }
        
        // Sync Events RecyclerView
        syncEventAdapter = SyncEventAdapter { event ->
            onSyncEventClick(event)
        }
        binding.recyclerViewSyncEvents.apply {
            layoutManager = LinearLayoutManager(this@DataSyncActivity)
            adapter = syncEventAdapter
        }
    }
    
    private fun observeViewModel() {
        viewModel.syncConfig.observe(this) { config ->
            updateSyncConfigUI(config)
        }
        
        viewModel.syncStatistics.observe(this) { statistics ->
            updateSyncStatisticsUI(statistics)
        }
        
        viewModel.syncHealth.observe(this) { health ->
            updateSyncHealthUI(health)
        }
        
        viewModel.pendingActions.observe(this) { actions ->
            pendingActionAdapter.submitList(actions)
            updatePendingActionsUI(actions)
        }
        
        viewModel.realTimeUpdates.observe(this) { updates ->
            realTimeUpdateAdapter.submitList(updates)
            updateRealTimeUpdatesUI(updates)
        }
        
        viewModel.syncEvents.observe(this) { events ->
            syncEventAdapter.submitList(events)
            updateSyncEventsUI(events)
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
        
        viewModel.lastSyncTime.observe(this) { lastSyncTime ->
            updateLastSyncTimeUI(lastSyncTime)
        }
        
        viewModel.isSyncActive.observe(this) { isActive ->
            updateSyncServiceUI(isActive)
        }
    }
    
    private fun loadData() {
        viewModel.refreshData()
    }
    
    private fun updateSyncConfigUI(config: SyncConfig?) {
        config?.let {
            binding.tvSyncInterval.text = "${it.syncInterval / 60000} minutes"
            binding.tvLocationSyncInterval.text = "${it.locationSyncInterval / 60000} minutes"
            binding.tvEmiSyncInterval.text = "${it.emiSyncInterval / 60000} minutes"
            binding.tvMaxRetries.text = "${it.maxRetries}"
            binding.tvRetryDelay.text = "${it.retryDelay / 1000} seconds"
            
            binding.tvOfflineSyncEnabled.text = if (it.enableOfflineSync) "Enabled" else "Disabled"
            binding.tvRealTimeSyncEnabled.text = if (it.enableRealTimeSync) "Enabled" else "Disabled"
            binding.tvLocationSyncEnabled.text = if (it.enableLocationSync) "Enabled" else "Disabled"
            binding.tvEmiSyncEnabled.text = if (it.enableEmiSync) "Enabled" else "Disabled"
            binding.tvNotificationSyncEnabled.text = if (it.enableNotificationSync) "Enabled" else "Disabled"
        }
    }
    
    private fun updateSyncStatisticsUI(statistics: SyncStatistics?) {
        statistics?.let {
            binding.tvTotalSyncs.text = "${it.totalSyncs}"
            binding.tvSuccessfulSyncs.text = "${it.successfulSyncs}"
            binding.tvFailedSyncs.text = "${it.failedSyncs}"
            binding.tvAverageSyncTime.text = viewModel.formatDuration(it.averageSyncTime)
            binding.tvTotalDataTransferred.text = "${it.totalDataTransferred / 1024} KB"
            binding.tvBatteryUsage.text = "${String.format("%.1f", it.batteryUsage)}%"
            binding.tvDataUsage.text = "${it.dataUsage / 1024} KB"
        }
    }
    
    private fun updateSyncHealthUI(health: SyncHealth?) {
        health?.let {
            binding.tvSyncHealthStatus.text = viewModel.getSyncHealthText(it)
            binding.tvSyncHealthStatus.setTextColor(viewModel.getSyncHealthColor(it))
            binding.tvHealthScore.text = "${String.format("%.1f", it.healthScore * 100)}%"
            binding.tvLastSuccessfulSync.text = viewModel.formatTimestamp(it.lastSuccessfulSync)
            binding.tvConsecutiveFailures.text = "${it.consecutiveFailures}"
            
            if (it.issues.isNotEmpty()) {
                binding.tvIssues.text = it.issues.joinToString(", ")
                binding.tvIssues.visibility = android.view.View.VISIBLE
            } else {
                binding.tvIssues.visibility = android.view.View.GONE
            }
            
            if (it.recommendations.isNotEmpty()) {
                binding.tvRecommendations.text = it.recommendations.joinToString(", ")
                binding.tvRecommendations.visibility = android.view.View.VISIBLE
            } else {
                binding.tvRecommendations.visibility = android.view.View.GONE
            }
        }
    }
    
    private fun updatePendingActionsUI(actions: List<DeviceActionSyncData>) {
        if (actions.isEmpty()) {
            binding.tvNoPendingActions.visibility = android.view.View.VISIBLE
            binding.recyclerViewPendingActions.visibility = android.view.View.GONE
        } else {
            binding.tvNoPendingActions.visibility = android.view.View.GONE
            binding.recyclerViewPendingActions.visibility = android.view.View.VISIBLE
        }
        
        binding.tvPendingActionsCount.text = "${actions.size}"
    }
    
    private fun updateRealTimeUpdatesUI(updates: List<RealTimeUpdate>) {
        if (updates.isEmpty()) {
            binding.tvNoRealTimeUpdates.visibility = android.view.View.VISIBLE
            binding.recyclerViewRealTimeUpdates.visibility = android.view.View.GONE
        } else {
            binding.tvNoRealTimeUpdates.visibility = android.view.View.GONE
            binding.recyclerViewRealTimeUpdates.visibility = android.view.View.VISIBLE
        }
        
        binding.tvRealTimeUpdatesCount.text = "${updates.size}"
    }
    
    private fun updateSyncEventsUI(events: List<SyncEvent>) {
        if (events.isEmpty()) {
            binding.tvNoSyncEvents.visibility = android.view.View.VISIBLE
            binding.recyclerViewSyncEvents.visibility = android.view.View.GONE
        } else {
            binding.tvNoSyncEvents.visibility = android.view.View.GONE
            binding.recyclerViewSyncEvents.visibility = android.view.View.VISIBLE
        }
        
        binding.tvSyncEventsCount.text = "${events.size}"
    }
    
    private fun updateLastSyncTimeUI(lastSyncTime: Long) {
        if (lastSyncTime > 0) {
            binding.tvLastSyncTime.text = viewModel.formatTimestamp(lastSyncTime)
        } else {
            binding.tvLastSyncTime.text = "Never"
        }
    }
    
    private fun updateSyncServiceUI(isActive: Boolean) {
        binding.tvSyncServiceStatus.text = if (isActive) "Active" else "Inactive"
        binding.tvSyncServiceStatus.setTextColor(
            if (isActive) getColor(R.color.status_paid) else getColor(R.color.status_overdue)
        )
        
        binding.btnStartSyncService.isEnabled = !isActive
        binding.btnStopSyncService.isEnabled = isActive
    }
    
    private fun onPendingActionClick(action: DeviceActionSyncData) {
        // Show action details dialog
        showActionDetailsDialog(action)
    }
    
    private fun onRealTimeUpdateClick(update: RealTimeUpdate) {
        // Show update details dialog
        showUpdateDetailsDialog(update)
    }
    
    private fun onSyncEventClick(event: SyncEvent) {
        // Show event details dialog
        showEventDetailsDialog(event)
    }
    
    private fun showActionDetailsDialog(action: DeviceActionSyncData) {
        val message = buildString {
            appendLine("Type: ${viewModel.formatSyncType(SyncType.DEVICE_ACTION)}")
            appendLine("Action: ${action.actionType}")
            appendLine("Status: ${viewModel.formatActionStatus(action.status)}")
            appendLine("Timestamp: ${viewModel.formatTimestamp(action.timestamp)}")
            appendLine("Retry Count: ${action.retryCount}/${action.maxRetries}")
            if (action.errorMessage != null) {
                appendLine("Error: ${action.errorMessage}")
            }
        }
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Action Details")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
    
    private fun showUpdateDetailsDialog(update: RealTimeUpdate) {
        val message = buildString {
            appendLine("Type: ${viewModel.formatUpdateType(update.updateType)}")
            appendLine("Priority: ${viewModel.formatUpdatePriority(update.priority)}")
            appendLine("Timestamp: ${viewModel.formatTimestamp(update.timestamp)}")
            if (update.data.isNotEmpty()) {
                appendLine("Data: ${update.data}")
            }
        }
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Update Details")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
    
    private fun showEventDetailsDialog(event: SyncEvent) {
        val message = buildString {
            appendLine("Type: ${event.eventType}")
            appendLine("Description: ${event.description}")
            appendLine("Severity: ${event.severity}")
            appendLine("Timestamp: ${viewModel.formatTimestamp(event.timestamp)}")
            if (event.data.isNotEmpty()) {
                appendLine("Data: ${event.data}")
            }
        }
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Event Details")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
    
    private fun showSyncSettingsDialog() {
        // TODO: Implement sync settings dialog
        Toast.makeText(this, "Sync Settings dialog - To be implemented", Toast.LENGTH_SHORT).show()
    }
    
    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}

