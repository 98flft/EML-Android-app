const express = require('express');
const { Notification, User, Device, Payment } = require('../models');
const NotificationService = require('../services/notificationService');
const authenticateJWT = require('../middlewares/authMiddleware');
const authorizeRole = require('../middlewares/roleMiddleware');

const router = express.Router();

// Get user's notifications
router.get('/', authenticateJWT, async (req, res) => {
  try {
    const userId = req.user.userId;
    const { 
      page = 1, 
      limit = 20, 
      unreadOnly = false, 
      type, 
      category, 
      priority    
    } = req.query;

    const options = {
      page: parseInt(page),
      limit: parseInt(limit),
      unreadOnly: unreadOnly === 'true',
      type,
      category,
      priority
    };

    const result = await NotificationService.getUserNotifications(userId, options);

    res.json({
      success: true,
      notifications: result.notifications,
      pagination: result.pagination
    });
  } catch (err) {
    console.error('Get notifications error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Get notification by ID
router.get('/:id', authenticateJWT, async (req, res) => {
  try {
    const { id } = req.params;
    const userId = req.user.userId;

    const notification = await Notification.findOne({
      where: { id, userId },
      include: [
        {
          model: Device,
          attributes: ['id', 'imei', 'customer_name', 'serial_number']
        },
        {
          model: Payment,
          attributes: ['id', 'payment_amount', 'due_date']
        }
      ]
    });

    if (!notification) {
      return res.status(404).json({ message: 'Notification not found' });
    }

    res.json({
      success: true,
      notification
    });
  } catch (err) {
    console.error('Get notification error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Mark notification as read
router.put('/:id/read', authenticateJWT, async (req, res) => {
  try {
    const { id } = req.params;
    const userId = req.user.userId;

    const notification = await NotificationService.markAsRead(id, userId);

    res.json({
      success: true,
      message: 'Notification marked as read',
      notification
    });
  } catch (err) {
    console.error('Mark notification as read error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Mark all notifications as read
router.put('/read-all', authenticateJWT, async (req, res) => {
  try {
    const userId = req.user.userId;

    await NotificationService.markAllAsRead(userId);

    res.json({
      success: true,
      message: 'All notifications marked as read'
    });
  } catch (err) {
    console.error('Mark all notifications as read error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Get notification statistics
router.get('/stats/summary', authenticateJWT, async (req, res) => {
  try {
    const userId = req.user.userId;

    const stats = await NotificationService.getNotificationStats(userId);

    res.json({
      success: true,
      stats
    });
  } catch (err) {
    console.error('Get notification stats error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Create notification (for testing or manual creation)
router.post('/', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Super Distributor', 'Agent']), async (req, res) => {
  try {
    const {
      userId,
      type,
      title,
      message,
      priority = 'medium',
      category = 'general',
      deviceId,
      paymentId,
      metadata = {}
    } = req.body;

    if (!userId || !type || !title || !message) {
      return res.status(400).json({ 
        message: 'userId, type, title, and message are required' 
      });
    }

    const notification = await NotificationService.createNotification({
      userId,
      type,
      title,
      message,
      priority,
      category,
      deviceId,
      paymentId,
      metadata
    });

    res.status(201).json({
      success: true,
      message: 'Notification created successfully',
      notification
    });
  } catch (err) {
    console.error('Create notification error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Get all notifications (Super Admin only)
router.get('/admin/all', authenticateJWT, authorizeRole(['Super Admin']), async (req, res) => {
  try {
    const { 
      page = 1, 
      limit = 50, 
      userId, 
      type, 
      category, 
      priority,
      unreadOnly = false 
    } = req.query;

    const offset = (page - 1) * limit;
    const whereClause = {};

    if (userId) whereClause.userId = userId;
    if (type) whereClause.type = type;
    if (category) whereClause.category = category;
    if (priority) whereClause.priority = priority;
    if (unreadOnly === 'true') whereClause.isRead = false;

    const { count, rows: notifications } = await Notification.findAndCountAll({
      where: whereClause,
      include: [
        {
          model: User,
          attributes: ['id', 'email', 'role']
        },
        {
          model: Device,
          attributes: ['id', 'imei', 'customer_name', 'serial_number']
        },
        {
          model: Payment,
          attributes: ['id', 'payment_amount', 'due_date']
        }
      ],
      order: [['createdAt', 'DESC']],
      limit: parseInt(limit),
      offset: parseInt(offset)
    });

    res.json({
      success: true,
      notifications,
      pagination: {
        total: count,
        page: parseInt(page),
        limit: parseInt(limit),
        totalPages: Math.ceil(count / limit)
      }
    });
  } catch (err) {
    console.error('Get all notifications error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Delete notification (Super Admin only)
router.delete('/:id', authenticateJWT, authorizeRole(['Super Admin']), async (req, res) => {
  try {
    const { id } = req.params;

    const notification = await Notification.findByPk(id);
    if (!notification) {
      return res.status(404).json({ message: 'Notification not found' });
    }

    await notification.destroy();

    res.json({
      success: true,
      message: 'Notification deleted successfully'
    });
  } catch (err) {
    console.error('Delete notification error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Clean up expired notifications (Super Admin only)
router.post('/cleanup', authenticateJWT, authorizeRole(['Super Admin']), async (req, res) => {
  try {
    const deletedCount = await NotificationService.cleanupExpiredNotifications();

    res.json({
      success: true,
      message: `Cleaned up ${deletedCount} expired notifications`,
      deletedCount
    });
  } catch (err) {
    console.error('Cleanup notifications error:', err);
    res.status(500).json({ message: err.message });
  }
});

module.exports = router;
