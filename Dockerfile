# ---------- Build ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

COPY src src
RUN mvn -B package -DskipTests

# ---------- Run ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN useradd -r -u 1001 appuser
COPY --from=build --chown=appuser /app/target/quarkus-app/ ./
USER appuser

ENV PORT=80
EXPOSE 80

CMD ["sh", "-c", "java -XX:MaxRAMPercentage=75 -Dquarkus.http.host=0.0.0.0 -Dquarkus.http.port=${PORT} -jar quarkus-run.jar"]