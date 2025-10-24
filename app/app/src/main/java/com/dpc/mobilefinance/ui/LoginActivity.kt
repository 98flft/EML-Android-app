package com.dpc.mobilefinance.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.dpc.mobilefinance.databinding.ActivityLoginBinding
import com.dpc.mobilefinance.viewmodel.AuthViewModel

class LoginActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityLoginBinding
    private lateinit var viewModel: AuthViewModel
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupViewModel()
        setupUI()
        observeViewModel()
        checkExistingAuth()
    }
    
    private fun setupViewModel() {
        viewModel = ViewModelProvider(this)[AuthViewModel::class.java]
    }
    
    private fun setupUI() {
        // Setup login button
        binding.btnLogin.setOnClickListener {
            performLogin()
        }
        
        // Setup forgot password button
        binding.btnForgotPassword.setOnClickListener {
            showForgotPasswordDialog()
        }
        
        // Setup remember me checkbox
        binding.checkboxRememberMe.setOnCheckedChangeListener { _, isChecked ->
            // Handle remember me logic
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
        
        // Password validation
        binding.etPassword.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                validatePassword()
            }
        }
    }
    
    private fun observeViewModel() {
        viewModel.isLoggedIn.observe(this) { isLoggedIn ->
            if (isLoggedIn) {
                navigateToMainActivity()
            }
        }
        
        viewModel.isLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) android.view.View.VISIBLE else android.view.View.GONE
            binding.btnLogin.isEnabled = !isLoading
            binding.btnForgotPassword.isEnabled = !isLoading
        }
        
        viewModel.errorMessage.observe(this) { errorMessage ->
            if (errorMessage != null) {
                Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }
        
        viewModel.loginResult.observe(this) { result ->
            result?.let {
                if (it.isSuccess) {
                    Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show()
                    navigateToMainActivity()
                } else {
                    val error = it.exceptionOrNull()?.message ?: "Login failed"
                    binding.tilUsername.error = error
                    binding.tilPassword.error = error
                }
            }
        }
    }
    
    private fun checkExistingAuth() {
        if (viewModel.isLoggedIn.value == true) {
            navigateToMainActivity()
        }
    }
    
    private fun performLogin() {
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val rememberMe = binding.checkboxRememberMe.isChecked
        
        // Clear previous errors
        binding.tilUsername.error = null
        binding.tilPassword.error = null
        
        // Validate inputs
        if (!validateInputs(username, password)) {
            return
        }
        
        // Perform login
        viewModel.login(username, password, rememberMe)
    }
    
    private fun validateInputs(username: String, password: String): Boolean {
        var isValid = true
        
        if (username.isEmpty()) {
            binding.tilUsername.error = "Username is required"
            isValid = false
        } else if (username.length < 3) {
            binding.tilUsername.error = "Username must be at least 3 characters"
            isValid = false
        }
        
        if (password.isEmpty()) {
            binding.tilPassword.error = "Password is required"
            isValid = false
        } else if (password.length < 6) {
            binding.tilPassword.error = "Password must be at least 6 characters"
            isValid = false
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
    
    private fun validatePassword(): Boolean {
        val password = binding.etPassword.text.toString().trim()
        
        if (password.isEmpty()) {
            binding.tilPassword.error = "Password is required"
            return false
        } else if (password.length < 6) {
            binding.tilPassword.error = "Password must be at least 6 characters"
            return false
        } else {
            binding.tilPassword.error = null
            return true
        }
    }
    
    private fun showForgotPasswordDialog() {
        val dialog = ForgotPasswordDialogFragment()
        dialog.setOnPasswordResetListener { username, email, phone ->
            viewModel.forgotPassword(username, email, phone)
        }
        dialog.show(supportFragmentManager, "forgot_password_dialog")
    }
    
    private fun navigateToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
    
    override fun onBackPressed() {
        // Prevent going back from login screen
        moveTaskToBack(true)
    }
}

