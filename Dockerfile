FROM eclipse-temurin:17-jre

WORKDIR /app

COPY target/CloudStorageFiles-0.0.1-SNAPSHOT.jar app.jar

RUN mkdir -p /app/cloud-storage-data && chown 1000:1000 /app/cloud-storage-data

EXPOSE 5050

USER 1000

ENTRYPOINT ["java", "-jar", "app.jar"]
