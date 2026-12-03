FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace/document-service
ENV MAVEN_OPTS="-Xmx384m"
COPY document-service/pom.xml .
RUN --mount=type=cache,id=m2-repo,target=/root/.m2,sharing=locked \
    mvn -B -Daether.transport.http.reuseConnections=false -Daether.connector.connectTimeout=15000 -Daether.connector.requestTimeout=30000 dependency:go-offline
COPY document-service/src src
RUN --mount=type=cache,id=m2-repo,target=/root/.m2,sharing=locked \
    mvn -B -DskipTests -Daether.transport.http.reuseConnections=false -Daether.connector.connectTimeout=15000 -Daether.connector.requestTimeout=30000 package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /workspace/document-service/target/*.jar app.jar
RUN addgroup -g 10001 -S app && adduser -u 10001 -S app -G app && mkdir -p /var/lib/autoinspect/documents && chown -R app:app /var/lib/autoinspect/documents
USER app
EXPOSE 8085
HEALTHCHECK --interval=15s --timeout=3s --start-period=90s --retries=3 CMD wget -q -O /dev/null http://127.0.0.1:8085/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]

