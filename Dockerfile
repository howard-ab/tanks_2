FROM maven:3.9.9-eclipse-temurin-11 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline
COPY src ./src
ARG APP_VERSION=1.0.0
RUN mvn -q -DskipTests package dependency:copy-dependencies -DincludeScope=runtime \
    && mkdir -p /app \
    && cp -r target/classes /app/classes \
    && cp -r target/dependency /app/dependency

FROM eclipse-temurin:11-jre
WORKDIR /app
ARG APP_VERSION=1.0.0
ENV APP_VERSION=${APP_VERSION}
ENV APP_ROLE=provider
COPY --from=build /app/classes ./classes
COPY --from=build /app/dependency ./dependency
COPY docker/entrypoint.sh ./entrypoint.sh
RUN chmod +x ./entrypoint.sh
ENTRYPOINT ["./entrypoint.sh"]
