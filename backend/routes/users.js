const express = require('express');
const bcrypt = require('bcryptjs');
const { User } = require('../models');
const authenticateJWT = require('../middlewares/authMiddleware');
const authorizeRole = require('../middlewares/roleMiddleware');

const router = express.Router();

// Get all users (Super Admin, Admin, Super Distributor, and Distributor only)
router.get('/', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Super Distributor', 'Distributor']), async (req, res) => {
  try {
    let whereClause = {};
    
    // Distributor can only see Agents
    if (req.user.role === 'Distributor') {
      whereClause = {
        role: {
          [require('sequelize').Op.in]: ['Agent']
        }
      };
    }
    // Super Distributor can only see Distributors and Agents
    else if (req.user.role === 'Super Distributor') {
      whereClause = {
        role: {
          [require('sequelize').Op.in]: ['Distributor', 'Agent']
        }
      };
    }
    // Admin can see Super Distributors, Distributors, and Agents
    else if (req.user.role === 'Admin') {
      whereClause = {
        role: {
          [require('sequelize').Op.in]: ['Super Distributor', 'Distributor', 'Agent']
        }
      };
    }
    // Super Admin can see all users (no filter)

    const users = await User.findAll({
      where: whereClause,
      attributes: { exclude: ['password'] },
      order: [['createdAt', 'DESC']]
    });

    res.json({ users });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Get user by ID (Super Admin, Admin, Super Distributor, and Distributor only)
router.get('/:id', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Super Distributor', 'Distributor']), async (req, res) => {
  try {
    const user = await User.findByPk(req.params.id, {
      attributes: { exclude: ['password'] }
    });
    
    if (!user) {
      return res.status(404).json({ message: 'User not found' });
    }

    // Distributor can only access Agents
    if (req.user.role === 'Distributor') {
      if (!['Agent'].includes(user.role)) {
        return res.status(403).json({ 
          message: 'Distributors can only access Agent accounts' 
        });
      }
    }
    // Super Distributor can only access Distributors and Agents
    else if (req.user.role === 'Super Distributor') {
      if (!['Distributor', 'Agent'].includes(user.role)) {
        return res.status(403).json({ 
          message: 'Super Distributors can only access Distributor and Agent accounts' 
        });
      }
    }
    // Admin can access Super Distributors, Distributors, and Agents
    else if (req.user.role === 'Admin') {
      if (!['Super Distributor', 'Distributor', 'Agent'].includes(user.role)) {
        return res.status(403).json({ 
          message: 'Admins can only access Super Distributor, Distributor, and Agent accounts' 
        });
      }
    }

    res.json({ user });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Update user (Super Admin, Admin, Super Distributor, and Distributor only)
router.put('/:id', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Super Distributor', 'Distributor']), async (req, res) => {
  const { email, role, status, password } = req.body;
  
  try {
    const user = await User.findByPk(req.params.id);
    if (!user) {
      return res.status(404).json({ message: 'User not found' });
    }

    // Distributor restrictions: Can only modify Agents
    if (req.user.role === 'Distributor') {
      if (!['Agent'].includes(user.role)) {
        return res.status(403).json({ 
          message: 'Distributors can only modify Agent accounts' 
        });
      }
      // Distributor can only assign role: Agent
      if (role && !['Agent'].includes(role)) {
        return res.status(403).json({ 
          message: 'Distributors can only assign Agent role' 
        });
      }
    }
    // Super Distributor restrictions: Can only modify Distributors and Agents
    else if (req.user.role === 'Super Distributor') {
      if (!['Distributor', 'Agent'].includes(user.role)) {
        return res.status(403).json({ 
          message: 'Super Distributors can only modify Distributor and Agent accounts' 
        });
      }
      // Super Distributor can only assign roles: Distributor, Agent
      if (role && !['Distributor', 'Agent'].includes(role)) {
        return res.status(403).json({ 
          message: 'Super Distributors can only assign Distributor or Agent roles' 
        });
      }
    }
    // Admin restrictions: Cannot modify Super Admin or other Admin users
    else if (req.user.role === 'Admin') {
      if (user.role === 'Super Admin' || user.role === 'Admin') {
        return res.status(403).json({ 
          message: 'Admins cannot modify Super Admin or other Admin accounts' 
        });
      }
      // Admin can only assign roles: Super Distributor, Distributor, Agent
      if (role && !['Super Distributor', 'Distributor', 'Agent'].includes(role)) {
        return res.status(403).json({ 
          message: 'Admins can only assign Super Distributor, Distributor, or Agent roles' 
        });
      }
    }

    // Check if email is being changed and if it already exists
    if (email && email !== user.email) {
      const existingUser = await User.findOne({ where: { email } });
      if (existingUser) {
        return res.status(400).json({ message: 'Email already exists' });
      }
    }

    const updateData = {};
    if (email) updateData.email = email;
    if (role) updateData.role = role;
    if (status !== undefined) updateData.status = status;
    
    // Hash new password if provided
    if (password) {
      const salt = await bcrypt.genSalt(10);
      updateData.password = await bcrypt.hash(password, salt);
    }

    await user.update(updateData);

    // Return updated user without password
    const updatedUser = await User.findByPk(req.params.id, {
      attributes: { exclude: ['password'] }
    });

    res.json({ 
      message: 'User updated successfully',
      user: updatedUser
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Delete user (Super Admin, Admin, Super Distributor, and Distributor only)
router.delete('/:id', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Super Distributor', 'Distributor']), async (req, res) => {
  try {
    const user = await User.findByPk(req.params.id);
    if (!user) {
      return res.status(404).json({ message: 'User not found' });
    }

    // Distributor restrictions: Can only delete Agents
    if (req.user.role === 'Distributor') {
      if (!['Agent'].includes(user.role)) {
        return res.status(403).json({ 
          message: 'Distributors can only delete Agent accounts' 
        });
      }
    }
    // Super Distributor restrictions: Can only delete Distributors and Agents
    else if (req.user.role === 'Super Distributor') {
      if (!['Distributor', 'Agent'].includes(user.role)) {
        return res.status(403).json({ 
          message: 'Super Distributors can only delete Distributor and Agent accounts' 
        });
      }
    }
    // Admin restrictions: Cannot delete Super Admin or other Admin users
    else if (req.user.role === 'Admin') {
      if (user.role === 'Super Admin' || user.role === 'Admin') {
        return res.status(403).json({ 
          message: 'Admins cannot delete Super Admin or other Admin accounts' 
        });
      }
    }

    // Prevent deleting own account
    if (user.id === req.user.userId) {
      return res.status(400).json({ message: 'Cannot delete your own account' });
    }

    await user.destroy();
    res.json({ message: 'User deleted successfully' });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Update own profile (any authenticated user)
router.put('/profile/update', authenticateJWT, async (req, res) => {
  const { email, password } = req.body;
  
  try {
    const user = await User.findByPk(req.user.userId);
    if (!user) {
      return res.status(404).json({ message: 'User not found' });
    }

    const updateData = {};
    
    // Check if email is being changed and if it already exists
    if (email && email !== user.email) {
      const existingUser = await User.findOne({ where: { email } });
      if (existingUser) {
        return res.status(400).json({ message: 'Email already exists' });
      }
      updateData.email = email;
    }
    
    // Hash new password if provided
    if (password) {
      const salt = await bcrypt.genSalt(10);
      updateData.password = await bcrypt.hash(password, salt);
    }

    await user.update(updateData);

    // Return updated user without password
    const updatedUser = await User.findByPk(req.user.userId, {
      attributes: { exclude: ['password'] }
    });

    res.json({ 
      message: 'Profile updated successfully',
      user: updatedUser
    });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

// Get users by role (Super Admin, Admin, Super Distributor, and Distributor only)
router.get('/role/:role', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Super Distributor', 'Distributor']), async (req, res) => {
  try {
    const requestedRole = req.params.role;
    
    // Distributor can only query Agents
    if (req.user.role === 'Distributor') {
      if (!['Agent'].includes(requestedRole)) {
        return res.status(403).json({ 
          message: 'Distributors can only query Agent role' 
        });
      }
    }
    // Super Distributor can only query Distributors and Agents
    else if (req.user.role === 'Super Distributor') {
      if (!['Distributor', 'Agent'].includes(requestedRole)) {
        return res.status(403).json({ 
          message: 'Super Distributors can only query Distributor and Agent roles' 
        });
      }
    }
    // Admin can query Super Distributors, Distributors, and Agents
    else if (req.user.role === 'Admin') {
      if (!['Super Distributor', 'Distributor', 'Agent'].includes(requestedRole)) {
        return res.status(403).json({ 
          message: 'Admins can only query Super Distributor, Distributor, and Agent roles' 
        });
      }
    }

    const users = await User.findAll({
      where: { role: requestedRole },
      attributes: { exclude: ['password'] },
      order: [['createdAt', 'DESC']]
    });
    
    res.json({ users });
  } catch (err) {
    res.status(500).json({ message: err.message });
  }
});

module.exports = router;
