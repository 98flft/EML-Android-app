const express = require('express');
const { SystemPreferences, User } = require('../models');
const authenticateJWT = require('../middlewares/authMiddleware');
const authorizeRole = require('../middlewares/roleMiddleware');

const router = express.Router();

// Get user's system preferences
router.get('/', authenticateJWT, async (req, res) => {
  try {
    const userId = req.user.userId;
    
    let preferences = await SystemPreferences.findOne({
      where: { userId }
    });
    
    // If no preferences exist, create default ones
    if (!preferences) {
      preferences = await SystemPreferences.create({
        userId,
        // All defaults are set in the model
      });
    }
    
    res.json({
      success: true,
      preferences
    });
  } catch (err) {
    console.error('Get preferences error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Update user's system preferences
router.put('/', authenticateJWT, async (req, res) => {
  try {
    const userId = req.user.userId;
    const {
      autoLockDevices,
      autoLockDays,
      paymentReminders,
      reminderDaysBefore,
      reminderFrequency,
      simSwapDetection,
      simSwapAlertEmail,
      simSwapAlertSms,
      emailNotifications,
      smsNotifications,
      pushNotifications,
      timezone,
      language
    } = req.body;
    
    // Find or create preferences
    let preferences = await SystemPreferences.findOne({
      where: { userId }
    });
    
    if (!preferences) {
      preferences = await SystemPreferences.create({ userId });
    }
    
    // Update preferences
    const updateData = {};
    if (autoLockDevices !== undefined) updateData.autoLockDevices = autoLockDevices;
    if (autoLockDays !== undefined) updateData.autoLockDays = autoLockDays;
    if (paymentReminders !== undefined) updateData.paymentReminders = paymentReminders;
    if (reminderDaysBefore !== undefined) updateData.reminderDaysBefore = reminderDaysBefore;
    if (reminderFrequency !== undefined) updateData.reminderFrequency = reminderFrequency;
    if (simSwapDetection !== undefined) updateData.simSwapDetection = simSwapDetection;
    if (simSwapAlertEmail !== undefined) updateData.simSwapAlertEmail = simSwapAlertEmail;
    if (simSwapAlertSms !== undefined) updateData.simSwapAlertSms = simSwapAlertSms;
    if (emailNotifications !== undefined) updateData.emailNotifications = emailNotifications;
    if (smsNotifications !== undefined) updateData.smsNotifications = smsNotifications;
    if (pushNotifications !== undefined) updateData.pushNotifications = pushNotifications;
    if (timezone !== undefined) updateData.timezone = timezone;
    if (language !== undefined) updateData.language = language;
    
    await preferences.update(updateData);
    
    res.json({
      success: true,
      message: 'Preferences updated successfully',
      preferences
    });
  } catch (err) {
    console.error('Update preferences error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Reset preferences to defaults
router.post('/reset', authenticateJWT, async (req, res) => {
  try {
    const userId = req.user.userId;
    
    // Delete existing preferences
    await SystemPreferences.destroy({
      where: { userId }
    });
    
    // Create new default preferences
    const preferences = await SystemPreferences.create({
      userId
    });
    
    res.json({
      success: true,
      message: 'Preferences reset to defaults',
      preferences
    });
  } catch (err) {
    console.error('Reset preferences error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Get system-wide preferences (Super Admin only)
router.get('/system', authenticateJWT, authorizeRole(['Super Admin']), async (req, res) => {
  try {
    const allPreferences = await SystemPreferences.findAll({
      include: [{
        model: User,
        attributes: ['id', 'email', 'role']
      }],
      order: [['updatedAt', 'DESC']]
    });
    
    res.json({
      success: true,
      preferences: allPreferences
    });
  } catch (err) {
    console.error('Get system preferences error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Update specific preference (Super Admin only)
router.put('/system/:userId', authenticateJWT, authorizeRole(['Super Admin']), async (req, res) => {
  try {
    const { userId } = req.params;
    const updateData = req.body;
    
    let preferences = await SystemPreferences.findOne({
      where: { userId }
    });
    
    if (!preferences) {
      preferences = await SystemPreferences.create({
        userId,
        ...updateData
      });
    } else {
      await preferences.update(updateData);
    }
    
    res.json({
      success: true,
      message: 'System preferences updated successfully',
      preferences
    });
  } catch (err) {
    console.error('Update system preferences error:', err);
    res.status(500).json({ message: err.message });
  }
});

module.exports = router;
