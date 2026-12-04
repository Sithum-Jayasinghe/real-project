# Build stage: compile and package with Maven
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Copy only the POM first so dependency layers cache separately
COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn package -DskipTests -B

# Run stage: slim JRE image
FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /app/target/inventory-service-1.0.0.jar app.jar
COPY src/main/resources/certs/aiven-ca.pem /app/aiven-ca.pem

EXPOSE 8082
ENTRYPOINT ["java", "-XX:+UseSerialGC", "-Xms64m", "-Xmx256m", "-jar", "app.jar"]
