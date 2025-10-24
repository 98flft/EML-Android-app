const { sequelize } = require('../db');
require('dotenv').config();

/**
 * Fix LoginActivities table schema to allow null userId values
 * This is needed for logging failed login attempts with non-existent users
 */
const fixLoginActivitySchema = async () => {
  try {
    console.log('🔧 Fixing LoginActivities table schema...');
    
    // Check if we're in development mode to use alter: true
    const isDevelopment = process.env.NODE_ENV === 'development';
    
    if (isDevelopment) {
      // In development, we can use sync with alter: true to modify the schema
      console.log('📝 Development mode: Using sync with alter: true');
      await sequelize.sync({ alter: true });
      console.log('✅ Database schema updated successfully');
    } else {
      // In production, we need to run a specific ALTER TABLE command
      console.log('📝 Production mode: Running ALTER TABLE command');
      
      // First, check if the constraint exists
      const [constraintCheck] = await sequelize.query(`
        SELECT constraint_name 
        FROM information_schema.table_constraints 
        WHERE table_name = 'LoginActivities' 
        AND constraint_type = 'NOT NULL' 
        AND column_name = 'userId'
      `);
      
      if (constraintCheck.length > 0) {
        console.log('🔍 Found NOT NULL constraint on userId column');
        
        // Alter the column to allow NULL values
        await sequelize.query(`
          ALTER TABLE "LoginActivities" 
          ALTER COLUMN "userId" DROP NOT NULL
        `);
        
        console.log('✅ Removed NOT NULL constraint from userId column');
      } else {
        console.log('ℹ️  No NOT NULL constraint found on userId column');
      }
    }
    
    console.log('🎉 LoginActivities schema fix completed successfully!');
    
  } catch (error) {
    console.error('❌ Error fixing LoginActivities schema:', error);
    throw error;
  }
};

// Run the fix if this script is executed directly
if (require.main === module) {
  fixLoginActivitySchema()
    .then(() => {
      console.log('✅ Schema fix completed successfully');
      process.exit(0);
    })
    .catch((error) => {
      console.error('❌ Schema fix failed:', error);
      process.exit(1);
    });
}

module.exports = fixLoginActivitySchema;
