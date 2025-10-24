const { DataTypes } = require('sequelize');
const { sequelize } = require('../db');

const Payment = sequelize.define('Payment', {
  id: {
    type: DataTypes.INTEGER,
    primaryKey: true,
    autoIncrement: true,
  },
  user_id: {
    type: DataTypes.INTEGER,
    allowNull: false,
    references: {
      model: 'Users',
      key: 'id',
    },
  },
  device_id: {
    type: DataTypes.INTEGER,
    allowNull: false,
    references: {
      model: 'Devices',
      key: 'id',
    },
  },
  payment_amount: {
    type: DataTypes.INTEGER,
    allowNull: false,
  },
  due_date: {
    type: DataTypes.DATE,
    allowNull: false,
  },
  paid_date: {
    type: DataTypes.DATE,
    allowNull: true,
  },
  status: {
    type: DataTypes.STRING,
    allowNull: false,
    defaultValue: 'pending',
  },
  is_penalty: {
    type: DataTypes.BOOLEAN,
    defaultValue: false,
  },
  original_payment_id: {
    type: DataTypes.INTEGER,
    allowNull: true,
    references: {
      model: 'Payments',
      key: 'id',
    },
  },
  days_overdue: {
    type: DataTypes.INTEGER,
    allowNull: true,
  },
});

module.exports = Payment;
