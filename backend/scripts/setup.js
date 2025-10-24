const fs = require('fs');
const path = require('path');

console.log('🚀 Setting up EMI Spark Admin Backend...\n');

// Check if .env already exists
const envPath = path.join(__dirname, '..', '.env');
if (fs.existsSync(envPath)) {
  console.log('⚠️  .env file already exists. Skipping creation.');
  console.log('   If you need to reset, delete .env and run setup again.\n');
} else {
  // Create .env file
  const envContent = `# Database Configuration
DB_NAME=emi_spark_admin
DB_USER=your_database_user
DB_PASSWORD=your_database_password
DB_HOST=localhost
DB_PORT=5432

# JWT Configuration
JWT_SECRET=your-super-secret-jwt-key-change-this-in-production
JWT_EXPIRE=24h

# Server Configuration
PORT=3000
NODE_ENV=development
FRONTEND_URL=http://localhost:8080

# Optional: Email/SMS Configuration (for reminders)
# EMAIL_SERVICE=gmail
# EMAIL_USER=your-email@gmail.com
# EMAIL_PASS=your-app-password
# SMS_API_KEY=your-sms-api-key
`;

  fs.writeFileSync(envPath, envContent);
  console.log('✅ Created .env file with default configuration');
}

console.log('📋 Next steps:');
console.log('1. Edit .env file with your database credentials');
console.log('2. Create PostgreSQL database: emi_spark_admin');
console.log('3. Run: npm install (if not already done)');
console.log('4. Run: npm start (or npm run dev for development)');
console.log('\n🎉 Setup complete!');
