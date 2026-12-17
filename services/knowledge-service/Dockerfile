# Build context = repo root (see infra/docker-compose/docker-compose.yml),
# because this service inherits the parent POM at the root.

# Stage 1: build with Maven (no local Maven install needed)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Copy the POMs first so the dependency layer can be cached.
# Every service added to <modules> in the root pom.xml must have its POM
# copied here too, because Maven reads the whole module list.
COPY pom.xml .
COPY services/knowledge-service/pom.xml services/knowledge-service/
COPY services/ai-gateway-service/pom.xml services/ai-gateway-service/
RUN mvn -q -pl services/knowledge-service -am dependency:go-offline

COPY services/knowledge-service/src services/knowledge-service/src
RUN mvn -q -pl services/knowledge-service -am package -DskipTests

# Stage 2: slim runtime image
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system appuser
COPY --from=build /workspace/services/knowledge-service/target/*.jar app.jar
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
