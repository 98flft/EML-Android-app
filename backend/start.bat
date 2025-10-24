@echo off
echo Starting EMI Spark Admin Server...
echo ====================================

REM Set environment variables
set NODE_TLS_REJECT_UNAUTHORIZED=0
set NODE_ENV=development

echo Environment configured:
echo - NODE_TLS_REJECT_UNAUTHORIZED: 0
echo - NODE_ENV: development
echo.

echo Starting server...
node app.js

echo.
echo Server stopped. Press any key to exit...
pause >nul
