FROM eclipse-temurin:25-jre-alpine

WORKDIR /app

ARG JAR_FILE=scrapper/target/scrapper-0.0.1.jar

COPY ${JAR_FILE} app.jar

EXPOSE 8081
EXPOSE 9091

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
