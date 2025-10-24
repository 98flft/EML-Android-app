package com.dpc.mobilefinance.ui

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.dpc.mobilefinance.databinding.DialogWipeConfirmationBinding
import com.dpc.mobilefinance.model.DeviceWipeCommand
import com.dpc.mobilefinance.model.WipeType
import com.dpc.mobilefinance.model.WipeReason

class WipeConfirmationDialogFragment : DialogFragment() {
    
    private var _binding: DialogWipeConfirmationBinding? = null
    private val binding get() = _binding!!
    
    private var wipeCommand: DeviceWipeCommand? = null
    private var onWipeConfirmedListener: ((String) -> Unit)? = null
    private var onWipeCancelledListener: (() -> Unit)? = null
    
    companion object {
        private const val ARG_WIPE_COMMAND = "wipe_command"
        
        fun newInstance(wipeCommand: DeviceWipeCommand): WipeConfirmationDialogFragment {
            val fragment = WipeConfirmationDialogFragment()
            val args = Bundle()
            args.putParcelable(ARG_WIPE_COMMAND, wipeCommand)
            fragment.arguments = args
            return fragment
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wipeCommand = arguments?.getParcelable(ARG_WIPE_COMMAND)
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogWipeConfirmationBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupUI()
    }
    
    private fun setupUI() {
        wipeCommand?.let { command ->
            binding.apply {
                // Set wipe type and reason
                tvWipeType.text = formatWipeType(command.wipeType)
                tvWipeReason.text = formatWipeReason(command.reason)
                tvInitiatedBy.text = "Initiated by: ${command.initiatedBy}"
                tvInitiatedAt.text = "Initiated at: ${formatDate(command.initiatedAt)}"
                
                // Set custom message if available
                if (!command.customMessage.isNullOrEmpty()) {
                    tvCustomMessage.text = command.customMessage
                    tvCustomMessage.visibility = View.VISIBLE
                } else {
                    tvCustomMessage.visibility = View.GONE
                }
                
                // Set emergency contact
                if (!command.emergencyContact.isNullOrEmpty()) {
                    tvEmergencyContact.text = command.emergencyContact
                    tvEmergencyContact.visibility = View.VISIBLE
                } else {
                    tvEmergencyContact.visibility = View.GONE
                }
                
                // Warning message based on wipe type
                when (command.wipeType) {
                    WipeType.EMERGENCY_WIPE -> {
                        tvWarningMessage.text = "⚠️ EMERGENCY WIPE: This will immediately erase all data on this device. This action cannot be undone!"
                        tvWarningMessage.setTextColor(requireContext().getColor(android.R.color.holo_red_dark))
                    }
                    WipeType.FACTORY_RESET -> {
                        tvWarningMessage.text = "⚠️ FACTORY RESET: This will completely reset the device to factory settings. All data will be permanently deleted!"
                        tvWarningMessage.setTextColor(requireContext().getColor(android.R.color.holo_orange_dark))
                    }
                    WipeType.SECURE_WIPE -> {
                        tvWarningMessage.text = "⚠️ SECURE WIPE: This will securely erase all data with multiple overwrites. Recovery will be impossible!"
                        tvWarningMessage.setTextColor(requireContext().getColor(android.R.color.holo_red_dark))
                    }
                    else -> {
                        tvWarningMessage.text = "⚠️ WARNING: This will delete data from the device. Please ensure you have backed up important information."
                        tvWarningMessage.setTextColor(requireContext().getColor(android.R.color.holo_orange_dark))
                    }
                }
                
                // Setup confirmation code input
                etConfirmationCode.setOnFocusChangeListener { _, hasFocus ->
                    if (hasFocus) {
                        tilConfirmationCode.error = null
                    }
                }
                
                // Setup buttons
                btnCancel.setOnClickListener {
                    onWipeCancelledListener?.invoke()
                    dismiss()
                }
                
                btnConfirm.setOnClickListener {
                    confirmWipe()
                }
                
                // Auto-focus on confirmation code input
                etConfirmationCode.requestFocus()
            }
        }
    }
    
    private fun confirmWipe() {
        val confirmationCode = binding.etConfirmationCode.text.toString().trim()
        
        if (confirmationCode.isEmpty()) {
            binding.tilConfirmationCode.error = "Confirmation code is required"
            return
        }
        
        // Validate confirmation code format
        if (confirmationCode.length < 4) {
            binding.tilConfirmationCode.error = "Confirmation code must be at least 4 characters"
            return
        }
        
        // Show final confirmation
        showFinalConfirmation(confirmationCode)
    }
    
    private fun showFinalConfirmation(confirmationCode: String) {
        val wipeCommand = this.wipeCommand ?: return
        
        val message = when (wipeCommand.wipeType) {
            WipeType.EMERGENCY_WIPE -> "Are you absolutely sure you want to perform an EMERGENCY WIPE? This will immediately erase all data and cannot be undone!"
            WipeType.FACTORY_RESET -> "Are you sure you want to perform a factory reset? All data will be permanently deleted!"
            WipeType.SECURE_WIPE -> "Are you sure you want to perform a secure wipe? Data will be overwritten multiple times and cannot be recovered!"
            else -> "Are you sure you want to proceed with the wipe operation?"
        }
        
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Final Confirmation")
            .setMessage(message)
            .setPositiveButton("YES, WIPE DEVICE") { _, _ ->
                onWipeConfirmedListener?.invoke(confirmationCode)
                dismiss()
            }
            .setNegativeButton("Cancel") { _, _ ->
                // Do nothing, stay in dialog
            }
            .setCancelable(false)
            .show()
    }
    
    fun setOnWipeConfirmedListener(listener: (String) -> Unit) {
        onWipeConfirmedListener = listener
    }
    
    fun setOnWipeCancelledListener(listener: () -> Unit) {
        onWipeCancelledListener = listener
    }
    
    private fun formatWipeType(wipeType: WipeType): String {
        return when (wipeType) {
            WipeType.FACTORY_RESET -> "Factory Reset"
            WipeType.SELECTIVE_WIPE -> "Selective Wipe"
            WipeType.SECURE_WIPE -> "Secure Wipe"
            WipeType.REMOTE_WIPE -> "Remote Wipe"
            WipeType.EMERGENCY_WIPE -> "Emergency Wipe"
        }
    }
    
    private fun formatWipeReason(reason: WipeReason): String {
        return when (reason) {
            WipeReason.THEFT -> "Device Stolen"
            WipeReason.LOSS -> "Device Lost"
            WipeReason.PERMANENT_DEFAULT -> "Payment Default"
            WipeReason.SECURITY_BREACH -> "Security Breach"
            WipeReason.EMPLOYEE_TERMINATION -> "Employee Termination"
            WipeReason.DEVICE_RETIREMENT -> "Device Retirement"
            WipeReason.COMPLIANCE_REQUIREMENT -> "Compliance Requirement"
            WipeReason.USER_REQUEST -> "User Request"
        }
    }
    
    private fun formatDate(timestamp: Long): String {
        val date = java.util.Date(timestamp)
        val formatter = java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault())
        return formatter.format(date)
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

