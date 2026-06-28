FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace

# Copy all POMs so Maven can resolve the full reactor
COPY pom.xml ./pom.xml
COPY auth-service/pom.xml ./auth-service/pom.xml
COPY expense-service/pom.xml ./expense-service/pom.xml
COPY expense-ai-service/pom.xml ./expense-ai-service/pom.xml

# Download dependencies (cached as long as no POM changes)
RUN --mount=type=cache,target=/root/.m2 \
    mvn -f pom.xml dependency:go-offline -pl expense-service -am -q

# Copy only this service's source
COPY expense-service/src ./expense-service/src

RUN --mount=type=cache,target=/root/.m2 \
    mvn -f pom.xml package -DskipTests -pl expense-service -am

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
USER app
COPY --from=build /workspace/expense-service/target/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
