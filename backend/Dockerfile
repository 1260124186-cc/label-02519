FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY kb-spi/pom.xml kb-spi/pom.xml
COPY kb-ai-default/pom.xml kb-ai-default/pom.xml
COPY kb-ai-openai/pom.xml kb-ai-openai/pom.xml
COPY kb-ai-ollama/pom.xml kb-ai-ollama/pom.xml
COPY kb-app/pom.xml kb-app/pom.xml
COPY kb-vector-qdrant/pom.xml kb-vector-qdrant/pom.xml
COPY kb-vector-milvus/pom.xml kb-vector-milvus/pom.xml
COPY kb-vector-pgvector/pom.xml kb-vector-pgvector/pom.xml
RUN mvn dependency:go-offline -B -pl kb-app -am
COPY kb-spi/src kb-spi/src
COPY kb-ai-default/src kb-ai-default/src
COPY kb-ai-openai/src kb-ai-openai/src
COPY kb-ai-ollama/src kb-ai-ollama/src
COPY kb-app/src kb-app/src
RUN mvn clean package -DskipTests -B -pl kb-app -am

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN apt-get update && apt-get install -y netcat-openbsd && rm -rf /var/lib/apt/lists/*
COPY --from=build /app/kb-app/target/*.jar app.jar
COPY wait-for-mysql.sh wait-for-mysql.sh
RUN chmod +x wait-for-mysql.sh
EXPOSE 8080
ENTRYPOINT ["./wait-for-mysql.sh"]
