# ---- Build stage ----
FROM eclipse-temurin:25-jdk-noble AS build
WORKDIR /app

# Copy Gradle files first (better caching)
COPY gradlew build.gradle settings.gradle ./
COPY gradle ./gradle

# Download dependencies
RUN ./gradlew dependencies --no-daemon

# Copy project source
COPY src /app/src

# Build the JAR
RUN ./gradlew bootJar -x test --no-daemon

# ---- Runtime stage ----
FROM eclipse-temurin:25-jre-noble
WORKDIR /app

# Copy jar from build stage
COPY --from=build /app/build/libs/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
