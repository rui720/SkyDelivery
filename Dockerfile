FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

COPY rear-end/sky-take-out/sky-server/target/sky-server-*.jar app.jar

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=prod

ENTRYPOINT ["java", "-jar", "app.jar"]