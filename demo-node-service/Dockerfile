# Stage 1: Build
FROM maven:3.9.7-eclipse-temurin-21 AS build
WORKDIR /app

# Copy parent POM and sub-module POMs
COPY pom.xml .
COPY monitoring-service/pom.xml monitoring-service/
COPY demo-node-service/pom.xml demo-node-service/

# Cache dependencies
RUN mvn dependency:go-offline -B -pl demo-node-service

# Copy source code for demo-node-service
COPY demo-node-service/src demo-node-service/src

# Build demo-node-service
RUN mvn clean package -DskipTests -pl demo-node-service

# Stage 2: Runtime
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# Copy the built jar
COPY --from=build /app/demo-node-service/target/demo-node-service-*.jar app.jar

# Expose default port
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
