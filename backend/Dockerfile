# --- build stage ---
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY config/checkstyle/checkstyle.xml config/checkstyle/checkstyle.xml
COPY backend/pom.xml backend/pom.xml
RUN mvn -B -q -f backend/pom.xml dependency:go-offline
COPY backend/src backend/src
RUN mvn -B -q -f backend/pom.xml package -DskipTests

# --- runtime stage ---
FROM eclipse-temurin:21-jre
RUN groupadd --system app && useradd --system --gid app app \
    && mkdir -p /data/storage && chown -R app:app /data
WORKDIR /app
COPY --from=build /workspace/backend/target/patternpdf-backend-*.jar app.jar
USER app
EXPOSE 8080
ENV SPRING_PROFILES_ACTIVE=docker
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
