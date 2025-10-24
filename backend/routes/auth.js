const express = require('express');
const jwt = require('jsonwebtoken');
const bcrypt = require('bcryptjs');
const { User, LoginActivity } = require('../models');
const authenticateJWT = require('../middlewares/authMiddleware');
const authorizeRole = require('../middlewares/roleMiddleware');

const router = express.Router();

// Helper function to parse user agent
const parseUserAgent = (userAgent) => {
  if (!userAgent) return { browser: 'Unknown', os: 'Unknown', deviceType: 'Unknown' };
  
  let browser = 'Unknown';
  let os = 'Unknown';
  let deviceType = 'Desktop';
  
  // Browser detection
  if (userAgent.includes('Chrome')) browser = 'Chrome';
  else if (userAgent.includes('Firefox')) browser = 'Firefox';
  else if (userAgent.includes('Safari')) browser = 'Safari';
  else if (userAgent.includes('Edge')) browser = 'Edge';
  
  // OS detection
  if (userAgent.includes('Windows')) os = 'Windows';
  else if (userAgent.includes('Mac')) os = 'macOS';
  else if (userAgent.includes('Linux')) os = 'Linux';
  else if (userAgent.includes('Android')) os = 'Android';
  else if (userAgent.includes('iOS')) os = 'iOS';
  
  // Device type detection
  if (userAgent.includes('Mobile') || userAgent.includes('Android') || userAgent.includes('iPhone')) {
    deviceType = 'Mobile';
  } else if (userAgent.includes('Tablet') || userAgent.includes('iPad')) {
    deviceType = 'Tablet';
  }
  
  return { browser, os, deviceType };
};

// Helper function to log login activity
const logLoginActivity = async (userId, req, status, message) => {
  try {
    const { browser, os, deviceType } = parseUserAgent(req.headers['user-agent']);
    
    await LoginActivity.create({
      userId,
      ipAddress: req.ip || req.connection.remoteAddress || 'Unknown',
      userAgent: req.headers['user-agent'] || 'Unknown',
      status,
      message,
      browser,
      os,
      deviceType,
      location: 'Unknown' // Could be enhanced with IP geolocation
    });
  } catch (error) {
    console.error('Failed to log login activity:', error);
  }
};

