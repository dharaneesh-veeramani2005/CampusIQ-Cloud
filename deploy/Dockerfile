FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /source
COPY backend/pom.xml ./pom.xml
RUN mvn -B dependency:go-offline
COPY backend/src ./src
RUN mvn -B verify

FROM eclipse-temurin:21-jre
RUN groupadd --system campusiq && useradd --system --gid campusiq --home-dir /app campusiq
WORKDIR /app
COPY --from=build --chown=campusiq:campusiq /source/target/campusiq-1.0.0.jar /app/campusiq.jar
USER campusiq
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "/app/campusiq.jar"]
