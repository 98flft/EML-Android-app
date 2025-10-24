const { DataTypes } = require('sequelize');
const { sequelize } = require('../db');

const SimSwap = sequelize.define('SimSwap', {
  id: {
    type: DataTypes.INTEGER,
    primaryKey: true,
    autoIncrement: true,
  },
  deviceId: {
    type: DataTypes.INTEGER,
    allowNull: false,
    references: {
      model: 'Devices',
      key: 'id'
    }
  },
  userId: {
    type: DataTypes.INTEGER,
    allowNull: false,
    references: {
      model: 'Users',
      key: 'id'
    }
  },
  previousSimId: {
    type: DataTypes.STRING,
    allowNull: true,
  },
  newSimId: {
    type: DataTypes.STRING,
    allowNull: false,
  },
  previousCarrier: {
    type: DataTypes.STRING,
    allowNull: true,
  },
  newCarrier: {
    type: DataTypes.STRING,
    allowNull: false,
  },
  previousPhoneNumber: {
    type: DataTypes.STRING,
    allowNull: true,
  },
  newPhoneNumber: {
    type: DataTypes.STRING,
    allowNull: false,
  },
  detectionMethod: {
    type: DataTypes.STRING,
    allowNull: false,
    defaultValue: 'api', // api, sms, manual
  },
  status: {
    type: DataTypes.STRING,
    allowNull: false,
    defaultValue: 'detected', // detected, verified, false_positive, resolved
  },
  riskLevel: {
    type: DataTypes.STRING,
    allowNull: false,
    defaultValue: 'medium', // low, medium, high, critical
  },
  alertSent: {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: false,
  },
  alertSentAt: {
    type: DataTypes.DATE,
    allowNull: true,
  },
  notes: {
    type: DataTypes.TEXT,
    allowNull: true,
  },
  resolvedAt: {
    type: DataTypes.DATE,
    allowNull: true,
  },
  resolvedBy: {
    type: DataTypes.INTEGER,
    allowNull: true,
    references: {
      model: 'Users',
      key: 'id'
    }
  },
});

module.exports = SimSwap;
