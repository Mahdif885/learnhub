# ---- Build stage ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
# Download dependencies first so they are cached when only the sources change
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---- Runtime stage ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S learnhub && adduser -S learnhub -G learnhub
COPY --from=build /build/target/learnhub-backend-*.jar app.jar
USER learnhub
EXPOSE 8080
# French Bean Validation messages ("ne doit pas être vide"...)
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -Duser.language=fr -Duser.country=FR"
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
