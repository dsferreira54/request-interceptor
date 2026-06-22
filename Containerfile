# Build stage
FROM registry.access.redhat.com/ubi9/ubi-minimal:9.5 AS build

RUN microdnf install -y maven java-17-openjdk-devel && microdnf clean all

WORKDIR /build
COPY pom.xml .
COPY src ./src
COPY .mvn ./.mvn
COPY mvnw .

RUN chmod +x mvnw && ./mvnw -B clean package -DskipTests

# Runtime stage
FROM registry.access.redhat.com/ubi9/openjdk-17-runtime:1.20

WORKDIR /app
COPY --from=build /build/target/*.jar /app/app.jar

ENV LOG_SENSITIVE_HEADERS=true

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
