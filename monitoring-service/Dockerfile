# Stage 1: Build
FROM maven:3.9.7-eclipse-temurin-21 AS build
WORKDIR /app

# Copy parent POM and sub-module POMs
COPY pom.xml .
COPY monitoring-service/pom.xml monitoring-service/
COPY demo-node-service/pom.xml demo-node-service/

# Cache dependencies
RUN mvn dependency:go-offline -B -pl monitoring-service

# Copy source code for monitoring-service
COPY monitoring-service/src monitoring-service/src

# Build monitoring-service
RUN mvn clean package -DskipTests -pl monitoring-service

# Stage 2: Runtime
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# Copy the built jar
COPY --from=build /app/monitoring-service/target/monitoring-service-*.jar app.jar

# Expose port and configure startup command
EXPOSE 8080
ENTRYPOINT ["java", "-Dspring.profiles.active=prod", "-jar", "app.jar"]
