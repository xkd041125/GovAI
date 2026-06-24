FROM openjdk:17-jdk-slim

WORKDIR /app

COPY target/govai-backend-1.0.0.jar app.jar

EXPOSE 8080

ENV TZ=Asia/Shanghai
ENV SPRING_PROFILES_ACTIVE=dev

ENTRYPOINT ["java", "-jar", "app.jar"]
