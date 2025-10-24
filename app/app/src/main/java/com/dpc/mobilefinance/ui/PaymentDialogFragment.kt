package com.dpc.mobilefinance.ui

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.dpc.mobilefinance.databinding.DialogPaymentBinding
import com.dpc.mobilefinance.model.EmiPayment

class PaymentDialogFragment : DialogFragment() {
    
    private var _binding: DialogPaymentBinding? = null
    private val binding get() = _binding!!
    
    private var payment: EmiPayment? = null
    private var onPaymentConfirmedListener: ((Double, String, String?, String?) -> Unit)? = null
    
    companion object {
        private const val ARG_PAYMENT = "payment"
        
        fun newInstance(payment: EmiPayment): PaymentDialogFragment {
            val fragment = PaymentDialogFragment()
            val args = Bundle()
            args.putParcelable(ARG_PAYMENT, payment)
            fragment.arguments = args
            return fragment
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        payment = arguments?.getParcelable(ARG_PAYMENT)
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogPaymentBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupUI()
    }
    
    private fun setupUI() {
        payment?.let { payment ->
            binding.apply {
                tvInstallmentNumber.text = "Installment ${payment.installmentNumber}"
                tvAmount.text = String.format("₹%.2f", payment.amount)
                tvDueDate.text = formatDate(payment.dueDate)
                
                // Set default amount
                etAmount.setText(payment.amount.toString())
                
                // Setup payment methods
                val paymentMethods = arrayOf("UPI", "Net Banking", "Credit Card", "Debit Card", "Cash", "Cheque")
                // You can use a Spinner or RadioGroup here
                
                btnConfirm.setOnClickListener {
                    confirmPayment()
                }
                
                btnCancel.setOnClickListener {
                    dismiss()
                }
            }
        }
    }
    
    private fun confirmPayment() {
        val amountText = binding.etAmount.text.toString()
        val paymentMethod = binding.etPaymentMethod.text.toString()
        val transactionId = binding.etTransactionId.text.toString()
        val notes = binding.etNotes.text.toString()
        
        if (amountText.isEmpty()) {
            binding.etAmount.error = "Amount is required"
            return
        }
        
        val amount = amountText.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            binding.etAmount.error = "Enter valid amount"
            return
        }
        
        if (paymentMethod.isEmpty()) {
            binding.etPaymentMethod.error = "Payment method is required"
            return
        }
        
        onPaymentConfirmedListener?.invoke(
            amount,
            paymentMethod,
            if (transactionId.isEmpty()) null else transactionId,
            if (notes.isEmpty()) null else notes
        )
        
        dismiss()
    }
    
    fun setOnPaymentConfirmedListener(listener: (Double, String, String?, String?) -> Unit) {
        onPaymentConfirmedListener = listener
    }
    
    private fun formatDate(timestamp: Long): String {
        val date = java.util.Date(timestamp)
        val formatter = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
        return formatter.format(date)
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

