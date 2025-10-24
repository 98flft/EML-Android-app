package com.dpc.mobilefinance.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dpc.mobilefinance.databinding.ItemGeofenceBinding
import com.dpc.mobilefinance.model.GeofenceData
import com.dpc.mobilefinance.model.GeofenceType

class GeofenceAdapter(
    private val onGeofenceClick: (GeofenceData) -> Unit
) : ListAdapter<GeofenceData, GeofenceAdapter.GeofenceViewHolder>(GeofenceDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GeofenceViewHolder {
        val binding = ItemGeofenceBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return GeofenceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GeofenceViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class GeofenceViewHolder(
        private val binding: ItemGeofenceBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(geofence: GeofenceData) {
            binding.apply {
                tvGeofenceName.text = geofence.name
                tvGeofenceType.text = formatGeofenceType(geofence.type)
                tvGeofenceLocation.text = "${String.format("%.4f", geofence.latitude)}, ${String.format("%.4f", geofence.longitude)}"
                tvGeofenceRadius.text = "${geofence.radius.toInt()}m"
                tvGeofenceStatus.text = if (geofence.isActive) "Active" else "Inactive"
                
                // Set status color
                val statusColor = if (geofence.isActive) {
                    android.graphics.Color.parseColor("#4CAF50") // Green
                } else {
                    android.graphics.Color.parseColor("#9E9E9E") // Grey
                }
                tvGeofenceStatus.setTextColor(statusColor)
                
                // Set type icon
                val typeIcon = when (geofence.type) {
                    GeofenceType.HOME -> "🏠"
                    GeofenceType.OFFICE -> "🏢"
                    GeofenceType.RESTRICTED_AREA -> "🚫"
                    GeofenceType.ALLOWED_AREA -> "✅"
                    GeofenceType.CUSTOM -> "📍"
                }
                tvGeofenceTypeIcon.text = typeIcon
                
                root.setOnClickListener {
                    onGeofenceClick(geofence)
                }
            }
        }
        
        private fun formatGeofenceType(type: GeofenceType): String {
            return when (type) {
                GeofenceType.HOME -> "Home"
                GeofenceType.OFFICE -> "Office"
                GeofenceType.RESTRICTED_AREA -> "Restricted Area"
                GeofenceType.ALLOWED_AREA -> "Allowed Area"
                GeofenceType.CUSTOM -> "Custom"
            }
        }
    }

    class GeofenceDiffCallback : DiffUtil.ItemCallback<GeofenceData>() {
        override fun areItemsTheSame(oldItem: GeofenceData, newItem: GeofenceData): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: GeofenceData, newItem: GeofenceData): Boolean {
            return oldItem == newItem
        }
    }
}

