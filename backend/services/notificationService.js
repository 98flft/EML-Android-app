const { Notification, User, Device, Payment, SystemPreferences } = require('../models');

class NotificationService {
  // Create a new notification
  static async createNotification(notificationData) {
    try {
      const {
        userId,
        type,
        title,
        message,
        priority = 'medium',
        category = 'general',
        deviceId = null,
        paymentId = null,
        simSwapId = null,
        metadata = {},
        expiresAt = null
      } = notificationData;

      const notification = await Notification.create({
        userId,
        type,
        title,
        message,
        priority,
        category,
        deviceId,
        paymentId,
        simSwapId,
        metadata,
        expiresAt
      });

      // Send notifications based on user preferences
      await this.sendNotifications(notification);

      return notification;
    } catch (error) {
      console.error('Error creating notification:', error);
      throw error;
    }
  }

  // Send notifications based on user preferences
  static async sendNotifications(notification) {
    try {
      const user = await User.findByPk(notification.userId, {
        include: [{ model: SystemPreferences }]
      });

      if (!user || !user.SystemPreferences) {
        console.log('User or preferences not found for notification');
        return;
      }

      const preferences = user.SystemPreferences;

      // Send email notification
      if (preferences.emailNotifications && !notification.emailSent) {
        await this.sendEmailNotification(notification, user);
        await notification.update({ emailSent: true });
      }

      // Send SMS notification
      if (preferences.smsNotifications && !notification.smsSent) {
        await this.sendSmsNotification(notification, user);
        await notification.update({ smsSent: true });
      }

      // Send push notification
      if (preferences.pushNotifications && !notification.pushSent) {
        await this.sendPushNotification(notification, user);
        await notification.update({ pushSent: true });
      }

    } catch (error) {
      console.error('Error sending notifications:', error);
    }
  }

  // Send email notification (placeholder - integrate with email service)
  static async sendEmailNotification(notification, user) {
    try {
      console.log('📧 Email Notification:', {
        to: user.email,
        subject: notification.title,
        message: notification.message,
        type: notification.type,
        priority: notification.priority
      });

      // In real implementation, integrate with email service (SendGrid, AWS SES, etc.)
      return true;
    } catch (error) {
      console.error('Error sending email notification:', error);
      return false;
    }
  }

  // Send SMS notification (placeholder - integrate with SMS service)
  static async sendSmsNotification(notification, user) {
    try {
      console.log('📱 SMS Notification:', {
        to: user.phone || 'N/A',
        message: `${notification.title}: ${notification.message}`,
        type: notification.type,
        priority: notification.priority
      });

      // In real implementation, integrate with SMS service (Twilio, AWS SNS, etc.)
      return true;
    } catch (error) {
      console.error('Error sending SMS notification:', error);
      return false;
    }
  }

  // Send push notification (placeholder - integrate with push service)
  static async sendPushNotification(notification, user) {
    try {
      console.log('🔔 Push Notification:', {
        userId: user.id,
        title: notification.title,
        message: notification.message,
        type: notification.type,
        priority: notification.priority
      });

      // In real implementation, integrate with push service (Firebase, OneSignal, etc.)
      return true;
    } catch (error) {
      console.error('Error sending push notification:', error);
      return false;
    }
  }

  // Create payment overdue notification
  static async createPaymentOverdueNotification(payment) {
    try {
      const device = await Device.findByPk(payment.device_id);
      if (!device) return null;

      const daysOverdue = Math.floor((new Date() - new Date(payment.due_date)) / (1000 * 60 * 60 * 24));
      
      return await this.createNotification({
        userId: device.user_id || 1, // Default user if not set
        type: 'payment_overdue',
        title: 'Payment Overdue',
        message: `${device.customer_name}'s payment of ₹${payment.payment_amount} for ${device.serial_number} is ${daysOverdue} days overdue`,
        priority: daysOverdue > 7 ? 'critical' : daysOverdue > 3 ? 'high' : 'medium',
        category: 'payment',
        deviceId: device.id,
        paymentId: payment.id,
        metadata: {
          customerName: device.customer_name,
          amount: payment.payment_amount,
          daysOverdue,
          deviceModel: device.serial_number
        }
      });
    } catch (error) {
      console.error('Error creating payment overdue notification:', error);
      return null;
    }
  }

