package com.dpc.mobilefinance.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dpc.mobilefinance.databinding.ItemLocationAlertBinding
import com.dpc.mobilefinance.model.LocationAlert
import com.dpc.mobilefinance.model.LocationAlertType
import com.dpc.mobilefinance.model.AlertSeverity

class LocationAlertAdapter(
    private val onAlertClick: (LocationAlert) -> Unit
) : ListAdapter<LocationAlert, LocationAlertAdapter.LocationAlertViewHolder>(LocationAlertDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LocationAlertViewHolder {
        val binding = ItemLocationAlertBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return LocationAlertViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LocationAlertViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class LocationAlertViewHolder(
        private val binding: ItemLocationAlertBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(alert: LocationAlert) {
            binding.apply {
                tvAlertType.text = formatAlertType(alert.alertType)
                tvAlertMessage.text = alert.message
                tvAlertTime.text = formatTimestamp(alert.timestamp)
                
                // Set severity color and icon
                val (severityColor, severityIcon) = getSeverityInfo(alert.severity)
                tvAlertSeverity.setTextColor(severityColor)
                tvAlertSeverityIcon.text = severityIcon
                tvAlertSeverity.text = alert.severity.name
                
                // Set read status
                if (alert.isRead) {
                    root.alpha = 0.6f
                    tvAlertType.setTextColor(android.graphics.Color.parseColor("#9E9E9E"))
                } else {
                    root.alpha = 1.0f
                    tvAlertType.setTextColor(android.graphics.Color.parseColor("#000000"))
                }
                
                // Set action required indicator
                if (alert.actionRequired) {
                    tvActionRequired.visibility = android.view.View.VISIBLE
                } else {
                    tvActionRequired.visibility = android.view.View.GONE
                }
                
                root.setOnClickListener {
                    onAlertClick(alert)
                }
            }
        }
        
        private fun formatAlertType(alertType: LocationAlertType): String {
            return when (alertType) {
                LocationAlertType.GEOFENCE_ENTER -> "Geofence Enter"
                LocationAlertType.GEOFENCE_EXIT -> "Geofence Exit"
                LocationAlertType.LOCATION_LOST -> "Location Lost"
                LocationAlertType.BATTERY_LOW -> "Battery Low"
                LocationAlertType.UNAUTHORIZED_MOVEMENT -> "Unauthorized Movement"
                LocationAlertType.EMERGENCY_LOCATION -> "Emergency Location"
                LocationAlertType.TRACKING_DISABLED -> "Tracking Disabled"
                LocationAlertType.GEOFENCE_VIOLATION -> "Geofence Violation"
            }
        }
        
        private fun getSeverityInfo(severity: AlertSeverity): Pair<Int, String> {
            return when (severity) {
                AlertSeverity.LOW -> Pair(
                    android.graphics.Color.parseColor("#4CAF50"), // Green
                    "ℹ️"
                )
                AlertSeverity.MEDIUM -> Pair(
                    android.graphics.Color.parseColor("#FF9800"), // Orange
                    "⚠️"
                )
                AlertSeverity.HIGH -> Pair(
                    android.graphics.Color.parseColor("#F44336"), // Red
                    "🚨"
                )
                AlertSeverity.EMERGENCY -> Pair(
                    android.graphics.Color.parseColor("#9C27B0"), // Purple
                    "🚨"
                )
            }
        }
        
        private fun formatTimestamp(timestamp: Long): String {
            val date = java.util.Date(timestamp)
            val formatter = java.text.SimpleDateFormat("dd MMM HH:mm", java.util.Locale.getDefault())
            return formatter.format(date)
        }
    }

    class LocationAlertDiffCallback : DiffUtil.ItemCallback<LocationAlert>() {
        override fun areItemsTheSame(oldItem: LocationAlert, newItem: LocationAlert): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: LocationAlert, newItem: LocationAlert): Boolean {
            return oldItem == newItem
        }
    }
}

