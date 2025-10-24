package com.dpc.mobilefinance.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dpc.mobilefinance.R
import com.dpc.mobilefinance.databinding.ItemEmiPaymentBinding
import com.dpc.mobilefinance.model.EmiPayment
import com.dpc.mobilefinance.model.PaymentStatus
import java.text.SimpleDateFormat
import java.util.*

class EmiPaymentAdapter(
    private val onPaymentClick: (EmiPayment) -> Unit
) : ListAdapter<EmiPayment, EmiPaymentAdapter.PaymentViewHolder>(PaymentDiffCallback()) {

    private val selectedPayments = mutableSetOf<String>()
    private var isSelectionMode = false

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PaymentViewHolder {
        val binding = ItemEmiPaymentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PaymentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PaymentViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class PaymentViewHolder(
        private val binding: ItemEmiPaymentBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(payment: EmiPayment) {
            binding.apply {
                // Basic payment info
                tvInstallmentNumber.text = "Installment ${payment.installmentNumber}"
                tvAmount.text = formatCurrency(payment.amount)
                tvDueDate.text = formatDate(payment.dueDate)

                // Payment status
                tvStatus.text = payment.status.name
                tvStatus.setTextColor(getStatusColor(payment.status))

                // Overdue information
                if (payment.status == PaymentStatus.OVERDUE) {
                    tvOverdueDays.text = "${payment.overdueDays} days overdue"
                    tvOverdueDays.visibility = View.VISIBLE
                    tvLateFee.text = "Late Fee: ${formatCurrency(payment.lateFee)}"
                    tvLateFee.visibility = View.VISIBLE
                } else {
                    tvOverdueDays.visibility = View.GONE
                    tvLateFee.visibility = View.GONE
                }

                // Paid information
                if (payment.status == PaymentStatus.PAID) {
                    tvPaidDate.text = "Paid on: ${formatDate(payment.paidDate ?: 0)}"
                    tvPaidDate.visibility = View.VISIBLE
                    tvPaymentMethod.text = payment.paymentMethod ?: "Unknown"
                    tvPaymentMethod.visibility = View.VISIBLE
                } else {
                    tvPaidDate.visibility = View.GONE
                    tvPaymentMethod.visibility = View.GONE
                }

                // Selection mode
                if (isSelectionMode) {
                    checkboxSelection.visibility = View.VISIBLE
                    checkboxSelection.isChecked = selectedPayments.contains(payment.id)
                } else {
                    checkboxSelection.visibility = View.GONE
                }

                // Click listeners
                root.setOnClickListener {
                    if (isSelectionMode) {
                        toggleSelection(payment.id)
                    } else {
                        onPaymentClick(payment)
                    }
                }

                checkboxSelection.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        selectedPayments.add(payment.id)
                    } else {
                        selectedPayments.remove(payment.id)
                    }
                }

                // Status indicator
                updateStatusIndicator(payment.status)
            }
        }

        private fun updateStatusIndicator(status: PaymentStatus) {
            binding.statusIndicator.setBackgroundColor(getStatusColor(status))
        }

        private fun getStatusColor(status: PaymentStatus): Int {
            return when (status) {
                PaymentStatus.PAID -> binding.root.context.getColor(R.color.status_paid)
                PaymentStatus.OVERDUE -> binding.root.context.getColor(R.color.status_overdue)
                PaymentStatus.PENDING -> binding.root.context.getColor(R.color.status_due)
                PaymentStatus.PARTIAL -> binding.root.context.getColor(R.color.primary_blue)
                PaymentStatus.CANCELLED -> binding.root.context.getColor(R.color.text_secondary)
                PaymentStatus.REFUNDED -> binding.root.context.getColor(R.color.accent_yellow)
            }
        }

        private fun formatCurrency(amount: Double): String {
            return String.format(Locale.getDefault(), "₹%.2f", amount)
        }

        private fun formatDate(timestamp: Long): String {
            val date = Date(timestamp)
            val formatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            return formatter.format(date)
        }
    }

    private fun toggleSelection(paymentId: String) {
        if (selectedPayments.contains(paymentId)) {
            selectedPayments.remove(paymentId)
        } else {
            selectedPayments.add(paymentId)
        }
        notifyDataSetChanged()
    }

    fun enableSelectionMode() {
        isSelectionMode = true
        notifyDataSetChanged()
    }

    fun disableSelectionMode() {
        isSelectionMode = false
        selectedPayments.clear()
        notifyDataSetChanged()
    }

    fun getSelectedPayments(): List<EmiPayment> {
        return currentList.filter { selectedPayments.contains(it.id) }
    }

    fun clearSelection() {
        selectedPayments.clear()
        notifyDataSetChanged()
    }

    class PaymentDiffCallback : DiffUtil.ItemCallback<EmiPayment>() {
        override fun areItemsTheSame(oldItem: EmiPayment, newItem: EmiPayment): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: EmiPayment, newItem: EmiPayment): Boolean {
            return oldItem == newItem
        }
    }
}