// Public User Registration (for initial account creation)
router.post('/register', async (req, res) => {
  const { email, password, role } = req.body;
  
  try {
    // For public registration, only allow Agent role by default
    // Other roles should be created by authenticated users with proper permissions
    const allowedRoles = ['Agent'];
    
    // If role is not specified or not allowed, default to Agent
    const userRole = role && allowedRoles.includes(role) ? role : 'Agent';

    // Check if user already exists
    const existingUser = await User.findOne({ where: { email } });
    if (existingUser) {
      return res.status(400).json({ message: 'User already exists with this email' });
    }

    // Hash password
    const salt = await bcrypt.genSalt(10);
    const hashedPassword = await bcrypt.hash(password, salt);

    // Create user
    const user = await User.create({
      email,
      password: hashedPassword,
      role: userRole, // Use validated role
    });

    res.status(201).json({ 
      message: 'User created successfully',
      user: {
        id: user.id,
        email: user.email,
        role: user.role,
        status: user.status
      }
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Authenticated User Registration (for creating users with specific roles)
router.post('/register-user', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Super Distributor', 'Distributor']), async (req, res) => {
  const { email, password, role } = req.body;
  
  try {
    // Distributor restrictions: Can only create Agent
    if (req.user.role === 'Distributor') {
      if (!role || !['Agent'].includes(role)) {
        return res.status(403).json({ 
          message: 'Distributors can only create Agent accounts' 
        });
      }
    }
    // Super Distributor restrictions: Can only create Distributor or Agent
    else if (req.user.role === 'Super Distributor') {
      if (!role || !['Distributor', 'Agent'].includes(role)) {
        return res.status(403).json({ 
          message: 'Super Distributors can only create Distributor or Agent accounts' 
        });
      }
    }
    // Admin restrictions: Can only create Super Distributor, Distributor, or Agent
    else if (req.user.role === 'Admin') {
      if (!role || !['Super Distributor', 'Distributor', 'Agent'].includes(role)) {
        return res.status(403).json({ 
          message: 'Admins can only create Super Distributor, Distributor, or Agent accounts' 
        });
      }
    }

    // Check if user already exists
    const existingUser = await User.findOne({ where: { email } });
    if (existingUser) {
      return res.status(400).json({ message: 'User already exists with this email' });
    }

    // Hash password
    const salt = await bcrypt.genSalt(10);
    const hashedPassword = await bcrypt.hash(password, salt);

    // Create user
    const user = await User.create({
      email,
      password: hashedPassword,
      role: role || 'Agent', // Default role if not specified
    });

    res.status(201).json({ 
      message: 'User created successfully',
      user: {
        id: user.id,
        email: user.email,
        role: user.role,
        status: user.status
      }
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// User Login
router.post('/login', async (req, res) => {
  const { email, password } = req.body;
  
  try {
    // Find user by email
    const user = await User.findOne({ where: { email } });
    if (!user) {
      // Log failed login attempt
      await logLoginActivity(null, req, 'failure', 'User not found');
      return res.status(404).json({ message: 'User not found' });
    }

    // Check if user is active
    if (!user.status) {
      // Log failed login attempt
      await logLoginActivity(user.id, req, 'failure', 'Account deactivated');
      return res.status(403).json({ message: 'Account is deactivated' });
    }

    // Verify password
    const isMatch = await bcrypt.compare(password, user.password);
    if (!isMatch) {
      // Log failed login attempt
      await logLoginActivity(user.id, req, 'failure', 'Invalid password');
      return res.status(400).json({ message: 'Invalid credentials' });
    }

    // Generate JWT token
    const token = jwt.sign(
      { 
        userId: user.id, 
        email: user.email,
        role: user.role 
      }, 
      process.env.JWT_SECRET, 
      { expiresIn: process.env.JWT_EXPIRE || '24h' }
    );

    // Log successful login
    await logLoginActivity(user.id, req, 'success', 'Successful login');

    res.json({ 
      message: 'Login successful',
      token,
      user: {
        id: user.id,
        email: user.email,
        role: user.role
      }
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Get current user profile
router.get('/profile', authenticateJWT, async (req, res) => {
  try {
    const user = await User.findByPk(req.user.userId, {
      attributes: { exclude: ['password'] }
    });
    
    if (!user) {
      return res.status(404).json({ message: 'User not found' });
    }

    res.json({ user });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Update current user profile
router.put('/profile', authenticateJWT, async (req, res) => {
  try {
    const { email, fullName, phone, department, location } = req.body;
    const userId = req.user.userId;

    // Check if email is being changed and if it's already taken
    if (email) {
      const existingUser = await User.findOne({
        where: { 
          email: email,
          id: { [require('sequelize').Op.ne]: userId }
        }
      });
      
      if (existingUser) {
        return res.status(400).json({ message: 'Email already in use' });
      }
    }

    // Update user profile
    const updateData = {};
    if (email) updateData.email = email;
    if (fullName) updateData.fullName = fullName;
    if (phone) updateData.phone = phone;
    if (department) updateData.department = department;
    if (location) updateData.location = location;

    const [updatedRows] = await User.update(updateData, {
      where: { id: userId },
      returning: true
    });

    if (updatedRows === 0) {
      return res.status(404).json({ message: 'User not found' });
    }

    // Get updated user data
    const updatedUser = await User.findByPk(userId, {
      attributes: { exclude: ['password'] }
    });

    res.json({ 
      message: 'Profile updated successfully',
      user: updatedUser 
    });
  } catch (err) {
    console.error('Profile update error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Change password
router.put('/change-password', authenticateJWT, async (req, res) => {
  try {
    const { currentPassword, newPassword } = req.body;
    const userId = req.user.userId;

    // Validate input
    if (!currentPassword || !newPassword) {
      return res.status(400).json({ message: 'Current password and new password are required' });
    }

    if (newPassword.length < 6) {
      return res.status(400).json({ message: 'New password must be at least 6 characters long' });
    }

    // Get user with password
    const user = await User.findByPk(userId);
    if (!user) {
      return res.status(404).json({ message: 'User not found' });
    }

    // Verify current password
    const isCurrentPasswordValid = await bcrypt.compare(currentPassword, user.password);
    if (!isCurrentPasswordValid) {
      return res.status(400).json({ message: 'Current password is incorrect' });
    }

    // Hash new password
    const saltRounds = 12;
    const hashedNewPassword = await bcrypt.hash(newPassword, saltRounds);

    // Update password
    await User.update(
      { password: hashedNewPassword },
      { where: { id: userId } }
    );

    res.json({ 
      message: 'Password changed successfully' 
    });
  } catch (err) {
    console.error('Change password error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Get login activity
router.get('/login-activity', authenticateJWT, async (req, res) => {
  try {
    const userId = req.user.userId;
    const { page = 1, limit = 20 } = req.query;
    
    const offset = (page - 1) * limit;
    
    const { count, rows: activities } = await LoginActivity.findAndCountAll({
      where: { userId },
      order: [['createdAt', 'DESC']],
      limit: parseInt(limit),
      offset: parseInt(offset),
      attributes: ['id', 'ipAddress', 'userAgent', 'status', 'message', 'browser', 'os', 'deviceType', 'location', 'createdAt']
    });

    res.json({
      activities,
      pagination: {
        total: count,
        page: parseInt(page),
        limit: parseInt(limit),
        totalPages: Math.ceil(count / limit)
      }
    });
  } catch (err) {
    console.error('Get login activity error:', err);
    res.status(500).json({ message: err.message });
  }
});

module.exports = router;
