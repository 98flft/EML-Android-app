const { DataTypes } = require('sequelize');
const { sequelize } = require('../db');

const SystemPreferences = sequelize.define('SystemPreferences', {
  id: {
    type: DataTypes.INTEGER,
    primaryKey: true,
    autoIncrement: true,
  },
  userId: {
    type: DataTypes.INTEGER,
    allowNull: false,
    unique: true,
    references: {
      model: 'Users',
      key: 'id'
    }
  },
  // Auto-lock Devices
  autoLockDevices: {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: true,
  },
  autoLockDays: {
    type: DataTypes.INTEGER,
    allowNull: false,
    defaultValue: 7, // Lock after 7 days of missed payment
  },
  
  // Payment Reminders
  paymentReminders: {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: true,
  },
  reminderDaysBefore: {
    type: DataTypes.INTEGER,
    allowNull: false,
    defaultValue: 3, // Send reminder 3 days before due date
  },
  reminderFrequency: {
    type: DataTypes.STRING,
    allowNull: false,
    defaultValue: 'daily', // daily, weekly, monthly
  },
  
  // SIM Swap Detection
  simSwapDetection: {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: true,
  },
  simSwapAlertEmail: {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: true,
  },
  simSwapAlertSms: {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: false,
  },
  
  // Notification Preferences
  emailNotifications: {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: true,
  },
  smsNotifications: {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: false,
  },
  pushNotifications: {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: true,
  },
  
  // Additional Settings
  timezone: {
    type: DataTypes.STRING,
    allowNull: false,
    defaultValue: 'UTC',
  },
  language: {
    type: DataTypes.STRING,
    allowNull: false,
    defaultValue: 'en',
  },
});

module.exports = SystemPreferences;
