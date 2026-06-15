# ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
# Stage 1 — Dependency cache
#   Pulls all Maven deps first so Docker layer cache is reused
#   on code-only changes (avoids re-downloading jars every build)
# ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FROM maven:3.9-eclipse-temurin-21 AS deps
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -q

# ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
# Stage 2 — Build
#   Compiles source and packages the fat JAR
# ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FROM deps AS build
COPY src ./src
RUN mvn package -DskipTests -q

# ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
# Stage 3 — Extract layered JAR
#   Spring Boot 3 supports layered JARs — splits the fat JAR into
#   4 layers (dependencies / spring-boot-loader / snapshot-deps /
#   application) so Docker only rebuilds changed layers.
# ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FROM eclipse-temurin:21-jre-alpine AS extract
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
RUN java -Djarmode=layertools -jar app.jar extract

# ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
# Stage 4 — Final runtime image (minimal, non-root)
# ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Install curl for healthcheck, then clean up
RUN apk add --no-cache curl \
 && addgroup -S kubedeploy \
 && adduser  -S kubedeploy -G kubedeploy

# Copy layered JAR contents in dependency order
# (least-changed layers first = best Docker cache hit rate)
COPY --from=extract /app/dependencies/          ./
COPY --from=extract /app/spring-boot-loader/    ./
COPY --from=extract /app/snapshot-dependencies/ ./
COPY --from=extract /app/application/           ./

USER kubedeploy

EXPOSE 8080

# Docker-level healthcheck (separate from K8s probes)
HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

# Use the layered JAR launcher instead of the fat JAR
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "org.springframework.boot.loader.launch.JarLauncher"]
