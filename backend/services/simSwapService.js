const { SimSwap, Device, User, SystemPreferences } = require('../models');
const NotificationService = require('./notificationService');

class SimSwapService {
  // Simulate SIM swap detection (in real implementation, this would integrate with carrier APIs)
  static async detectSimSwap(deviceId, newSimData) {
    try {
      const device = await Device.findByPk(deviceId, {
        include: [{
          model: User,
          as: 'owner',
          include: [{
            model: SystemPreferences
          }]
        }]
      });

      if (!device) {
        throw new Error('Device not found');
      }

      // Get user's SIM swap detection preferences
      const preferences = device.owner?.SystemPreferences;
      if (!preferences || !preferences.simSwapDetection) {
        console.log('SIM swap detection disabled for user');
        return null;
      }

      // Check for existing SIM data (in real implementation, this would be stored)
      const existingSimData = await this.getLastKnownSimData(deviceId);
      
      if (!existingSimData) {
        // First time detection - store initial SIM data
        await this.storeSimData(deviceId, newSimData);
        return null;
      }

      // Compare SIM data
      const isSimChanged = this.compareSimData(existingSimData, newSimData);
      
      if (isSimChanged) {
        // SIM swap detected
        const simSwap = await this.createSimSwapRecord(deviceId, existingSimData, newSimData);
        
        // Create notification
        await NotificationService.createSimSwapDetectedNotification(simSwap);
        
        // Send alerts if enabled
        if (preferences.simSwapAlertEmail || preferences.simSwapAlertSms) {
          await this.sendSimSwapAlert(device, simSwap, preferences);
        }

        return simSwap;
      }

      return null;
    } catch (error) {
      console.error('SIM swap detection error:', error);
      throw error;
    }
  }

  // Get last known SIM data for a device
  static async getLastKnownSimData(deviceId) {
    try {
      const lastSimSwap = await SimSwap.findOne({
        where: { deviceId },
        order: [['createdAt', 'DESC']]
      });

      if (lastSimSwap) {
        return {
          simId: lastSimSwap.newSimId,
          carrier: lastSimSwap.newCarrier,
          phoneNumber: lastSimSwap.newPhoneNumber
        };
      }

      // In real implementation, you might have a separate SIM data table
      // For now, return null to indicate no previous data
      return null;
    } catch (error) {
      console.error('Error getting last known SIM data:', error);
      return null;
    }
  }

  // Store SIM data (initial or after verification)
  static async storeSimData(deviceId, simData) {
    try {
      // In real implementation, you would store this in a separate SIM data table
      // For now, we'll create a SimSwap record with status 'verified'
      const simSwap = await SimSwap.create({
        deviceId,
        userId: simData.userId,
        newSimId: simData.simId,
        newCarrier: simData.carrier,
        newPhoneNumber: simData.phoneNumber,
        detectionMethod: 'initial',
        status: 'verified',
        riskLevel: 'low',
        alertSent: false
      });

      return simSwap;
    } catch (error) {
      console.error('Error storing SIM data:', error);
      throw error;
    }
  }

  // Compare SIM data to detect changes
  static compareSimData(existingData, newData) {
    return (
      existingData.simId !== newData.simId ||
      existingData.carrier !== newData.carrier ||
      existingData.phoneNumber !== newData.phoneNumber
    );
  }

  // Create SIM swap record
  static async createSimSwapRecord(deviceId, existingData, newData) {
    try {
      const device = await Device.findByPk(deviceId);
      
      const simSwap = await SimSwap.create({
        deviceId,
        userId: device.user_id || 1, // Default user if not set
        previousSimId: existingData.simId,
        newSimId: newData.simId,
        previousCarrier: existingData.carrier,
        newCarrier: newData.carrier,
        previousPhoneNumber: existingData.phoneNumber,
        newPhoneNumber: newData.phoneNumber,
        detectionMethod: 'api',
        status: 'detected',
        riskLevel: this.calculateRiskLevel(existingData, newData),
        alertSent: false
      });

      return simSwap;
    } catch (error) {
      console.error('Error creating SIM swap record:', error);
      throw error;
    }
  }

