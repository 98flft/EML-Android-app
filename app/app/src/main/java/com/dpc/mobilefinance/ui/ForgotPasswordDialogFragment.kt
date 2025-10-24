package com.dpc.mobilefinance.ui

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.dpc.mobilefinance.databinding.DialogForgotPasswordBinding

class ForgotPasswordDialogFragment : DialogFragment() {
    
    private var _binding: DialogForgotPasswordBinding? = null
    private val binding get() = _binding!!
    
    private var onPasswordResetListener: ((String, String?, String?) -> Unit)? = null
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogForgotPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupUI()
    }
    
    private fun setupUI() {
        // Setup send button
        binding.btnSend.setOnClickListener {
            performPasswordReset()
        }
        
        // Setup cancel button
        binding.btnCancel.setOnClickListener {
            dismiss()
        }
        
        // Setup input validation
        setupInputValidation()
    }
    
    private fun setupInputValidation() {
        // Username validation
        binding.etUsername.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                validateUsername()
            }
        }
        
        // Email validation
        binding.etEmail.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                validateEmail()
            }
        }
        
        // Phone validation
        binding.etPhone.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                validatePhone()
            }
        }
    }
    
    private fun performPasswordReset() {
        val username = binding.etUsername.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        
        // Clear previous errors
        binding.tilUsername.error = null
        binding.tilEmail.error = null
        binding.tilPhone.error = null
        
        // Validate inputs
        if (!validateInputs(username, email, phone)) {
            return
        }
        
        // Call the listener
        onPasswordResetListener?.invoke(
            username,
            if (email.isNotEmpty()) email else null,
            if (phone.isNotEmpty()) phone else null
        )
        
        dismiss()
    }
    
    private fun validateInputs(username: String, email: String, phone: String): Boolean {
        var isValid = true
        
        if (username.isEmpty()) {
            binding.tilUsername.error = "Username is required"
            isValid = false
        } else if (username.length < 3) {
            binding.tilUsername.error = "Username must be at least 3 characters"
            isValid = false
        }
        
        if (email.isEmpty() && phone.isEmpty()) {
            binding.tilEmail.error = "Either email or phone is required"
            binding.tilPhone.error = "Either email or phone is required"
            isValid = false
        } else {
            if (email.isNotEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.tilEmail.error = "Invalid email format"
                isValid = false
            }
            
            if (phone.isNotEmpty() && !android.util.Patterns.PHONE.matcher(phone).matches()) {
                binding.tilPhone.error = "Invalid phone format"
                isValid = false
            }
        }
        
        return isValid
    }
    
    private fun validateUsername(): Boolean {
        val username = binding.etUsername.text.toString().trim()
        
        if (username.isEmpty()) {
            binding.tilUsername.error = "Username is required"
            return false
        } else if (username.length < 3) {
            binding.tilUsername.error = "Username must be at least 3 characters"
            return false
        } else {
            binding.tilUsername.error = null
            return true
        }
    }
    
    private fun validateEmail(): Boolean {
        val email = binding.etEmail.text.toString().trim()
        
        if (email.isNotEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Invalid email format"
            return false
        } else {
            binding.tilEmail.error = null
            return true
        }
    }
    
    private fun validatePhone(): Boolean {
        val phone = binding.etPhone.text.toString().trim()
        
        if (phone.isNotEmpty() && !android.util.Patterns.PHONE.matcher(phone).matches()) {
            binding.tilPhone.error = "Invalid phone format"
            return false
        } else {
            binding.tilPhone.error = null
            return true
        }
    }
    
    fun setOnPasswordResetListener(listener: (String, String?, String?) -> Unit) {
        onPasswordResetListener = listener
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

