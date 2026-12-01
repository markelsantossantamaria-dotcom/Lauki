FROM maven:3.9-eclipse-temurin-21-alpine AS build

WORKDIR /app

COPY pom.xml .
RUN mvn -B -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests clean package

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN addgroup -S lauki && adduser -S lauki -G lauki

COPY --from=build /app/target/*.jar /app/app.jar
RUN chown lauki:lauki /app/app.jar

USER lauki

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
