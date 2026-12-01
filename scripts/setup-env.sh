#!/usr/bin/env bash
# Script idempotente de preparação e validação do ambiente Linux para o projeto feedreader-jsf.
# Instala e valida JDK 25 (com fallback automático para Eclipse Temurin GA), Apache Maven e Kiri (runkiri.com).

# Ativa modo estrito: interrompe em erro, variável indefinida ou falha em pipeline
set -euo pipefail

# Flag de controle que, quando true, pula instalações e apenas valida o ambiente
SKIP_INSTALL=false

# Interpreta os argumentos passados na linha de comando
for arg in "$@"; do
  case "$arg" in
    --skip-install)
      SKIP_INSTALL=true
      ;;
    *)
      echo "Uso: $0 [--skip-install]" >&2
      exit 1
      ;;
  esac
done

# Detecta a arquitetura do processador e mapeia nomes compatíveis com Adoptium e Kiri
detect_arch() {
  local raw_arch
  raw_arch="$(uname -m)"
  case "$raw_arch" in
    x86_64|amd64)
      ADOPTIUM_ARCH="x64"
      KIRI_ARCH="x86_64"
      ;;
    aarch64|arm64)
      ADOPTIUM_ARCH="aarch64"
      KIRI_ARCH="arm64"
      ;;
    *)
      echo "Arquitetura não suportada: $raw_arch" >&2
      exit 1
      ;;
  esac
}

# Detecta o gerenciador de pacotes nativo da distribuição Linux
detect_pkg_manager() {
  if command -v apt-get >/dev/null 2>&1; then
    PKG_MANAGER="apt"
  elif command -v dnf >/dev/null 2>&1; then
    PKG_MANAGER="dnf"
  elif command -v yum >/dev/null 2>&1; then
    PKG_MANAGER="yum"
  elif command -v zypper >/dev/null 2>&1; then
    PKG_MANAGER="zypper"
  else
    PKG_MANAGER="unknown"
  fi
}

# Verifica se o comando java ativo já corresponde ao JDK 25
has_jdk_25() {
  if command -v java >/dev/null 2>&1; then
    java -version 2>&1 | grep -q 'version "25\.'
    return $?
  fi
  return 1
}

# Faz fallback instalando o tarball oficial GA do Eclipse Temurin JDK 25 em /opt/temurin-25
install_temurin_25_fallback() {
  echo "Instalando Eclipse Temurin JDK 25 via API Adoptium em /opt/temurin-25..."
  local url="https://api.adoptium.net/v3/binary/latest/25/ga/linux/${ADOPTIUM_ARCH}/jdk/hotspot/normal/eclipse"
  local tmp_tar="/tmp/temurin-25.tar.gz"

  # Baixa o tarball oficial e extrai no diretório /opt/temurin-25
  curl -fsSL "$url" -o "$tmp_tar"
  sudo rm -rf /opt/temurin-25
  sudo mkdir -p /opt/temurin-25
  sudo tar -xzf "$tmp_tar" -C /opt/temurin-25 --strip-components=1
  rm -f "$tmp_tar"

  # Registra JAVA_HOME e PATH globalmente para novas sessões shell
  sudo tee /etc/profile.d/temurin-25.sh >/dev/null <<'EOF'
export JAVA_HOME=/opt/temurin-25
export PATH="$JAVA_HOME/bin:$PATH"
EOF
  sudo chmod +x /etc/profile.d/temurin-25.sh
  export JAVA_HOME=/opt/temurin-25
  export PATH="$JAVA_HOME/bin:$PATH"
}

# Garante a instalação e validação do JDK 25
ensure_jdk_25() {
  echo "[1/3] Verificando JDK 25..."
  if has_jdk_25; then
    java -version
    return 0
  fi

  if [ "$SKIP_INSTALL" = true ]; then
    echo "JDK 25 não encontrado (modo --skip-install ativo)." >&2
    exit 1
  fi

  # Tenta instalar OpenJDK 25 via gerenciador nativo; recorre ao Temurin se o pacote não existir
  local installed=false
  case "$PKG_MANAGER" in
    apt)
      sudo apt-get update -y
      if sudo apt-get install -y openjdk-25-jdk; then
        installed=true
      fi
      ;;
    dnf)
      if sudo dnf install -y java-25-openjdk-devel; then
        installed=true
      fi
      ;;
    yum)
      if sudo yum install -y java-25-openjdk-devel; then
        installed=true
      fi
      ;;
    zypper)
      if sudo zypper --non-interactive install java-25-openjdk-devel; then
        installed=true
      fi
      ;;
  esac

  if [ "$installed" = false ] || ! has_jdk_25; then
    install_temurin_25_fallback
  fi

  java -version
}

