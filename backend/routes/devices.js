const express = require('express');
const { Device, Payment } = require('../models');
const authenticateJWT = require('../middlewares/authMiddleware');
const authorizeRole = require('../middlewares/roleMiddleware');
const NotificationService = require('../services/notificationService');

const router = express.Router();

// Get all devices
router.get('/', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  try {
    const devices = await Device.findAll({
      order: [['createdAt', 'DESC']]
    });
    
    res.json({ devices });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Get device by ID
router.get('/:id', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  try {
    const device = await Device.findByPk(req.params.id);
    
    if (!device) {
      return res.status(404).json({ message: 'Device not found' });
    }

    res.json({ device });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Device Enrollment
router.post('/', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  const { imei, serial_number, customer_name, loan_amount, emi_schedule, location } = req.body;
  
  try {
    // Validate required fields
    if (!imei || !serial_number || !customer_name || !loan_amount) {
      return res.status(400).json({ 
        message: 'Missing required fields: imei, serial_number, customer_name, loan_amount' 
      });
    }

    // Check if device with same IMEI already exists
    const existingDevice = await Device.findOne({ where: { imei } });
    if (existingDevice) {
      return res.status(400).json({ message: 'Device with this IMEI already exists' });
    }

    // Check if device with same serial number already exists
    const existingSerial = await Device.findOne({ where: { serial_number } });
    if (existingSerial) {
      return res.status(400).json({ message: 'Device with this serial number already exists' });
    }

    const newDevice = await Device.create({
      imei,
      serial_number,
      customer_name,
      loan_amount,
      emi_schedule: emi_schedule || null,
      location: location || null,
      status: 'active'
    });

    res.status(201).json({ 
      message: 'Device enrolled successfully',
      device: newDevice
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Update device information
router.put('/:id', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Super Distributor', 'Agent']), async (req, res) => {
  const { imei, serial_number, customer_name, loan_amount, emi_schedule, location } = req.body;
  
  try {
    const device = await Device.findByPk(req.params.id);
    if (!device) {
      return res.status(404).json({ message: 'Device not found' });
    }

    // Check for duplicate IMEI if being changed
    if (imei && imei !== device.imei) {
      const existingDevice = await Device.findOne({ where: { imei } });
      if (existingDevice) {
        return res.status(400).json({ message: 'Device with this IMEI already exists' });
      }
    }

    // Check for duplicate serial number if being changed
    if (serial_number && serial_number !== device.serial_number) {
      const existingSerial = await Device.findOne({ where: { serial_number } });
      if (existingSerial) {
        return res.status(400).json({ message: 'Device with this serial number already exists' });
      }
    }

    const updateData = {};
    if (imei) updateData.imei = imei;
    if (serial_number) updateData.serial_number = serial_number;
    if (customer_name) updateData.customer_name = customer_name;
    if (loan_amount) updateData.loan_amount = loan_amount;
    if (emi_schedule !== undefined) updateData.emi_schedule = emi_schedule;
    if (location !== undefined) updateData.location = location;

    await device.update(updateData);

    res.json({ 
      message: 'Device updated successfully',
      device: device
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Lock Device
router.put('/:id/lock', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  try {
    const device = await Device.findByPk(req.params.id);
    if (!device) {
      return res.status(404).json({ message: 'Device not found' });
    }

    if (device.status === 'locked') {
      return res.status(400).json({ message: 'Device is already locked' });
    }

    if (device.status === 'wiped') {
      return res.status(400).json({ message: 'Cannot lock a wiped device' });
    }

    await device.update({ status: 'locked' });

    // Create device locked notification
    await NotificationService.createDeviceLockedNotification(device, 'manual lock');

    res.json({ 
      message: 'Device locked successfully',
      device: device
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Unlock Device
router.put('/:id/unlock', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  try {
    const device = await Device.findByPk(req.params.id);
    if (!device) {
      return res.status(404).json({ message: 'Device not found' });
    }

    if (device.status === 'active') {
      return res.status(400).json({ message: 'Device is already unlocked' });
    }

    if (device.status === 'wiped') {
      return res.status(400).json({ message: 'Cannot unlock a wiped device' });
    }

    await device.update({ status: 'active' });

    // Create device unlocked notification
    await NotificationService.createDeviceUnlockedNotification(device);

    res.json({ 
      message: 'Device unlocked successfully',
      device: device
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Device Wipe
router.post('/:id/wipe', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Super Distributor']), async (req, res) => {
  try {
    const device = await Device.findByPk(req.params.id);
    if (!device) {
      return res.status(404).json({ message: 'Device not found' });
    }

    if (device.status === 'wiped') {
      return res.status(400).json({ message: 'Device is already wiped' });
    }

    await device.update({ status: 'wiped' });

    res.json({ 
      message: 'Device wiped successfully',
      device: device
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Get devices by status
router.get('/status/:status', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  try {
    const validStatuses = ['active', 'locked', 'wiped'];
    if (!validStatuses.includes(req.params.status)) {
      return res.status(400).json({ message: 'Invalid status. Valid statuses: active, locked, wiped' });
    }

    const devices = await Device.findAll({
      where: { status: req.params.status },
      order: [['createdAt', 'DESC']]
    });
    
    res.json({ devices });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Get devices by customer name
router.get('/customer/:customerName', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  try {
    const devices = await Device.findAll({
      where: { 
        customer_name: {
          [require('sequelize').Op.iLike]: `%${req.params.customerName}%`
        }
      },
      order: [['createdAt', 'DESC']]
    });
    
    res.json({ devices });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Delete device (Super Admin only)
router.delete('/:id', authenticateJWT, authorizeRole(['Super Admin']), async (req, res) => {
  try {
    const device = await Device.findByPk(req.params.id);
    if (!device) {
      return res.status(404).json({ message: 'Device not found' });
    }

    // Check if device has associated payments
    const payments = await Payment.findAll({ where: { device_id: req.params.id } });
    if (payments.length > 0) {
      return res.status(400).json({ 
        message: 'Cannot delete device with associated payments. Please remove payments first.' 
      });
    }

    await device.destroy();
    res.json({ message: 'Device deleted successfully' });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

module.exports = router;
