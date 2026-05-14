FROM eclipse-temurin:17-jdk-jammy AS builder

WORKDIR /workspace

COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
COPY src ./src

RUN chmod +x ./gradlew
RUN ./gradlew --no-daemon clean bootJar

FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

RUN groupadd --system discpedia && useradd --system --gid discpedia discpedia

COPY --from=builder /workspace/build/libs/*.jar app.jar

USER discpedia

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
