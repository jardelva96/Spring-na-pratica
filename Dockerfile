# ─────────────────────────────────────────────────────────────────────────────
#  DOCKERFILE — Multi-stage build
#
#  O multi-stage build usa dois estágios:
#    1. "build"   → tem Maven + JDK completo para compilar o projeto
#    2. "runtime" → tem apenas o JRE para executar o JAR gerado
#
#  Resultado: imagem final muito menor (~200MB vs ~600MB com JDK)
#  e mais segura (sem ferramentas de build expostas)
# ─────────────────────────────────────────────────────────────────────────────

# ── ESTÁGIO 1: BUILD ──────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS build
# eclipse-temurin = distribuição OpenJDK mantida pela Adoptium (antiga AdoptOpenJDK)
# 21-jdk-alpine   = Java 21, JDK completo, baseado no Alpine Linux (imagem leve)
# AS build        = nomeia este estágio para referenciar depois

WORKDIR /app
# Define /app como diretório de trabalho dentro do container
# Todos os COPY e RUN seguintes usam este diretório como base

# ── OTIMIZAÇÃO DE CACHE DO DOCKER ─────────────────────────────────────────────
# Copia o Maven Wrapper e o pom.xml ANTES do código fonte.
# O Docker cria uma camada (layer) para cada instrução RUN/COPY.
# Se o pom.xml não mudar, o Docker reutiliza a camada cacheada de dependências
# em builds subsequentes — economiza MUITO tempo!
COPY mvnw pom.xml ./
COPY .mvn .mvn

# Dá permissão de execução ao Maven Wrapper
RUN chmod +x ./mvnw

# Baixa todas as dependências declaradas no pom.xml
# Esta camada só é recriada quando o pom.xml mudar
RUN ./mvnw dependency:resolve --no-transfer-progress -q

# Agora copia o código fonte (muda com frequência)
COPY src ./src

# Compila e gera o JAR executável
# -DskipTests: pula os testes no build da imagem (rodam na CI/CD)
# --no-transfer-progress: remove o progresso do download (logs mais limpos)
RUN ./mvnw package -DskipTests --no-transfer-progress -q

# ── ESTÁGIO 2: RUNTIME ────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
# 21-jre-alpine = apenas o JRE (Java Runtime Environment)
# Não tem javac, Maven, nem ferramentas de desenvolvimento
# Resultado: imagem final muito menor e com menor superfície de ataque

WORKDIR /app

# Copia APENAS o JAR gerado no estágio anterior
# O Maven gera o JAR em target/ com o nome {artifactId}-{version}.jar
# O wildcard *.jar evita precisar hardcodar o nome exato
COPY --from=build /app/target/*.jar app.jar

# ── SEGURANÇA: USUÁRIO NÃO-ROOT ───────────────────────────────────────────────
# Por padrão, containers rodam como root — uma prática insegura.
# Criamos um usuário/grupo dedicado para a aplicação.
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Dá permissão de leitura ao JAR para o novo usuário
RUN chown appuser:appgroup app.jar

# Muda para o usuário não-root
USER appuser

# ── CONFIGURAÇÃO DO CONTAINER ─────────────────────────────────────────────────
# Documenta que a aplicação usa a porta 8080
# (não publica a porta — isso é feito no docker-compose ou docker run -p)
EXPOSE 8080

# Configura o JVM para containers:
# -XX:+UseContainerSupport         → detecta limites de CPU/memória do container
# -XX:MaxRAMPercentage=75.0        → usa até 75% da RAM disponível para o heap
# -Djava.security.egd=...          → acelera geração de números aleatórios
# -jar app.jar                     → executa o JAR
ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]
