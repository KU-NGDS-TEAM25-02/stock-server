FROM gradle:8.7-jdk17 AS builder

WORKDIR /build

COPY build.gradle settings.gradle gradlew ./
COPY gradle/ ./gradle/

RUN chmod +x ./gradlew

RUN ./gradlew dependencies --offline || ./gradlew dependencies

COPY src/ ./src/

RUN ./gradlew bootJar

FROM eclipse-temurin:17-jdk-jammy

WORKDIR /app

COPY --from=builder /build/build/libs/stock-server-0.0.1-SNAPSHOT.jar app.jar

COPY vertex-account-key.json /app/vertex-account-key.json

COPY gcs-account-key.json /app/gcs-account-key.json


ENTRYPOINT ["java", "-jar", "/app/app.jar"]
