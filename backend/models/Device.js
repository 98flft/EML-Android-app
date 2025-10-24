const { DataTypes } = require('sequelize');
const { sequelize } = require('../db');

const Device = sequelize.define('Device', {
  id: {
    type: DataTypes.INTEGER,
    primaryKey: true,
    autoIncrement: true,
  },
  imei: {
    type: DataTypes.STRING,
    unique: true,
    allowNull: false,
  },
  serial_number: {
    type: DataTypes.STRING,
    allowNull: false,
  },
  status: {
    type: DataTypes.STRING,
    allowNull: false,
    defaultValue: 'active',
  },
  location: {
    type: DataTypes.JSON,
    allowNull: true,
  },
  customer_name: {
    type: DataTypes.STRING,
    allowNull: false,
  },
  loan_amount: {
    type: DataTypes.INTEGER,
    allowNull: false,
  },
  emi_schedule: {
    type: DataTypes.JSON,
    allowNull: true,
  },
});

module.exports = Device;
