FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /build

COPY services/core-api/pom.xml ./pom.xml
RUN mvn dependency:go-offline -B

COPY services/core-api/src ./src
RUN mvn package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /build/target/core-api-0.1.0-SNAPSHOT.jar /app/app.jar
COPY datasets /app/datasets
RUN chown -R appuser:appgroup /app

ENV DATASETS_DIR=/app/datasets
USER appuser

EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=5s --start-period=20s --retries=8 \
  CMD sh -c "wget -qO- http://127.0.0.1:${PORT:-8080}/v3/api-docs >/dev/null 2>&1 || exit 1"

ENTRYPOINT ["sh", "-c", "exec java -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