  // Calculate risk level based on SIM change characteristics
  static calculateRiskLevel(existingData, newData) {
    let riskScore = 0;

    // SIM ID change (highest risk)
    if (existingData.simId !== newData.simId) {
      riskScore += 3;
    }

    // Carrier change (medium risk)
    if (existingData.carrier !== newData.carrier) {
      riskScore += 2;
    }

    // Phone number change (medium risk)
    if (existingData.phoneNumber !== newData.phoneNumber) {
      riskScore += 2;
    }

    // Determine risk level
    if (riskScore >= 5) return 'critical';
    if (riskScore >= 3) return 'high';
    if (riskScore >= 1) return 'medium';
    return 'low';
  }

  // Send SIM swap alert
  static async sendSimSwapAlert(device, simSwap, preferences) {
    try {
      const alertData = {
        deviceId: device.id,
        deviceImei: device.imei,
        customerName: device.customer_name,
        simSwapId: simSwap.id,
        riskLevel: simSwap.riskLevel,
        previousSim: simSwap.previousSimId,
        newSim: simSwap.newSimId,
        previousCarrier: simSwap.previousCarrier,
        newCarrier: simSwap.newCarrier,
        previousPhone: simSwap.previousPhoneNumber,
        newPhone: simSwap.newPhoneNumber,
        detectedAt: simSwap.createdAt
      };

      // Send email alert
      if (preferences.simSwapAlertEmail) {
        await this.sendEmailAlert(device.owner, alertData);
      }

      // Send SMS alert
      if (preferences.simSwapAlertSms) {
        await this.sendSmsAlert(device.owner, alertData);
      }

      // Update alert sent status
      await simSwap.update({
        alertSent: true,
        alertSentAt: new Date()
      });

      console.log('SIM swap alert sent for device:', device.imei);
    } catch (error) {
      console.error('Error sending SIM swap alert:', error);
    }
  }

  // Send email alert (placeholder - integrate with email service)
  static async sendEmailAlert(user, alertData) {
    try {
      // In real implementation, integrate with email service (SendGrid, AWS SES, etc.)
      console.log('📧 SIM Swap Email Alert:', {
        to: user.email,
        subject: `SIM Swap Detected - Device ${alertData.deviceImei}`,
        data: alertData
      });

      // Simulate email sending
      return true;
    } catch (error) {
      console.error('Error sending email alert:', error);
      return false;
    }
  }

  // Send SMS alert (placeholder - integrate with SMS service)
  static async sendSmsAlert(user, alertData) {
    try {
      // In real implementation, integrate with SMS service (Twilio, AWS SNS, etc.)
      console.log('📱 SIM Swap SMS Alert:', {
        to: user.phone || 'N/A',
        message: `SIM swap detected on device ${alertData.deviceImei}. Risk level: ${alertData.riskLevel}`,
        data: alertData
      });

      // Simulate SMS sending
      return true;
    } catch (error) {
      console.error('Error sending SMS alert:', error);
      return false;
    }
  }

  // Get SIM swap history for a device
  static async getSimSwapHistory(deviceId, limit = 10) {
    try {
      const simSwaps = await SimSwap.findAll({
        where: { deviceId },
        order: [['createdAt', 'DESC']],
        limit,
        include: [{
          model: User,
          as: 'Resolver',
          attributes: ['id', 'email', 'role']
        }]
      });

      return simSwaps;
    } catch (error) {
      console.error('Error getting SIM swap history:', error);
      throw error;
    }
  }

  // Resolve SIM swap (mark as verified or false positive)
  static async resolveSimSwap(simSwapId, resolvedBy, status, notes) {
    try {
      const simSwap = await SimSwap.findByPk(simSwapId);
      if (!simSwap) {
        throw new Error('SIM swap record not found');
      }

      await simSwap.update({
        status,
        notes,
        resolvedAt: new Date(),
        resolvedBy
      });

      return simSwap;
    } catch (error) {
      console.error('Error resolving SIM swap:', error);
      throw error;
    }
  }
}

module.exports = SimSwapService;
