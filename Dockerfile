FROM maven:3.9.11-eclipse-temurin-21@sha256:6fdc855a6ed81d288ca7ca37ac6ff5e9308b612485c0801d70b25a858c83d237 AS build
WORKDIR /workspace
COPY pom.xml mvnw ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline
COPY src src
RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy@sha256:c49679030e6d840bd2ec87f6f0fe4bef44f788db4b80128c2b09f71563aa1a7f
RUN apt-get update && apt-get install -y --no-install-recommends curl ca-certificates && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 ecommerce && useradd --uid 10001 --gid 10001 --no-create-home ecommerce
WORKDIR /app
COPY --from=build --chown=10001:10001 /workspace/target/ecommerce-api-*.jar app.jar
COPY --chown=10001:10001 config/application.example.properties /app/config/application.properties
ENV PORT=3000 SPRING_CONFIG_LOCATION=file:/app/config/application.properties \
    SERVER_TOMCAT_THREADS_MAX=12 SERVER_TOMCAT_THREADS_MINSPARE=2 \
    SPRING_DATASOURCE_HIKARI_MAXIMUMPOOLSIZE=4 SPRING_DATASOURCE_HIKARI_MINIMUMIDLE=1 \
    SPRING_TASK_SCHEDULING_POOL_SIZE=1
USER 10001:10001
EXPOSE 3000
HEALTHCHECK --interval=30s --timeout=5s --start-period=180s --retries=3 CMD curl --fail --silent --show-error http://127.0.0.1:${PORT}/api/actuator/health/readiness || exit 1
ENTRYPOINT ["java","-Xms32m","-Xmx96m","-XX:+UseSerialGC","-XX:ActiveProcessorCount=1","-Xss512k","-XX:ReservedCodeCacheSize=32m","-XX:+ExitOnOutOfMemoryError","-jar","/app/app.jar"]
