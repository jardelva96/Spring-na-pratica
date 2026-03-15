#!/bin/bash
# =============================================================================
#  setup-check.sh — Verifica se todos os pré-requisitos estão instalados
#  Uso: bash scripts/setup-check.sh
# =============================================================================

GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

ok()   { echo -e "${GREEN}  ✅  $1${NC}"; }
fail() { echo -e "${RED}  ❌  $1${NC}"; FAILED=true; }
warn() { echo -e "${YELLOW}  ⚠️   $1${NC}"; }

FAILED=false

echo ""
echo "========================================"
echo "  Spring Boot na Prática — Setup Check"
echo "========================================"
echo ""

# ── JAVA ──────────────────────────────────────────────────────────────────────
echo "Verificando Java..."
if command -v java &> /dev/null; then
    JAVA_VER=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d'.' -f1)
    if [ "$JAVA_VER" -ge 21 ] 2>/dev/null; then
        ok "Java $JAVA_VER instalado"
    else
        fail "Java $JAVA_VER encontrado, mas precisa ser 21+"
    fi
else
    fail "Java não encontrado. Instale em: https://adoptium.net"
fi

# ── DOCKER ────────────────────────────────────────────────────────────────────
echo "Verificando Docker..."
if command -v docker &> /dev/null; then
    DOCKER_VER=$(docker --version | grep -oP '\d+\.\d+')
    ok "Docker $DOCKER_VER instalado"
else
    fail "Docker não encontrado. Instale em: https://docker.com/products/docker-desktop"
fi

# ── DOCKER COMPOSE ────────────────────────────────────────────────────────────
echo "Verificando Docker Compose..."
if docker compose version &> /dev/null; then
    ok "Docker Compose instalado"
elif command -v docker-compose &> /dev/null; then
    warn "docker-compose (v1) encontrado. Recomendamos 'docker compose' (v2)"
else
    fail "Docker Compose não encontrado"
fi

# ── DOCKER RODANDO ────────────────────────────────────────────────────────────
echo "Verificando se Docker está em execução..."
if docker info &> /dev/null; then
    ok "Docker está rodando"
else
    fail "Docker não está rodando. Abra o Docker Desktop e tente novamente."
fi

# ── MAVEN WRAPPER ─────────────────────────────────────────────────────────────
echo "Verificando Maven Wrapper..."
if [ -f "./mvnw" ]; then
    ok "mvnw encontrado"
    chmod +x ./mvnw 2>/dev/null
else
    fail "mvnw não encontrado — você está na raiz do projeto?"
fi

# ── PORTA 5432 ────────────────────────────────────────────────────────────────
echo "Verificando porta 5432 (PostgreSQL)..."
if lsof -i :5432 &> /dev/null 2>&1; then
    warn "Porta 5432 já está em uso. Pode conflitar com o container do Docker."
    warn "Se for o PostgreSQL local, pare-o antes de usar o Docker."
else
    ok "Porta 5432 disponível"
fi

# ── PORTA 8080 ────────────────────────────────────────────────────────────────
echo "Verificando porta 8080 (Spring Boot)..."
if lsof -i :8080 &> /dev/null 2>&1; then
    warn "Porta 8080 já está em uso. A aplicação pode não conseguir iniciar."
else
    ok "Porta 8080 disponível"
fi

# ── RESULTADO FINAL ───────────────────────────────────────────────────────────
echo ""
echo "========================================"
if [ "$FAILED" = true ]; then
    echo -e "${RED}  ❌  Setup incompleto — corrija os erros acima${NC}"
    echo ""
    echo "  Consulte o Capítulo 2 da apostila para instruções de instalação."
    exit 1
else
    echo -e "${GREEN}  ✅  Tudo pronto! Você pode começar.${NC}"
    echo ""
    echo "  Próximo passo:"
    echo "    docker compose up -d"
    echo "    ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev"
fi
echo "========================================"
echo ""
