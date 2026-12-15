FROM maven:3.9-eclipse-temurin-17-alpine AS builder

WORKDIR /build

COPY bot/pom.xml ./
RUN mvn --batch-mode --no-transfer-progress dependency:go-offline

COPY bot/src ./src
RUN mvn --batch-mode --no-transfer-progress package -DskipTests

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

RUN addgroup -S app && adduser -S app -G app

COPY --from=builder --chown=app:app /build/target/bot-*.jar app.jar

USER app

ENTRYPOINT ["java", "-jar", "app.jar"]
