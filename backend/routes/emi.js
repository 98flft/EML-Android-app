const express = require('express');
const { Payment, Device, User } = require('../models');
const authenticateJWT = require('../middlewares/authMiddleware');
const authorizeRole = require('../middlewares/roleMiddleware');
const NotificationService = require('../services/notificationService');

const router = express.Router();

// Get all payments
router.get('/', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  try {
    const payments = await Payment.findAll({
      include: [
        { model: Device, attributes: ['imei', 'serial_number', 'customer_name'] },
        { model: User, attributes: ['email', 'role'] }
      ],
      order: [['createdAt', 'DESC']]
    });
    
    res.json({ payments });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Get payments for a specific device
router.get('/device/:deviceId', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  try {
    const device = await Device.findByPk(req.params.deviceId);
    if (!device) {
      return res.status(404).json({ message: 'Device not found' });
    }

    const payments = await Payment.findAll({
      where: { device_id: req.params.deviceId },
      include: [
        { model: Device, attributes: ['imei', 'serial_number', 'customer_name', 'loan_amount'] },
        { model: User, attributes: ['email', 'role'] }
      ],
      order: [['due_date', 'ASC']]
    });

    // Calculate payment summary
    const totalPaid = await Payment.sum('payment_amount', { 
      where: { 
        device_id: req.params.deviceId,
        status: 'paid'
      } 
    });

    const totalDue = await Payment.sum('payment_amount', { 
      where: { 
        device_id: req.params.deviceId,
        status: ['pending', 'overdue']
      } 
    });

    const remainingAmount = device.loan_amount - (totalPaid || 0);

    res.json({ 
      device,
      payments,
      summary: {
        totalPaid: totalPaid || 0,
        totalDue: totalDue || 0,
        remainingAmount,
        loanAmount: device.loan_amount
      }
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// EMI Payment
router.post('/:deviceId/pay', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  const { payment_amount, user_id } = req.body;
  const deviceId = req.params.deviceId;
  
  try {
    const device = await Device.findByPk(deviceId);
    if (!device) {
      return res.status(404).json({ message: 'Device not found' });
    }

    if (!payment_amount || payment_amount <= 0) {
      return res.status(400).json({ message: 'Invalid payment amount' });
    }

    // Get the user making the payment (default to current user if not specified)
    const userId = user_id || req.user.userId;

    // Create payment record
    const payment = await Payment.create({
      user_id: userId,
      device_id: deviceId,
      payment_amount,
      due_date: new Date(), // Set due date as current date for immediate payment
      paid_date: new Date(),
      status: 'paid'
    });

    // Calculate total amount paid for this device
    const totalAmountPaid = await Payment.sum('payment_amount', { 
      where: { 
        device_id: deviceId,
        status: 'paid'
      } 
    });

    // Check if loan is fully paid
    if (totalAmountPaid >= device.loan_amount) {
      await device.update({ status: 'paid-off' });
    } else if (device.status === 'locked') {
      // Unlock device if payment is made and loan is not fully paid
      await device.update({ status: 'active' });
    }

    // Create payment received notification
    await NotificationService.createPaymentReceivedNotification(payment);

    // Get updated payment summary
    const remainingAmount = device.loan_amount - totalAmountPaid;

    res.json({ 
      message: 'Payment processed successfully',
      payment,
      summary: {
        totalPaid: totalAmountPaid,
        remainingAmount,
        loanAmount: device.loan_amount,
        isFullyPaid: totalAmountPaid >= device.loan_amount
      }
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Create EMI schedule for a device
router.post('/:deviceId/schedule', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Super Distributor', 'Agent']), async (req, res) => {
  const { monthly_amount, total_months, start_date } = req.body;
  const deviceId = req.params.deviceId;
  
  try {
    const device = await Device.findByPk(deviceId);
    if (!device) {
      return res.status(404).json({ message: 'Device not found' });
    }

    if (!monthly_amount || !total_months || !start_date) {
      return res.status(400).json({ 
        message: 'Missing required fields: monthly_amount, total_months, start_date' 
      });
    }

    const startDate = new Date(start_date);
    const payments = [];

    // Create payment records for each month
    for (let i = 0; i < total_months; i++) {
      const dueDate = new Date(startDate);
      dueDate.setMonth(dueDate.getMonth() + i);

      payments.push({
        user_id: req.user.userId,
        device_id: deviceId,
        payment_amount: monthly_amount,
        due_date: dueDate,
        status: 'pending'
      });
    }

    // Bulk create payment records
    await Payment.bulkCreate(payments);

    // Update device with EMI schedule
    await device.update({
      emi_schedule: {
        monthly_amount,
        total_months,
        start_date: startDate,
        created_at: new Date()
      }
    });

    res.json({ 
      message: 'EMI schedule created successfully',
      schedule: {
        monthly_amount,
        total_months,
        start_date: startDate,
        total_amount: monthly_amount * total_months
      }
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Mark payment as overdue
router.put('/:deviceId/overdue', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  const deviceId = req.params.deviceId;
  
  try {
    const device = await Device.findByPk(deviceId);
    if (!device) {
      return res.status(404).json({ message: 'Device not found' });
    }

    // Find overdue payments
    const overduePayments = await Payment.findAll({
      where: {
        device_id: deviceId,
        due_date: {
          [require('sequelize').Op.lt]: new Date()
        },
        status: 'pending'
      }
    });

    if (overduePayments.length === 0) {
      return res.json({ message: 'No overdue payments found' });
    }

    // Update overdue payments
    await Payment.update(
      { status: 'overdue' },
      {
        where: {
          device_id: deviceId,
          due_date: {
            [require('sequelize').Op.lt]: new Date()
          },
          status: 'pending'
        }
      }
    );

    // Lock device if there are overdue payments
    if (device.status === 'active') {
      await device.update({ status: 'locked' });
    }

    res.json({ 
      message: `${overduePayments.length} payments marked as overdue`,
      overdueCount: overduePayments.length
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Calculate and apply penalty
router.put('/:deviceId/penalty', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Super Distributor']), async (req, res) => {
  const { penalty_rate = 0.02 } = req.body; // Default 2% penalty rate
  const deviceId = req.params.deviceId;
  
  try {
    const device = await Device.findByPk(deviceId);
    if (!device) {
      return res.status(404).json({ message: 'Device not found' });
    }

    // Find overdue payments
    const overduePayments = await Payment.findAll({
      where: {
        device_id: deviceId,
        status: 'overdue'
      }
    });

    if (overduePayments.length === 0) {
      return res.json({ message: 'No overdue payments found for penalty calculation' });
    }

    const penaltyPayments = [];

    for (const payment of overduePayments) {
      const daysOverdue = Math.floor((new Date() - payment.due_date) / (1000 * 60 * 60 * 24));
      const penaltyAmount = Math.round(payment.payment_amount * penalty_rate * daysOverdue);

      if (penaltyAmount > 0) {
        // Create penalty payment record
        penaltyPayments.push({
          user_id: req.user.userId,
          device_id: deviceId,
          payment_amount: penaltyAmount,
          due_date: new Date(),
          status: 'pending',
          is_penalty: true,
          original_payment_id: payment.id,
          days_overdue: daysOverdue
        });
      }
    }

    if (penaltyPayments.length > 0) {
      await Payment.bulkCreate(penaltyPayments);
    }

    res.json({ 
      message: `${penaltyPayments.length} penalty payments created`,
      penalties: penaltyPayments
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Send payment reminder
router.post('/:deviceId/reminder', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  const { reminder_type = 'overdue' } = req.body;
  const deviceId = req.params.deviceId;
  
  try {
    const device = await Device.findByPk(deviceId);
    if (!device) {
      return res.status(404).json({ message: 'Device not found' });
    }

    let payments = [];
    let message = '';

    if (reminder_type === 'overdue') {
      payments = await Payment.findAll({
        where: {
          device_id: deviceId,
          status: 'overdue'
        }
      });
      message = `Reminder sent for ${payments.length} overdue payments`;
    } else if (reminder_type === 'upcoming') {
      const upcomingDate = new Date();
      upcomingDate.setDate(upcomingDate.getDate() + 7); // 7 days from now

      payments = await Payment.findAll({
        where: {
          device_id: deviceId,
          due_date: {
            [require('sequelize').Op.lte]: upcomingDate
          },
          status: 'pending'
        }
      });
      message = `Reminder sent for ${payments.length} upcoming payments`;
    }

    // In a real application, you would integrate with email/SMS service here
    // For now, we'll just log the reminder details
    console.log(`Payment reminder sent for device ${device.imei}:`, {
      customer: device.customer_name,
      payments: payments.length,
      type: reminder_type
    });

    res.json({ 
      message,
      reminderDetails: {
        deviceId,
        customerName: device.customer_name,
        paymentCount: payments.length,
        reminderType: reminder_type
      }
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Get payment statistics
router.get('/stats/summary', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  try {
    const totalDevices = await Device.count();
    const activeDevices = await Device.count({ where: { status: 'active' } });
    const overduePayments = await Payment.count({ where: { status: 'overdue' } });
    
    const totalRevenue = await Payment.sum('payment_amount', { 
      where: { status: 'paid' } 
    });

    res.json({
      total_devices: totalDevices,
      active_emis: activeDevices,
      overdue_payments: overduePayments,
      total_revenue: totalRevenue || 0
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

module.exports = router;
