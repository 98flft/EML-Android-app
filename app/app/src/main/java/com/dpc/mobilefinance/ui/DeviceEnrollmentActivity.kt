package com.dpc.mobilefinance.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.dpc.mobilefinance.databinding.ActivityDeviceEnrollmentBinding
import com.dpc.mobilefinance.viewmodel.DeviceEnrollmentViewModel

class DeviceEnrollmentActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityDeviceEnrollmentBinding
    private lateinit var viewModel: DeviceEnrollmentViewModel
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDeviceEnrollmentBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupViewModel()
        setupUI()
        observeViewModel()
    }
    
    private fun setupViewModel() {
        viewModel = ViewModelProvider(this)[DeviceEnrollmentViewModel::class.java]
    }
    
    private fun observeViewModel() {
        viewModel.enrollmentResult.observe(this) { result ->
            when (result) {
                is EnrollmentResult.Success -> {
                    Toast.makeText(this, "Device enrolled successfully", Toast.LENGTH_SHORT).show()
                    finish()
                }
                is EnrollmentResult.Error -> {
                    Toast.makeText(this, "Enrollment failed: ${result.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
        
        viewModel.qrCodeBitmap.observe(this) { bitmap ->
            if (bitmap != null) {
                binding.ivQRCode.setImageBitmap(bitmap)
                Toast.makeText(this, "QR Code generated successfully", Toast.LENGTH_SHORT).show()
            }
        }
        
        viewModel.licenseKey.observe(this) { licenseKey ->
            if (licenseKey != null) {
                binding.tvLicenseKey.text = "License Key: $licenseKey"
                binding.tvLicenseKey.visibility = android.view.View.VISIBLE
                Toast.makeText(this, "License Key generated", Toast.LENGTH_SHORT).show()
            }
        }
        
        viewModel.isLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) android.view.View.VISIBLE else android.view.View.GONE
            binding.btnEnroll.isEnabled = !isLoading
            binding.btnGenerateQR.isEnabled = !isLoading
            binding.btnGenerateLicense.isEnabled = !isLoading
        }
        
        viewModel.errorMessage.observe(this) { errorMessage ->
            if (errorMessage != null) {
                Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }
    }
    
    private fun setupUI() {
        binding.btnEnroll.setOnClickListener {
            enrollDevice()
        }
        
        binding.btnGenerateQR.setOnClickListener {
            generateQRCode()
        }
        
        binding.btnGenerateLicense.setOnClickListener {
            generateLicenseKey()
        }
        
        binding.btnCancel.setOnClickListener {
            finish()
        }
    }
    
    private fun enrollDevice() {
        val imei = binding.etImei.text.toString().trim()
        val serialNumber = binding.etSerialNumber.text.toString().trim()
        val customerName = binding.etCustomerName.text.toString().trim()
        val customerPhone = binding.etCustomerPhone.text.toString().trim()
        val customerEmail = binding.etCustomerEmail.text.toString().trim()
        
        // Validation
        if (imei.isEmpty()) {
            binding.etImei.error = "IMEI is required"
            return
        }
        
        if (serialNumber.isEmpty()) {
            binding.etSerialNumber.error = "Serial number is required"
            return
        }
        
        if (customerName.isEmpty()) {
            binding.etCustomerName.error = "Customer name is required"
            return
        }
        
        if (customerPhone.isEmpty()) {
            binding.etCustomerPhone.error = "Customer phone is required"
            return
        }
        
        viewModel.enrollDevice(
            imei = imei,
            serialNumber = serialNumber,
            customerName = customerName,
            customerPhone = customerPhone,
            customerEmail = if (customerEmail.isEmpty()) null else customerEmail
        )
    }
    
    private fun generateQRCode() {
        val imei = binding.etImei.text.toString().trim()
        val serialNumber = binding.etSerialNumber.text.toString().trim()
        
        if (imei.isEmpty() || serialNumber.isEmpty()) {
            Toast.makeText(this, "Please enter IMEI and Serial Number first", Toast.LENGTH_SHORT).show()
            return
        }
        
        viewModel.generateQRCode(imei, serialNumber)
    }
    
    private fun generateLicenseKey() {
        val imei = binding.etImei.text.toString().trim()
        val serialNumber = binding.etSerialNumber.text.toString().trim()
        val customerName = binding.etCustomerName.text.toString().trim()
        
        if (imei.isEmpty() || serialNumber.isEmpty() || customerName.isEmpty()) {
            Toast.makeText(this, "Please enter IMEI, Serial Number, and Customer Name first", Toast.LENGTH_SHORT).show()
            return
        }
        
        viewModel.generateLicenseKey(imei, serialNumber, customerName)
    }
}

sealed class EnrollmentResult {
    object Success : EnrollmentResult()
    data class Error(val message: String) : EnrollmentResult()
}
