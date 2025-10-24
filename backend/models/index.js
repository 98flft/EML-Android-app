const User = require('./User');
const Device = require('./Device');
const Payment = require('./Payment');
const LoginActivity = require('./LoginActivity');
const SystemPreferences = require('./SystemPreferences');
const SimSwap = require('./SimSwap');
const Notification = require('./Notification');

// Define associations
User.hasMany(Payment, { foreignKey: 'user_id' });
Payment.belongsTo(User, { foreignKey: 'user_id' });

Device.hasMany(Payment, { foreignKey: 'device_id' });
Payment.belongsTo(Device, { foreignKey: 'device_id' });

User.hasMany(LoginActivity, { foreignKey: 'userId' });
LoginActivity.belongsTo(User, { foreignKey: 'userId' });

User.hasOne(SystemPreferences, { foreignKey: 'userId' });
SystemPreferences.belongsTo(User, { foreignKey: 'userId' });

Device.hasMany(SimSwap, { foreignKey: 'deviceId' });
SimSwap.belongsTo(Device, { foreignKey: 'deviceId' });

User.hasMany(SimSwap, { foreignKey: 'userId' });
SimSwap.belongsTo(User, { foreignKey: 'userId' });

User.hasMany(SimSwap, { foreignKey: 'resolvedBy', as: 'ResolvedSimSwaps' });
SimSwap.belongsTo(User, { foreignKey: 'resolvedBy', as: 'Resolver' });

// Notification associations
User.hasMany(Notification, { foreignKey: 'userId' });
Notification.belongsTo(User, { foreignKey: 'userId' });

Device.hasMany(Notification, { foreignKey: 'deviceId' });
Notification.belongsTo(Device, { foreignKey: 'deviceId' });

Payment.hasMany(Notification, { foreignKey: 'paymentId' });
Notification.belongsTo(Payment, { foreignKey: 'paymentId' });

SimSwap.hasMany(Notification, { foreignKey: 'simSwapId' });
Notification.belongsTo(SimSwap, { foreignKey: 'simSwapId' });

module.exports = {
  User,
  Device,
  Payment,
  LoginActivity,
  SystemPreferences,
  SimSwap,
  Notification,
};
