# Stage 1: Build
FROM maven:3.9.8-eclipse-temurin-21 AS builder

## Set the working directory
WORKDIR /app

## Copy Maven project files
COPY pom.xml .
COPY src ./src

## Build 
RUN mvn clean package

## Stage 2: Runtime
FROM eclipse-temurin:21-jre-alpine

## Install bash
RUN apk add --no-cache bash

## Copy JAR file
COPY --from=builder /app/target/*.jar app.jar

## Wait for MariaDB to be ready before running backend (https://github.com/vishnubob/wait-for-it)
COPY wait-for-it.sh /wait-for-it.sh
RUN chmod +x /wait-for-it.sh

EXPOSE 8080

## Run the JAR file
ENTRYPOINT ["/wait-for-it.sh", "mariadb:3306", "--", "java", "-jar", "/app.jar"]
