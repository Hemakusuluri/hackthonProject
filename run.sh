#!/usr/bin/env bash
set -e

echo "======================================================================"
echo "Starting Starlight Stays Microservices Platform"
echo "======================================================================"

echo "Step 1: Building all services..."
./mvnw clean package -DskipTests

echo "Step 2: Starting Discovery Server (8761)..."
java -jar discovery-server/target/discovery-server-1.0.0-SNAPSHOT.jar &
sleep 15

echo "Step 3: Starting User Service (8081)..."
java -jar user-service/target/user-service-1.0.0-SNAPSHOT.jar &

echo "Step 4: Starting Room Service Instance 1 (8082)..."
java -jar room-service/target/room-service-1.0.0-SNAPSHOT.jar &

echo "Step 5: Starting Room Service Instance 2 (8084 - Load Balancing)..."
java -Dserver.port=8084 -jar room-service/target/room-service-1.0.0-SNAPSHOT.jar &

echo "Step 6: Starting Booking Service (8083)..."
java -jar booking-service/target/booking-service-1.0.0-SNAPSHOT.jar &

echo "Step 7: Starting API Gateway (8080)..."
java -jar api-gateway/target/api-gateway-1.0.0-SNAPSHOT.jar &

echo "======================================================================"
echo "All services running in background. Use kill to terminate."
echo "======================================================================"
