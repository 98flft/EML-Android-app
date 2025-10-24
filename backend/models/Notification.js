const { DataTypes } = require('sequelize');
const { sequelize } = require('../db');

const Notification = sequelize.define('Notification', {
  id: {
    type: DataTypes.INTEGER,
    primaryKey: true,
    autoIncrement: true,
  },
  userId: {
    type: DataTypes.INTEGER,
    allowNull: false,
    references: {
      model: 'Users',
      key: 'id'
    }
  },
  type: {
    type: DataTypes.STRING,
    allowNull: false,
    // Types: 'payment_overdue', 'payment_received', 'device_locked', 'device_unlocked', 
    // 'sim_swap_detected', 'payment_reminder', 'system_alert', 'upcoming_payment'
  },
  title: {
    type: DataTypes.STRING,
    allowNull: false,
  },
  message: {
    type: DataTypes.TEXT,
    allowNull: false,
  },
  priority: {
    type: DataTypes.STRING,
    allowNull: false,
    defaultValue: 'medium', // low, medium, high, critical
  },
  category: {
    type: DataTypes.STRING,
    allowNull: false,
    defaultValue: 'general', // payment, device, security, system, general
  },
  isRead: {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: false,
  },
  readAt: {
    type: DataTypes.DATE,
    allowNull: true,
  },
  // Related entity references
  deviceId: {
    type: DataTypes.INTEGER,
    allowNull: true,
    references: {
      model: 'Devices',
      key: 'id'
    }
  },
  paymentId: {
    type: DataTypes.INTEGER,
    allowNull: true,
    references: {
      model: 'Payments',
      key: 'id'
    }
  },
  simSwapId: {
    type: DataTypes.INTEGER,
    allowNull: true,
    references: {
      model: 'SimSwaps',
      key: 'id'
    }
  },
  // Additional metadata
  metadata: {
    type: DataTypes.JSON,
    allowNull: true,
    // Store additional data like customer name, amount, etc.
  },
  // Notification delivery tracking
  emailSent: {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: false,
  },
  smsSent: {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: false,
  },
  pushSent: {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: false,
  },
  // Expiration for time-sensitive notifications
  expiresAt: {
    type: DataTypes.DATE,
    allowNull: true,
  },
});

module.exports = Notification;
