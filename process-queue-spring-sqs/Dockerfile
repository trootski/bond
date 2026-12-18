FROM maven:3.9-amazoncorretto-17 AS build
WORKDIR /build
COPY pom.xml .
COPY process-queue-spring-sqs/pom.xml ./process-queue-spring-sqs/
COPY process-queue-spring-sqs/src ./process-queue-spring-sqs/src
RUN mvn -f process-queue-spring-sqs/pom.xml package -DskipTests -q

FROM amazoncorretto:17
WORKDIR /opt/app
COPY --from=build /build/process-queue-spring-sqs/target/app.jar /opt/app/app.jar
EXPOSE 3011
ENTRYPOINT ["java", "-jar", "-Dspring.profiles.active=docker", "/opt/app/app.jar"]