# Garante a instalação e validação do Apache Maven
ensure_maven() {
  echo "[2/3] Verificando Apache Maven..."
  if command -v mvn >/dev/null 2>&1; then
    mvn -version
    return 0
  fi

  if [ "$SKIP_INSTALL" = true ]; then
    echo "Apache Maven (mvn) não encontrado (modo --skip-install ativo)." >&2
    exit 1
  fi

  # Instala Maven usando o gerenciador de pacotes detectado
  case "$PKG_MANAGER" in
    apt)
      sudo apt-get install -y maven
      ;;
    dnf)
      sudo dnf install -y maven
      ;;
    yum)
      sudo yum install -y maven
      ;;
    zypper)
      sudo zypper --non-interactive install maven
      ;;
    *)
      echo "Gerenciador de pacotes não suportado para instalar Maven automaticamente." >&2
      exit 1
      ;;
  esac

  mvn -version
}

# Garante a instalação e validação do Kiri (https://runkiri.com/)
ensure_kiri() {
  echo "[3/3] Verificando Kiri (https://runkiri.com/)..."
  if command -v docker >/dev/null 2>&1 && docker context ls 2>/dev/null | grep -q '\bkiri\b'; then
    docker context ls
    return 0
  fi

  if [ "$SKIP_INSTALL" = true ]; then
    echo "Kiri não encontrado nos contextos Docker (modo --skip-install ativo)." >&2
    exit 1
  fi

  # Consulta o manifesto oficial do Kiri para obter o link de pacote .deb ou .rpm
  local manifesto
  manifesto="$(curl -fsSL https://runkiri.com/downloads.js)"

  if [ "$PKG_MANAGER" = "apt" ]; then
    local deb_url
    deb_url="$(echo "$manifesto" | grep -Eo "https://[^\"'[:space:]]*linux-deb-${KIRI_ARCH}[^\"'[:space:]]*\.deb" | head -n 1)"
    if [ -z "$deb_url" ]; then
      echo "Link .deb do Kiri não encontrado para ${KIRI_ARCH}." >&2
      exit 1
    fi
    local tmp_deb="/tmp/kiri.deb"
    curl -fsSL "$deb_url" -o "$tmp_deb"
    sudo apt-get install -y "$tmp_deb"
    rm -f "$tmp_deb"
  elif [ "$PKG_MANAGER" = "dnf" ] || [ "$PKG_MANAGER" = "yum" ] || [ "$PKG_MANAGER" = "zypper" ]; then
    local rpm_url
    rpm_url="$(echo "$manifesto" | grep -Eo "https://[^\"'[:space:]]*linux-rpm-${KIRI_ARCH}[^\"'[:space:]]*\.rpm" | head -n 1)"
    if [ -z "$rpm_url" ]; then
      echo "Link .rpm do Kiri não encontrado para ${KIRI_ARCH}." >&2
      exit 1
    fi
    local tmp_rpm="/tmp/kiri.rpm"
    curl -fsSL "$rpm_url" -o "$tmp_rpm"
    if [ "$PKG_MANAGER" = "dnf" ]; then
      sudo dnf install -y "$tmp_rpm"
    elif [ "$PKG_MANAGER" = "yum" ]; then
      sudo yum install -y "$tmp_rpm"
    else
      sudo zypper --non-interactive install "$tmp_rpm"
    fi
    rm -f "$tmp_rpm"
  else
    echo "Gerenciador de pacotes não suportado para instalar Kiri automaticamente." >&2
    exit 1
  fi

  docker context ls
}

# Fluxo principal do script
detect_arch
detect_pkg_manager
ensure_jdk_25
ensure_maven
ensure_kiri

echo "Ambiente Linux pronto para compilar, testar e executar o feedreader-jsf com Kiri."
