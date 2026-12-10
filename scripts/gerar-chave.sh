#!/usr/bin/env bash
# Cria o .env na raiz do projeto com uma chave aleatória, sem exibi-la nem sobrescrever um existente.
set -euo pipefail

arquivo="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)/.env"

if [[ -e "$arquivo" || -L "$arquivo" ]]; then
    echo "O arquivo .env já existe e foi mantido. Nada foi alterado."
    exit 0
fi

chave="$(openssl rand -hex 32)"
umask 077
set -o noclobber
printf 'CENTRAL_HMAC_SECRET=%s\n' "$chave" > "$arquivo"
echo "Arquivo .env criado com uma chave nova (o valor não é exibido)."
