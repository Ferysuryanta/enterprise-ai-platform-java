# Build context = root repo (lihat infra/docker-compose/docker-compose.yml),
# karena service ini mewarisi parent POM di root.

# Tahap 1: build dengan Maven (tidak perlu install Maven di laptop)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Salin semua POM dulu agar layer dependency bisa di-cache.
# Setiap service baru yang ditambahkan ke <modules> di root pom.xml
# juga harus disalin POM-nya di sini, karena Maven membaca seluruh daftar modul.
COPY pom.xml .
COPY services/knowledge-service/pom.xml services/knowledge-service/
RUN mvn -q -pl services/knowledge-service -am dependency:go-offline

COPY services/knowledge-service/src services/knowledge-service/src
RUN mvn -q -pl services/knowledge-service -am package -DskipTests

# Tahap 2: image runtime yang ringan
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system appuser
COPY --from=build /workspace/services/knowledge-service/target/*.jar app.jar
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