  // Create payment received notification
  static async createPaymentReceivedNotification(payment) {
    try {
      const device = await Device.findByPk(payment.device_id);
      if (!device) return null;

      return await this.createNotification({
        userId: device.user_id || 1,
        type: 'payment_received',
        title: 'Payment Received',
        message: `${device.customer_name} has successfully paid ₹${payment.payment_amount} for ${device.serial_number}`,
        priority: 'low',
        category: 'payment',
        deviceId: device.id,
        paymentId: payment.id,
        metadata: {
          customerName: device.customer_name,
          amount: payment.payment_amount,
          deviceModel: device.serial_number
        }
      });
    } catch (error) {
      console.error('Error creating payment received notification:', error);
      return null;
    }
  }

  // Create device locked notification
  static async createDeviceLockedNotification(device, reason = 'missed payments') {
    try {
      return await this.createNotification({
        userId: device.user_id || 1,
        type: 'device_locked',
        title: 'Device Locked',
        message: `${device.customer_name}'s ${device.serial_number} (IMEI: ${device.imei}) has been locked due to ${reason}`,
        priority: 'high',
        category: 'device',
        deviceId: device.id,
        metadata: {
          customerName: device.customer_name,
          deviceModel: device.serial_number,
          imei: device.imei,
          reason
        }
      });
    } catch (error) {
      console.error('Error creating device locked notification:', error);
      return null;
    }
  }

  // Create device unlocked notification
  static async createDeviceUnlockedNotification(device) {
    try {
      return await this.createNotification({
        userId: device.user_id || 1,
        type: 'device_unlocked',
        title: 'Device Unlocked',
        message: `${device.customer_name}'s ${device.serial_number} (IMEI: ${device.imei}) has been unlocked`,
        priority: 'medium',
        category: 'device',
        deviceId: device.id,
        metadata: {
          customerName: device.customer_name,
          deviceModel: device.serial_number,
          imei: device.imei
        }
      });
    } catch (error) {
      console.error('Error creating device unlocked notification:', error);
      return null;
    }
  }

  // Create SIM swap detected notification
  static async createSimSwapDetectedNotification(simSwap) {
    try {
      const device = await Device.findByPk(simSwap.deviceId);
      if (!device) return null;

      return await this.createNotification({
        userId: simSwap.userId,
        type: 'sim_swap_detected',
        title: 'SIM Swap Detected',
        message: `Possible SIM swap detected for ${device.customer_name}'s device (IMEI: ${device.imei}). Risk level: ${simSwap.riskLevel}`,
        priority: simSwap.riskLevel === 'critical' ? 'critical' : simSwap.riskLevel === 'high' ? 'high' : 'medium',
        category: 'security',
        deviceId: device.id,
        simSwapId: simSwap.id,
        metadata: {
          customerName: device.customer_name,
          imei: device.imei,
          riskLevel: simSwap.riskLevel,
          previousSim: simSwap.previousSimId,
          newSim: simSwap.newSimId,
          previousCarrier: simSwap.previousCarrier,
          newCarrier: simSwap.newCarrier
        }
      });
    } catch (error) {
      console.error('Error creating SIM swap detected notification:', error);
      return null;
    }
  }

  // Create payment reminder notification
  static async createPaymentReminderNotification(payment) {
    try {
      const device = await Device.findByPk(payment.device_id);
      if (!device) return null;

      const daysUntilDue = Math.floor((new Date(payment.due_date) - new Date()) / (1000 * 60 * 60 * 24));
      
      return await this.createNotification({
        userId: device.user_id || 1,
        type: 'payment_reminder',
        title: 'Payment Reminder',
        message: `${device.customer_name} has a payment of ₹${payment.payment_amount} due in ${daysUntilDue} days for ${device.serial_number}`,
        priority: daysUntilDue <= 1 ? 'high' : 'medium',
        category: 'payment',
        deviceId: device.id,
        paymentId: payment.id,
        metadata: {
          customerName: device.customer_name,
          amount: payment.payment_amount,
          daysUntilDue,
          deviceModel: device.serial_number
        }
      });
    } catch (error) {
      console.error('Error creating payment reminder notification:', error);
      return null;
    }
  }

