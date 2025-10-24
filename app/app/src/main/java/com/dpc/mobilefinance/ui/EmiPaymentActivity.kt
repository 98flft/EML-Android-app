package com.dpc.mobilefinance.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.dpc.mobilefinance.R
import com.dpc.mobilefinance.adapter.EmiPaymentAdapter
import com.dpc.mobilefinance.databinding.ActivityEmiPaymentBinding
import com.dpc.mobilefinance.model.PaymentStatus
import com.dpc.mobilefinance.viewmodel.EmiViewModel
import com.dpc.mobilefinance.viewmodel.PaymentUpdateResult

class EmiPaymentActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityEmiPaymentBinding
    private lateinit var viewModel: EmiViewModel
    private lateinit var paymentAdapter: EmiPaymentAdapter
    
    private var deviceId: String? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmiPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Get device ID from intent
        deviceId = intent.getStringExtra("device_id")
        if (deviceId == null) {
            Toast.makeText(this, "Device ID not provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        setupViewModel()
        setupUI()
        observeViewModel()
        loadData()
    }
    
    private fun setupViewModel() {
        viewModel = ViewModelProvider(this)[EmiViewModel::class.java]
    }
    
    private fun setupUI() {
        // Setup toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "EMI Payments"
        
        // Setup RecyclerView
        paymentAdapter = EmiPaymentAdapter { payment ->
            onPaymentClick(payment)
        }
        binding.recyclerViewPayments.apply {
            layoutManager = LinearLayoutManager(this@EmiPaymentActivity)
            adapter = paymentAdapter
        }
        
        // Setup refresh
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshData()
        }
        
        // Setup action buttons
        binding.btnSync.setOnClickListener {
            viewModel.syncPaymentData()
        }
        
        binding.btnMarkOverdue.setOnClickListener {
            markSelectedPaymentsAsOverdue()
        }
    }
    
    private fun observeViewModel() {
        viewModel.emiSchedule.observe(this) { schedule ->
            schedule?.let {
                updateScheduleUI(it)
            }
        }
        
        viewModel.emiSummary.observe(this) { summary ->
            summary?.let {
                updateSummaryUI(it)
            }
        }
        
        viewModel.emiPayments.observe(this) { payments ->
            paymentAdapter.submitList(payments)
            updatePaymentsUI(payments)
        }
        
        viewModel.overduePayments.observe(this) { overduePayments ->
            updateOverdueUI(overduePayments)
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
        
        viewModel.paymentUpdateResult.observe(this) { result ->
            when (result) {
                is PaymentUpdateResult.Success -> {
                    Toast.makeText(this, result.message, Toast.LENGTH_SHORT).show()
                }
                is PaymentUpdateResult.Error -> {
                    Toast.makeText(this, "Error: ${result.message}", Toast.LENGTH_LONG).show()
                }
                null -> { /* No action needed */ }
            }
        }
    }
    
    private fun loadData() {
        deviceId?.let { id ->
            viewModel.loadEmiData(id)
        }
    }
    
    private fun updateScheduleUI(schedule: com.dpc.mobilefinance.model.EmiSchedule) {
        binding.tvTotalAmount.text = viewModel.formatCurrency(schedule.totalAmount)
        binding.tvMonthlyAmount.text = viewModel.formatCurrency(schedule.monthlyAmount)
        binding.tvTotalInstallments.text = "${schedule.totalInstallments}"
        binding.tvPaidInstallments.text = "${schedule.currentInstallment}"
        binding.tvRemainingInstallments.text = "${schedule.totalInstallments - schedule.currentInstallment}"
        
        schedule.nextDueDate?.let { dueDate ->
            binding.tvNextDueDate.text = viewModel.formatDate(dueDate)
        }
        
        // Update progress
        val progress = (schedule.currentInstallment.toFloat() / schedule.totalInstallments * 100).toInt()
        binding.progressBarInstallments.progress = progress
        binding.tvProgress.text = "$progress%"
    }
    
    private fun updateSummaryUI(summary: com.dpc.mobilefinance.model.EmiSummary) {
        binding.tvPaidAmount.text = viewModel.formatCurrency(summary.paidAmount)
        binding.tvRemainingAmount.text = viewModel.formatCurrency(summary.remainingAmount)
        binding.tvOverdueAmount.text = viewModel.formatCurrency(summary.overdueAmount)
        binding.tvOverdueInstallments.text = "${summary.overdueInstallments}"
        
        summary.nextDueDate?.let { dueDate ->
            binding.tvNextDueDate.text = viewModel.formatDate(dueDate)
        }
        
        summary.lastPaymentDate?.let { lastPayment ->
            binding.tvLastPaymentDate.text = viewModel.formatDate(lastPayment)
        }
        
        // Update status indicators
        when {
            summary.overdueInstallments > 0 -> {
                binding.tvStatus.text = "Overdue"
                binding.tvStatus.setTextColor(getColor(R.color.status_overdue))
            }
            summary.remainingInstallments == 0 -> {
                binding.tvStatus.text = "Completed"
                binding.tvStatus.setTextColor(getColor(R.color.status_paid))
            }
            else -> {
                binding.tvStatus.text = "Active"
                binding.tvStatus.setTextColor(getColor(R.color.status_due))
            }
        }
    }
    
    private fun updatePaymentsUI(payments: List<com.dpc.mobilefinance.model.EmiPayment>) {
        val paidCount = payments.count { it.status == PaymentStatus.PAID }
        val overdueCount = payments.count { it.status == PaymentStatus.OVERDUE }
        val pendingCount = payments.count { it.status == PaymentStatus.PENDING }
        
        binding.tvPaidCount.text = "$paidCount"
        binding.tvOverdueCount.text = "$overdueCount"
        binding.tvPendingCount.text = "$pendingCount"
    }
    
    private fun updateOverdueUI(overduePayments: List<com.dpc.mobilefinance.model.EmiPayment>) {
        if (overduePayments.isNotEmpty()) {
            binding.cardOverdue.visibility = android.view.View.VISIBLE
            binding.tvOverdueCount.text = "${overduePayments.size}"
            
            val totalOverdueAmount = overduePayments.sumOf { it.amount + it.lateFee }
            binding.tvOverdueAmount.text = viewModel.formatCurrency(totalOverdueAmount)
        } else {
            binding.cardOverdue.visibility = android.view.View.GONE
        }
    }
    
    private fun onPaymentClick(payment: com.dpc.mobilefinance.model.EmiPayment) {
        when (payment.status) {
            PaymentStatus.PENDING -> {
                showPaymentDialog(payment)
            }
            PaymentStatus.OVERDUE -> {
                showOverduePaymentDialog(payment)
            }
            PaymentStatus.PAID -> {
                showPaymentDetailsDialog(payment)
            }
            else -> {
                showPaymentDetailsDialog(payment)
            }
        }
    }
    
    private fun showPaymentDialog(payment: com.dpc.mobilefinance.model.EmiPayment) {
        val dialog = PaymentDialogFragment.newInstance(payment)
        dialog.setOnPaymentConfirmedListener { amount, method, transactionId, notes ->
            viewModel.markPaymentAsPaid(
                paymentId = payment.id,
                amount = amount,
                paymentMethod = method,
                transactionId = transactionId,
                notes = notes
            )
        }
        dialog.show(supportFragmentManager, "payment_dialog")
    }
    
    private fun showOverduePaymentDialog(payment: com.dpc.mobilefinance.model.EmiPayment) {
        val dialog = OverduePaymentDialogFragment.newInstance(payment)
        dialog.setOnPaymentConfirmedListener { amount, method, transactionId, notes ->
            viewModel.markPaymentAsPaid(
                paymentId = payment.id,
                amount = amount,
                paymentMethod = method,
                transactionId = transactionId,
                notes = notes
            )
        }
        dialog.show(supportFragmentManager, "overdue_payment_dialog")
    }
    
    private fun showPaymentDetailsDialog(payment: com.dpc.mobilefinance.model.EmiPayment) {
        val dialog = PaymentDetailsDialogFragment.newInstance(payment)
        dialog.show(supportFragmentManager, "payment_details_dialog")
    }
    
    private fun markSelectedPaymentsAsOverdue() {
        val selectedPayments = paymentAdapter.getSelectedPayments()
        if (selectedPayments.isEmpty()) {
            Toast.makeText(this, "Please select payments to mark as overdue", Toast.LENGTH_SHORT).show()
            return
        }
        
        selectedPayments.forEach { payment ->
            viewModel.markPaymentAsOverdue(payment.id)
        }
    }
    
    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}

