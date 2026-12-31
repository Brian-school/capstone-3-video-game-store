# Builds one image that serves both the API and the frontend on port 8080.
# It still needs a MySQL database; docker-compose.yml starts one alongside it.

FROM maven:3-eclipse-temurin-27 AS build
WORKDIR /app

# Download dependencies first, so they stay cached until pom.xml changes.
COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src/backend src/backend
# Spring Boot serves anything in static/ as the website.
COPY src/frontend src/backend/main/resources/static
RUN mvn -B package -Dmaven.test.skip=true

FROM eclipse-temurin:27-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
USER nobody
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
