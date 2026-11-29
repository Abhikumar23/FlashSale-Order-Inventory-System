# ---------- Stage 1: build the jar ----------
# Build context is the REPO ROOT (because every service needs the common-events module).
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
RUN mvn -q -B -pl notification-service -am package -DskipTests

# ---------- Stage 2: small runtime image ----------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S spring && adduser -S spring -G spring
COPY --from=build /app/notification-service/target/*.jar app.jar
USER spring
ENV TZ=UTC
ENV JAVA_OPTS="-Xms256m -Xmx512m"
EXPOSE 8083
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8083/actuator/health || exit 1
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
