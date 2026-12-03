# Etapa 1: Compilación y empaquetado con Maven y JDK 25
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

# Etapa 2: Imagen de ejecución ligera con JRE 25 (ajustada al plan gratuito de 512 MB en Render)
FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-Xmx384m", "-jar", "app.jar"]
