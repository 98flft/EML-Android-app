package com.dpc.mobilefinance

import android.app.Application
import com.dpc.mobilefinance.security.TokenManager

class DPCApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize security components
        TokenManager.initialize(this)
        
        // Initialize other app-wide components here
        // Firebase, Analytics, etc.
    }
}

