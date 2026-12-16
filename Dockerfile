# Estágio 1: Build da aplicação com Maven e JDK 25
FROM maven:3.9-eclipse-temurin-25 AS builder
WORKDIR /app

# Copia apenas o pom.xml primeiro para aproveitar o cache de dependências
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copia o código-fonte e gera o JAR
COPY src ./src
RUN mvn clean package -DskipTests -B

# Estágio 2: Imagem final leve apenas com o JRE 25
#FROM eclipse-temurin:25-jre
FROM eclipse-temurin:25-jdk
WORKDIR /app

# Cria diretório para armazenar heap dumps em caso de OOM
RUN mkdir -p /app/dumps

# Copia o JAR gerado no estágio anterior
COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8080

# Utiliza JAVA_TOOL_OPTIONS para permitir injeção dinâmica de flags da JVM via docker-compose
ENTRYPOINT ["java", "-jar", "app.jar"]