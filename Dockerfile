# Stage 1 (builder): compila e empacota o WAR com Maven 3.9 e Eclipse Temurin JDK 25
FROM maven:3.9-eclipse-temurin-25 AS builder

# Define o diretório de trabalho dentro do container de build
WORKDIR /app

# Copia primeiro o pom.xml para aproveitar o cache de camadas das dependências Maven
COPY pom.xml .

# Baixa previamente todas as dependências declaradas no pom.xml em modo batch
RUN mvn dependency:go-offline -B

# Copia o código-fonte e recursos da aplicação
COPY src ./src

# Empacota o arquivo WAR executando testes unitários (testes E2E rodam via mvn verify)
RUN mvn package -B -DskipITs=true

# Stage 2 (runtime): imagem enxuta do Apache Tomcat 11 sobre JRE 25
FROM tomcat:11-jre25

# Remove aplicações de exemplo padrão do Tomcat para reduzir superfície de ataque
RUN rm -rf /usr/local/tomcat/webapps/*

# Copia o WAR empacotado mantendo o context path /feedreader-jsf
COPY --from=builder /app/target/feedreader-jsf.war /usr/local/tomcat/webapps/feedreader-jsf.war

# Documenta a porta HTTP padrão exposta pelo Apache Tomcat 11
EXPOSE 8080

# Comando padrão de inicialização do Apache Tomcat em primeiro plano
CMD ["catalina.sh", "run"]