  // Create upcoming payment notification
  static async createUpcomingPaymentNotification(payment) {
    try {
      const device = await Device.findByPk(payment.device_id);
      if (!device) return null;

      return await this.createNotification({
        userId: device.user_id || 1,
        type: 'upcoming_payment',
        title: 'Upcoming Payment',
        message: `${device.customer_name} has a payment of ₹${payment.payment_amount} due on ${new Date(payment.due_date).toLocaleDateString()} for ${device.serial_number}`,
        priority: 'low',
        category: 'payment',
        deviceId: device.id,
        paymentId: payment.id,
        metadata: {
          customerName: device.customer_name,
          amount: payment.payment_amount,
          dueDate: payment.due_date,
          deviceModel: device.serial_number
        }
      });
    } catch (error) {
      console.error('Error creating upcoming payment notification:', error);
      return null;
    }
  }

  // Get user notifications with pagination
  static async getUserNotifications(userId, options = {}) {
    try {
      const {
        page = 1,
        limit = 20,
        unreadOnly = false,
        type = null,
        category = null,
        priority = null
      } = options;

      const offset = (page - 1) * limit;
      const whereClause = { userId };

      if (unreadOnly) whereClause.isRead = false;
      if (type) whereClause.type = type;
      if (category) whereClause.category = category;
      if (priority) whereClause.priority = priority;

      const { count, rows: notifications } = await Notification.findAndCountAll({
        where: whereClause,
        include: [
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

      return {
        notifications,
        pagination: {
          total: count,
          page: parseInt(page),
          limit: parseInt(limit),
          totalPages: Math.ceil(count / limit)
        }
      };
    } catch (error) {
      console.error('Error getting user notifications:', error);
      throw error;
    }
  }

  // Mark notification as read
  static async markAsRead(notificationId, userId) {
    try {
      const notification = await Notification.findOne({
        where: { id: notificationId, userId }
      });

      if (!notification) {
        throw new Error('Notification not found');
      }

      await notification.update({
        isRead: true,
        readAt: new Date()
      });

      return notification;
    } catch (error) {
      console.error('Error marking notification as read:', error);
      throw error;
    }
  }

  // Mark all notifications as read for a user
  static async markAllAsRead(userId) {
    try {
      await Notification.update(
        { isRead: true, readAt: new Date() },
        { where: { userId, isRead: false } }
      );

      return true;
    } catch (error) {
      console.error('Error marking all notifications as read:', error);
      throw error;
    }
  }

  // Get notification statistics
  static async getNotificationStats(userId) {
    try {
      const total = await Notification.count({ where: { userId } });
      const unread = await Notification.count({ where: { userId, isRead: false } });
      const critical = await Notification.count({ where: { userId, priority: 'critical', isRead: false } });
      const high = await Notification.count({ where: { userId, priority: 'high', isRead: false } });
      const medium = await Notification.count({ where: { userId, priority: 'medium', isRead: false } });
      const low = await Notification.count({ where: { userId, priority: 'low', isRead: false } });

      // Get recent notifications (last 7 days)
      const sevenDaysAgo = new Date();
      sevenDaysAgo.setDate(sevenDaysAgo.getDate() - 7);
      
      const recent = await Notification.count({
        where: {
          userId,
          createdAt: {
            [require('sequelize').Op.gte]: sevenDaysAgo
          }
        }
      });

      return {
        total,
        unread,
        critical,
        high,
        medium,
        low,
        recent
      };
    } catch (error) {
      console.error('Error getting notification stats:', error);
      throw error;
    }
  }

  // Clean up expired notifications
  static async cleanupExpiredNotifications() {
    try {
      const deletedCount = await Notification.destroy({
        where: {
          expiresAt: {
            [require('sequelize').Op.lt]: new Date()
          }
        }
      });

      console.log(`Cleaned up ${deletedCount} expired notifications`);
      return deletedCount;
    } catch (error) {
      console.error('Error cleaning up expired notifications:', error);
      throw error;
    }
  }
}

module.exports = NotificationService;
