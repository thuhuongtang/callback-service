# ---- Build stage: full JDK + Gradle ----
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# Copy build files first so the dependency layer is cached
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
RUN ./gradlew --no-daemon dependencies > /dev/null 2>&1 || true

COPY src src
RUN ./gradlew --no-daemon bootJar -x test

# ---- Runtime stage: JRE only, non-root ----
FROM eclipse-temurin:25-jre-alpine

# upgrade OS packages in the runtime stage
RUN apk upgrade --no-cache

# create the non-root user and switch to it AFTER the upgrade
RUN addgroup -S app && adduser -S app -G app
USER app

WORKDIR /app
COPY --from=build /workspace/build/libs/app.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]