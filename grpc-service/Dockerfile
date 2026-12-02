FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /workspace/target/*.jar app.jar
RUN addgroup -g 10001 -S app && adduser -u 10001 -S app -G app
USER app
EXPOSE 9090
ENTRYPOINT ["java", "-jar", "app.jar"]
