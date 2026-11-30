# ==============================================================================
# Multi-stage Dockerfile for CinemaHub Spring Boot Full-Stack App
# Suitable for Render.com, Railway.app, Fly.io, AWS, and GCP Cloud Run
# ==============================================================================

# Build Stage
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

# Cache Maven dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code and build executable JAR
COPY src ./src
RUN mvn clean package -DskipTests -B

# Runtime Stage
FROM eclipse-temurin:21-jre
WORKDIR /app

# Copy built JAR from builder
COPY --from=build /app/target/*.jar app.jar

# Dynamic PORT environment variable for cloud host environments
EXPOSE 8080
ENV PORT=8080

ENTRYPOINT ["java", "-Dserver.port=${PORT}", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
