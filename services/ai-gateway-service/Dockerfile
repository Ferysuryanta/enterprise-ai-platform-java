# Build context = repo root (see infra/docker-compose/docker-compose.yml),
# because this service inherits the parent POM at the root.

# Stage 1: build with Maven (no local Maven install needed)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Copy every module POM listed in the root pom.xml, then this service's sources.
COPY pom.xml .
COPY services/knowledge-service/pom.xml services/knowledge-service/
COPY services/ai-gateway-service/pom.xml services/ai-gateway-service/
RUN mvn -q -pl services/ai-gateway-service -am dependency:go-offline

COPY services/ai-gateway-service/src services/ai-gateway-service/src
RUN mvn -q -pl services/ai-gateway-service -am package -DskipTests

# Stage 2: slim runtime image
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system appuser
COPY --from=build /workspace/services/ai-gateway-service/target/*.jar app.jar
USER appuser
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
