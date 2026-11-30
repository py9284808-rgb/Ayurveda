# ============================================================================
# AyurvedaCare Multi-Stage Production Dockerfile for Render / Cloud Deploy
# ============================================================================

# --- Stage 1: Build JAR from Source ---
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder

WORKDIR /build

# Copy dependency definition
COPY backend/pom.xml .
RUN mvn dependency:go-offline -B || true

# Copy source code and package executable fat jar
COPY backend/src ./src
RUN mvn clean package -DskipTests

# --- Stage 2: Slim Runtime Environment ---
FROM eclipse-temurin:21-jre-alpine

LABEL maintainer="AyurvedaCare Engineering Consortium"
LABEL description="AyurvedaCare Multi-Tenant E-Commerce Platform"

RUN apk add --no-cache curl sqlite bash

# Non-root user for container security
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
WORKDIR /app

# Ensure persistent data directory exists
RUN mkdir -p /app/data && chown -R appuser:appgroup /app

# Copy artifact from builder stage
COPY --from=builder /build/target/*.jar app.jar

ENV PORT=8080 \
    DB_URL="jdbc:sqlite:/app/data/ayurvedacare.db" \
    JWT_SECRET="9vB6q7Z1uY3wE5rT8yU2iO4pA6sD8fG0hJ2kL4zX6cV8bN0mQ2wE4rT6yU8iO0pA" \
    CORS_ALLOWED_ORIGINS="*"

USER appuser

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
  CMD curl -f http://localhost:8080/api/storefront/list || exit 1

ENTRYPOINT ["java", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
