FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /workspace/target/*.jar app.jar
RUN addgroup -g 10001 -S app && adduser -u 10001 -S app -G app && mkdir -p /app/data && chown -R app:app /app
USER app
EXPOSE 8082
VOLUME ["/app/data"]
HEALTHCHECK --interval=15s --timeout=3s --start-period=90s --retries=3 CMD wget -q -O /dev/null http://127.0.0.1:8082/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
