package com.dpc.mobilefinance.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.dpc.mobilefinance.R
import com.dpc.mobilefinance.adapter.GeofenceAdapter
import com.dpc.mobilefinance.adapter.LocationAlertAdapter
import com.dpc.mobilefinance.databinding.ActivityLocationTrackingBinding
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.viewmodel.LocationViewModel

class LocationTrackingActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityLocationTrackingBinding
    private lateinit var viewModel: LocationViewModel
    private lateinit var geofenceAdapter: GeofenceAdapter
    private lateinit var alertAdapter: LocationAlertAdapter
    
    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineLocationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseLocationGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        
        if (fineLocationGranted && coarseLocationGranted) {
            viewModel.checkLocationPermissions()
            Toast.makeText(this, "Location permissions granted", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Location permissions required for tracking", Toast.LENGTH_LONG).show()
        }
    }
    
    private val backgroundLocationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.checkLocationPermissions()
            Toast.makeText(this, "Background location permission granted", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Background location permission required for continuous tracking", Toast.LENGTH_LONG).show()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLocationTrackingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupViewModel()
        setupUI()
        observeViewModel()
        checkPermissions()
    }
    
    private fun setupViewModel() {
        viewModel = ViewModelProvider(this)[LocationViewModel::class.java]
    }
    
    private fun setupUI() {
        // Setup toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Location Tracking"
        
        // Setup RecyclerViews
        geofenceAdapter = GeofenceAdapter { geofence ->
            onGeofenceClick(geofence)
        }
        binding.recyclerViewGeofences.apply {
            layoutManager = LinearLayoutManager(this@LocationTrackingActivity)
            adapter = geofenceAdapter
        }
        
        alertAdapter = LocationAlertAdapter { alert ->
            onAlertClick(alert)
        }
        binding.recyclerViewAlerts.apply {
            layoutManager = LinearLayoutManager(this@LocationTrackingActivity)
            adapter = alertAdapter
        }
        
        // Setup refresh
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshData()
        }
        
        // Setup action buttons
        binding.btnStartTracking.setOnClickListener {
            startLocationTracking()
        }
        
        binding.btnStopTracking.setOnClickListener {
            stopLocationTracking()
        }
        
        binding.btnAddGeofence.setOnClickListener {
            showAddGeofenceDialog()
        }
        
        binding.btnCurrentLocation.setOnClickListener {
            viewModel.loadCurrentLocation()
        }
        
        binding.btnEmergencyLocation.setOnClickListener {
            showEmergencyLocationDialog()
        }
        
        binding.btnSettings.setOnClickListener {
            showLocationSettingsDialog()
        }
    }
    
    private fun observeViewModel() {
        viewModel.currentLocation.observe(this) { location ->
            updateCurrentLocationUI(location)
        }
        
        viewModel.geofences.observe(this) { geofences ->
            geofenceAdapter.submitList(geofences)
            updateGeofencesUI(geofences)
        }
        
        viewModel.locationAlerts.observe(this) { alerts ->
            alertAdapter.submitList(alerts)
            updateAlertsUI(alerts)
        }
        
        viewModel.locationSettings.observe(this) { settings ->
            updateSettingsUI(settings)
        }
        
        viewModel.permissionStatus.observe(this) { status ->
            updatePermissionStatusUI(status)
        }
        
        viewModel.isTracking.observe(this) { isTracking ->
            updateTrackingStatusUI(isTracking)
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
    
    private fun checkPermissions() {
        if (!viewModel.isLocationPermissionGranted()) {
            requestLocationPermissions()
        } else {
            viewModel.checkLocationPermissions()
        }
    }
    
    private fun requestLocationPermissions() {
        locationPermissionRequest.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }
    
    private fun requestBackgroundLocationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            backgroundLocationPermissionRequest.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
    }
    
    private fun updateCurrentLocationUI(location: LocationData?) {
        if (location != null) {
            binding.tvLatitude.text = "Lat: ${String.format("%.6f", location.latitude)}"
            binding.tvLongitude.text = "Lng: ${String.format("%.6f", location.longitude)}"
            binding.tvAccuracy.text = "Accuracy: ${location.accuracy.toInt()}m"
            binding.tvTimestamp.text = "Updated: ${viewModel.formatTimestamp(location.timestamp)}"
            
            if (location.speed != null && location.speed >= 0) {
                binding.tvSpeed.text = "Speed: ${viewModel.formatSpeed(location.speed.toDouble())}"
                binding.tvSpeed.visibility = android.view.View.VISIBLE
            } else {
                binding.tvSpeed.visibility = android.view.View.GONE
            }
            
            if (location.address != null) {
                binding.tvAddress.text = location.address
                binding.tvAddress.visibility = android.view.View.VISIBLE
            } else {
                binding.tvAddress.visibility = android.view.View.GONE
            }
            
            binding.layoutCurrentLocation.visibility = android.view.View.VISIBLE
        } else {
            binding.layoutCurrentLocation.visibility = android.view.View.GONE
        }
    }
    
    private fun updateGeofencesUI(geofences: List<GeofenceData>) {
        if (geofences.isEmpty()) {
            binding.tvNoGeofences.visibility = android.view.View.VISIBLE
            binding.recyclerViewGeofences.visibility = android.view.View.GONE
        } else {
            binding.tvNoGeofences.visibility = android.view.View.GONE
            binding.recyclerViewGeofences.visibility = android.view.View.VISIBLE
        }
        
        binding.tvGeofenceCount.text = "${geofences.size}"
    }
    
    private fun updateAlertsUI(alerts: List<LocationAlert>) {
        if (alerts.isEmpty()) {
            binding.tvNoAlerts.visibility = android.view.View.VISIBLE
            binding.recyclerViewAlerts.visibility = android.view.View.GONE
        } else {
            binding.tvNoAlerts.visibility = android.view.View.GONE
            binding.recyclerViewAlerts.visibility = android.view.View.VISIBLE
        }
        
        val unreadCount = alerts.count { !it.isRead }
        binding.tvAlertCount.text = "${alerts.size}"
        binding.tvUnreadCount.text = "$unreadCount"
    }
    
    private fun updateSettingsUI(settings: LocationSettings?) {
        settings?.let {
            binding.tvUpdateInterval.text = "${it.updateInterval / 1000}s"
            binding.tvTrackingEnabled.text = if (it.trackingEnabled) "Enabled" else "Disabled"
            binding.tvGeofencingEnabled.text = if (it.geofencingEnabled) "Enabled" else "Disabled"
            binding.tvBatteryOptimized.text = if (it.batteryOptimized) "Yes" else "No"
        }
    }
    
    private fun updatePermissionStatusUI(status: LocationPermissionStatus?) {
        status?.let {
            binding.tvFineLocationPermission.text = if (it.fineLocationGranted) "Granted" else "Denied"
            binding.tvCoarseLocationPermission.text = if (it.coarseLocationGranted) "Granted" else "Denied"
            binding.tvBackgroundLocationPermission.text = if (it.backgroundLocationGranted) "Granted" else "Denied"
            
            // Show request button if permissions are missing
            if (!it.fineLocationGranted || !it.coarseLocationGranted) {
                binding.btnRequestPermissions.visibility = android.view.View.VISIBLE
                binding.btnRequestPermissions.setOnClickListener {
                    requestLocationPermissions()
                }
            } else {
                binding.btnRequestPermissions.visibility = android.view.View.GONE
            }
            
            // Show background permission request if needed
            if (!it.backgroundLocationGranted && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                binding.btnRequestBackgroundPermission.visibility = android.view.View.VISIBLE
                binding.btnRequestBackgroundPermission.setOnClickListener {
                    requestBackgroundLocationPermission()
                }
            } else {
                binding.btnRequestBackgroundPermission.visibility = android.view.View.GONE
            }
        }
    }
    
    private fun updateTrackingStatusUI(isTracking: Boolean) {
        if (isTracking) {
            binding.btnStartTracking.visibility = android.view.View.GONE
            binding.btnStopTracking.visibility = android.view.View.VISIBLE
            binding.tvTrackingStatus.text = "Active"
            binding.tvTrackingStatus.setTextColor(getColor(R.color.status_paid))
        } else {
            binding.btnStartTracking.visibility = android.view.View.VISIBLE
            binding.btnStopTracking.visibility = android.view.View.GONE
            binding.tvTrackingStatus.text = "Inactive"
            binding.tvTrackingStatus.setTextColor(getColor(R.color.status_overdue))
        }
    }
    
    private fun startLocationTracking() {
        if (!viewModel.isLocationPermissionGranted()) {
            Toast.makeText(this, "Location permissions required", Toast.LENGTH_SHORT).show()
            requestLocationPermissions()
            return
        }
        
        if (!viewModel.isBackgroundLocationPermissionGranted() && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            Toast.makeText(this, "Background location permission required for continuous tracking", Toast.LENGTH_LONG).show()
            requestBackgroundLocationPermission()
            return
        }
        
        viewModel.startLocationTracking()
    }
    
    private fun stopLocationTracking() {
        viewModel.stopLocationTracking()
    }
    
    private fun onGeofenceClick(geofence: GeofenceData) {
        showGeofenceDetailsDialog(geofence)
    }
    
    private fun onAlertClick(alert: LocationAlert) {
        if (!alert.isRead) {
            viewModel.markAlertAsRead(alert.id)
        }
        showAlertDetailsDialog(alert)
    }
    
    private fun showAddGeofenceDialog() {
        // TODO: Implement add geofence dialog
        Toast.makeText(this, "Add Geofence dialog - To be implemented", Toast.LENGTH_SHORT).show()
    }
    
    private fun showGeofenceDetailsDialog(geofence: GeofenceData) {
        val message = buildString {
            appendLine("Name: ${geofence.name}")
            appendLine("Type: ${viewModel.formatGeofenceType(geofence.type)}")
            appendLine("Location: ${String.format("%.6f", geofence.latitude)}, ${String.format("%.6f", geofence.longitude)}")
            appendLine("Radius: ${geofence.radius.toInt()}m")
            appendLine("Status: ${if (geofence.isActive) "Active" else "Inactive"}")
            appendLine("Created: ${viewModel.formatTimestamp(geofence.createdAt)}")
            if (!geofence.description.isNullOrEmpty()) {
                appendLine("Description: ${geofence.description}")
            }
        }
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Geofence Details")
            .setMessage(message)
            .setPositiveButton("Edit") { _, _ ->
                // TODO: Implement edit geofence
            }
            .setNegativeButton("Delete") { _, _ ->
                viewModel.deleteGeofence(geofence.id)
            }
            .setNeutralButton("Close", null)
            .show()
    }
    
    private fun showAlertDetailsDialog(alert: LocationAlert) {
        val message = buildString {
            appendLine("Type: ${viewModel.formatLocationAlertType(alert.alertType)}")
            appendLine("Severity: ${alert.severity}")
            appendLine("Message: ${alert.message}")
            appendLine("Time: ${viewModel.formatTimestamp(alert.timestamp)}")
            if (alert.location != null) {
                appendLine("Location: ${String.format("%.6f", alert.location.latitude)}, ${String.format("%.6f", alert.location.longitude)}")
            }
        }
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Alert Details")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
    
    private fun showEmergencyLocationDialog() {
        val currentLocation = viewModel.currentLocation.value
        if (currentLocation == null) {
            Toast.makeText(this, "Current location not available", Toast.LENGTH_SHORT).show()
            return
        }
        
        val message = "Send emergency location to admin panel?"
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Emergency Location")
            .setMessage(message)
            .setPositiveButton("Send") { _, _ ->
                viewModel.sendEmergencyLocation(
                    currentLocation,
                    "Emergency",
                    "Emergency location request from device"
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showLocationSettingsDialog() {
        // TODO: Implement location settings dialog
        Toast.makeText(this, "Location Settings dialog - To be implemented", Toast.LENGTH_SHORT).show()
    }
    
    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}

