# EMI Spark Admin Backend

A clean and efficient backend API for managing EMI (Equated Monthly Installment) payments, device tracking, and user management.

## Quick Start

1. **Install dependencies**
   ```bash
   npm install
   ```

2. **Setup environment**
   ```bash
   npm run setup
   ```

3. **Start the server**
   ```bash
   npm start
   ```

## Features

- **User Management**: Registration, authentication, and role-based access control
- **Device Management**: Device enrollment, locking/unlocking, and wiping
- **EMI Payment Processing**: Payment tracking, overdue management, and penalty calculations
- **JWT Authentication**: Secure API endpoints with token-based authentication
- **Role-Based Access Control**: Super Admin, Admin, and Agent roles

## Tech Stack

- **Node.js** with Express.js
- **PostgreSQL** database (Aiven)
- **Sequelize** ORM
- **JWT** for authentication
- **bcryptjs** for password hashing

## API Endpoints

### Authentication
- `POST /api/auth/register` - User registration
- `POST /api/auth/login` - User login
- `GET /api/auth/profile` - Get current user profile

### User Management
- `GET /api/users` - Get all users (Super Admin only)
- `PUT /api/users/:id` - Update user (Super Admin only)
- `DELETE /api/users/:id` - Delete user (Super Admin only)

### Device Management
- `GET /api/devices` - Get all devices
- `POST /api/devices` - Enroll new device
- `PUT /api/devices/:id/lock` - Lock device
- `PUT /api/devices/:id/unlock` - Unlock device

### EMI Payments
- `GET /api/emi` - Get all payments
- `POST /api/emi/:deviceId/pay` - Process payment
- `GET /api/emi/stats/summary` - Payment statistics

### System
- `GET /api/health` - Health check

## Database Models

- **User**: Authentication and role management
- **Device**: Device information and status
- **Payment**: EMI payment tracking

## Scripts

- `npm start` - Start production server
- `npm run dev` - Start development server with nodemon
- `npm run setup` - Create .env file

## Configuration

The application uses environment variables for configuration. Run `npm run setup` to create the `.env` file with proper database and JWT settings.