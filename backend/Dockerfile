# syntax=docker/dockerfile:1
# API Spring Boot : compilée avec le wrapper Maven, exécutée sur un JRE 17.
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q dependency:go-offline
COPY src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q package -DskipTests && cp target/*.jar app.jar

FROM eclipse-temurin:17-jre
RUN useradd --system --uid 1001 jobtrack && mkdir -p /data/uploads && chown jobtrack /data/uploads
USER jobtrack
WORKDIR /app
COPY --from=build /app/app.jar app.jar
ENV STORAGE_DIR=/data/uploads
EXPOSE 8080 8443
ENTRYPOINT ["java", "-jar", "app.jar"]
