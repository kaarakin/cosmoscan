FROM maven:3.9.6-eclipse-temurin-17 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn package -DskipTests -q

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN apk add --no-cache curl fontconfig ttf-dejavu
COPY --from=builder /app/target/*.jar app.jar
RUN mkdir -p /app/uploads /app/reports
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
