# --Etapa de construccion
FROM maven:3.9.16-eclipse-temurin-21-alpine as builder
WORKDIR /app
COPY . .
RUN mvn clean package -DskipTests

# --Etapa de runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder  /app/target/*.jar product.jar
ENTRYPOINT ["java", "-jar", "product.jar"]

