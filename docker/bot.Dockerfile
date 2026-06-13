FROM eclipse-temurin:25-jre-alpine

WORKDIR /app

ARG JAR_FILE=bot/target/bot-0.0.1-exec.jar

COPY ${JAR_FILE} app.jar

EXPOSE 8080
EXPOSE 8011
EXPOSE 9090

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
