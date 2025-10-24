const express = require('express');
const { SimSwap, Device, User } = require('../models');
const SimSwapService = require('../services/simSwapService');
const authenticateJWT = require('../middlewares/authMiddleware');
const authorizeRole = require('../middlewares/roleMiddleware');

const router = express.Router();

// Detect SIM swap (API endpoint for external systems)
router.post('/detect', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Super Distributor']), async (req, res) => {
  try {
    const { deviceId, simData } = req.body;
    
    if (!deviceId || !simData) {
      return res.status(400).json({ 
        message: 'Device ID and SIM data are required' 
      });
    }

    const simSwap = await SimSwapService.detectSimSwap(deviceId, simData);
    
    if (simSwap) {
      res.json({
        success: true,
        message: 'SIM swap detected',
        simSwap
      });
    } else {
      res.json({
        success: true,
        message: 'No SIM swap detected',
        simSwap: null
      });
    }
  } catch (err) {
    console.error('SIM swap detection error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Get SIM swap history for a device
router.get('/device/:deviceId', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Distributor', 'Super Distributor']), async (req, res) => {
  try {
    const { deviceId } = req.params;
    const { limit = 10 } = req.query;
    
    const simSwaps = await SimSwapService.getSimSwapHistory(deviceId, parseInt(limit));
    
    res.json({
      success: true,
      simSwaps
    });
  } catch (err) {
    console.error('Get SIM swap history error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Get all SIM swaps (Super Admin only)
router.get('/', authenticateJWT, authorizeRole(['Super Admin']), async (req, res) => {
  try {
    const { page = 1, limit = 20, status, riskLevel } = req.query;
    const offset = (page - 1) * limit;
    
    const whereClause = {};
    if (status) whereClause.status = status;
    if (riskLevel) whereClause.riskLevel = riskLevel;
    
    const { count, rows: simSwaps } = await SimSwap.findAndCountAll({
      where: whereClause,
      include: [
        {
          model: Device,
          attributes: ['id', 'imei', 'customer_name', 'status']
        },
        {
          model: User,
          as: 'Resolver',
          attributes: ['id', 'email', 'role']
        }
      ],
      order: [['createdAt', 'DESC']],
      limit: parseInt(limit),
      offset: parseInt(offset)
    });
    
    res.json({
      success: true,
      simSwaps,
      pagination: {
        total: count,
        page: parseInt(page),
        limit: parseInt(limit),
        totalPages: Math.ceil(count / limit)
      }
    });
  } catch (err) {
    console.error('Get all SIM swaps error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Get SIM swap by ID
router.get('/:id', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Agent', 'Super Distributor']), async (req, res) => {
  try {
    const { id } = req.params;
    
    const simSwap = await SimSwap.findByPk(id, {
      include: [
        {
          model: Device,
          attributes: ['id', 'imei', 'customer_name', 'status']
        },
        {
          model: User,
          as: 'Resolver',
          attributes: ['id', 'email', 'role']
        }
      ]
    });
    
    if (!simSwap) {
      return res.status(404).json({ message: 'SIM swap record not found' });
    }
    
    res.json({
      success: true,
      simSwap
    });
  } catch (err) {
    console.error('Get SIM swap error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Resolve SIM swap
router.put('/:id/resolve', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Super Distributor']), async (req, res) => {
  try {
    const { id } = req.params;
    const { status, notes } = req.body;
    const resolvedBy = req.user.userId;
    
    if (!status || !['verified', 'false_positive', 'resolved'].includes(status)) {
      return res.status(400).json({ 
        message: 'Valid status is required (verified, false_positive, resolved)' 
      });
    }
    
    const simSwap = await SimSwapService.resolveSimSwap(id, resolvedBy, status, notes);
    
    res.json({
      success: true,
      message: 'SIM swap resolved successfully',
      simSwap
    });
  } catch (err) {
    console.error('Resolve SIM swap error:', err);
    res.status(500).json({ message: err.message });
  }
});

// Get SIM swap statistics
router.get('/stats/summary', authenticateJWT, authorizeRole(['Super Admin', 'Admin', 'Super Distributor']), async (req, res) => {
  try {
    const totalSimSwaps = await SimSwap.count();
    const detectedSimSwaps = await SimSwap.count({ where: { status: 'detected' } });
    const verifiedSimSwaps = await SimSwap.count({ where: { status: 'verified' } });
    const falsePositiveSimSwaps = await SimSwap.count({ where: { status: 'false_positive' } });
    const criticalRiskSimSwaps = await SimSwap.count({ where: { riskLevel: 'critical' } });
    const highRiskSimSwaps = await SimSwap.count({ where: { riskLevel: 'high' } });
    
    // Get recent SIM swaps (last 7 days)
    const sevenDaysAgo = new Date();
    sevenDaysAgo.setDate(sevenDaysAgo.getDate() - 7);
    
    const recentSimSwaps = await SimSwap.count({
      where: {
        createdAt: {
          [require('sequelize').Op.gte]: sevenDaysAgo
        }
      }
    });
    
    res.json({
      success: true,
      stats: {
        total: totalSimSwaps,
        detected: detectedSimSwaps,
        verified: verifiedSimSwaps,
        falsePositive: falsePositiveSimSwaps,
        criticalRisk: criticalRiskSimSwaps,
        highRisk: highRiskSimSwaps,
        recent: recentSimSwaps
      }
    });
  } catch (err) {
    console.error('Get SIM swap stats error:', err);
    res.status(500).json({ message: err.message });
  }
});

module.exports = router;
