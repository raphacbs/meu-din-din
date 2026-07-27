# Etapa 1: Build (Usa o Maven para compilar o .jar)
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Etapa 2: Produção (Apenas a JRE para rodar o app)
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
# A variável JAVA_TOOL_OPTIONS que configuramos no Kubernetes será lida automaticamente aqui
ENTRYPOINT ["java", "-jar", "app.jar"]