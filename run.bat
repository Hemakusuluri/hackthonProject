@echo off
echo ======================================================================
echo Starting Starlight Stays Microservices Platform
echo ======================================================================

set JAVA_HOME=c:\hackthon-project\.tools\jdk17\jdk-17.0.21.1+2
set PATH=%JAVA_HOME%\bin;%PATH%

echo.
echo Step 1: Building all services...
call mvn.cmd clean package -DskipTests

if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Build failed! Exiting.
    exit /b %ERRORLEVEL%
)

echo.
echo Step 2: Starting Discovery Server (Port 8761)...
start "Discovery Server (8761)" java -jar discovery-server\target\discovery-server-1.0.0-SNAPSHOT.jar

echo Waiting 15 seconds for Eureka to initialize...
timeout /t 15 /nobreak > nul

echo.
echo Step 3: Starting User Service (Port 8081)...
start "User Service (8081)" java -jar user-service\target\user-service-1.0.0-SNAPSHOT.jar

echo.
echo Step 4: Starting Room Service Instance 1 (Port 8082)...
start "Room Service 1 (8082)" java -jar room-service\target\room-service-1.0.0-SNAPSHOT.jar

echo.
echo Step 5: Starting Room Service Instance 2 (Port 8084 - Load Balancing Demo)...
start "Room Service 2 (8084)" java -Dserver.port=8084 -jar room-service\target\room-service-1.0.0-SNAPSHOT.jar

echo.
echo Step 6: Starting Booking Service (Port 8083)...
start "Booking Service (8083)" java -jar booking-service\target\booking-service-1.0.0-SNAPSHOT.jar

echo.
echo Step 7: Starting API Gateway (Port 8080)...
start "API Gateway (8080)" java -jar api-gateway\target\api-gateway-1.0.0-SNAPSHOT.jar

echo.
echo ======================================================================
echo All 6 services started!
echo - Eureka Dashboard: http://localhost:8761
echo - API Gateway:      http://localhost:8080
echo - User Service:     http://localhost:8081/swagger-ui.html
echo - Room Service 1:   http://localhost:8082/swagger-ui.html
echo - Room Service 2:   http://localhost:8084 (LB Instance)
echo - Booking Service:  http://localhost:8083/swagger-ui.html
echo ======================================================================
