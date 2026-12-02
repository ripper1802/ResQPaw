FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY pom.xml .
COPY src ./src
RUN mkdir -p data && mvn -B clean package

FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /workspace/target/resqpaw-0.0.1-SNAPSHOT.jar /app/app.jar
RUN mkdir -p /app/data

CMD ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
