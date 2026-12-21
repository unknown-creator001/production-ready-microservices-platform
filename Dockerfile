# Build first with mvn verify. Package identical artifacts into each image.
FROM eclipse-temurin:17-jre
ARG MODULE
WORKDIR /app
COPY --chown=10001:10001 ${MODULE}/target/${MODULE}-0.0.1-SNAPSHOT.jar /app/app.jar
# Numeric non-root identity; no world-writable application code.
USER 10001:10001
ENTRYPOINT ["java","-jar","/app/app.jar"]
