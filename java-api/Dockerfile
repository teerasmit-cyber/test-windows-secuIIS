
# ==============================
# Stage 1: Build Java Application
# ==============================
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /src

COPY pom.xml .
COPY src ./src

# Build with detailed Maven logs
RUN mvn -B -DskipTests clean package

# Check generated JAR
RUN ls -lh /src/target/*.jar

# ==============================
# Stage 2: Runtime
# ==============================
FROM eclipse-temurin:21-jre

WORKDIR /app

RUN useradd --system --uid 10001 appuser \
    && mkdir -p /app/storage \
    && chown -R appuser:appuser /app

COPY --from=build /src/target/secure-dms-api.jar /app/app.jar

USER appuser

EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
