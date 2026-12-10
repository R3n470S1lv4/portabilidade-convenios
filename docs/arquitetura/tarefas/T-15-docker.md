# T-15 Docker Compose (opcional)

**Agente**: dev-java · **Depende de**: T-01 a T-14 · **Entrega**: `docker compose up --build` sobe tudo em http://127.0.0.1:5173.

## Contexto
ADR-13 em `docs/arquitetura/adr/ADRs.md`. Opção adicional: Maven e Node continuam como estão. **O Docker não está instalado nesta máquina**; não o instale. Nenhum código, `application.yml`, `pom.xml` ou `vite.config.ts` muda.

## O que fazer
1. **`docker/java.Dockerfile`**, um só para os dois módulos, com `ARG MODULO` (`backend` ou `central-simulada`):
   - compilação em `maven:3.9-eclipse-temurin-17`: copiar `pom.xml` da raiz e os dois módulos; `mvn -pl ${MODULO} -am package -Dmaven.test.skip=true`;
   - execução em `eclipse-temurin:17-jre`, usuário sem privilégios, `ENTRYPOINT` em lista (o Java recebe o sinal de parada). Criar `/dados` pertencente a esse usuário, senão o H2 não grava no volume.
2. **`docker/frontend.Dockerfile`**: compilação em `node:24-slim` (`npm ci`, `npm run build`); execução em `nginx:stable-alpine`, com `docker/nginx.conf` em `/etc/nginx/conf.d/default.conf`.
3. **`docker/nginx.conf`**, porta 80:
   - `server_name localhost 127.0.0.1`; um segundo `server`, `default_server`, responde 421 a qualquer outro `Host`;
   - `location /api/` repassa a `http://backend:8080`, sem mudar o caminho;
   - demais caminhos: `try_files $uri $uri/ /index.html` (recarregar o detalhe não pode dar 404).
4. **`docker-compose.yml`** na raiz, com `name: portabilidade-convenios` e contexto de build na raiz:

   | Serviço | Configuração |
   |---|---|
   | `central-simulada` | `SERVER_ADDRESS=0.0.0.0`, `TZ=America/Sao_Paulo`, chave |
   | `backend` | idem, mais `PORTABILIDADE_CENTRAL_URL=http://central-simulada:8081`, `PORTABILIDADE_DADOS=/dados`, volume nomeado em `/dados`, `stop_grace_period: 30s` (o encerramento leva até 10 s), `depends_on` a Central, `healthcheck` com `bash -c '</dev/tcp/127.0.0.1/8080'` |
   | `frontend` | `ports: "127.0.0.1:5173:80"`; `depends_on` o backend com `service_healthy` |

   - Chave: `CENTRAL_HMAC_SECRET: ${CENTRAL_HMAC_SECRET:?<mensagem que manda rodar scripts/gerar-chave.sh>}`. Nunca em `ARG`, `ENV` de imagem ou valor padrão.
   - Só o `frontend` tem `ports`. Sem `restart`: a Central reiniciada sozinha perderia os protocolos sem ninguém notar.
5. **`.dockerignore`** na raiz como lista do que entra: ignora `**`, libera só o necessário (`pom.xml`, `pom.xml` e `src` dos módulos, os arquivos de build do frontend e `docker/nginx.conf`) e, por último, volta a ignorar `**/.env*`. Nos Dockerfiles, `COPY` por nome, nunca `COPY . .`.
6. **`README.md`**: seção curta "Com Docker (opcional)" em "Como executar": pré-requisito (Docker com Compose v2), gerar a chave, subir, parar (`docker compose down`), zerar (`docker compose down -v`), portas e dados separados dos da execução com Maven. `down` mantém o banco mas apaga a memória da Central (apontar a limitação já descrita). Retire "contêineres" de "Com mais tempo", mantendo CI.

## Verificação
Sem Docker, **nesta máquina** (registre os resultados):
- `./mvnw package` e, no frontend, `npm ci && npm run build`.
- Rode os dois `.jar` com as variáveis do compose, mas com `SERVER_ADDRESS=127.0.0.2` (**nunca** `0.0.0.0` fora do contêiner), URL da Central correspondente e `PORTABILIDADE_DADOS` absoluto em pasta temporária. Uma operação `BENEF-CONFIRMA` por `curl` deve confirmar, e persistir após reiniciar o backend. Encerre só os processos que iniciou.
- Confira por leitura: portas, variáveis, caminhos copiados contra o `.dockerignore`. Se possível, confirme no registro público que as tags das imagens existem.

Só **com Docker**; deixe no relatório como lista de comandos e resultado esperado, marcada **"não verificado"**:
1. Com `.env`: `docker compose up --build` sobe e a tela abre; `BENEF-CONFIRMA` é confirmada; recarregar o detalhe funciona.
2. Sem `.env`: falha com a mensagem que ensina a criar a chave.
3. `docker compose ps`: só `127.0.0.1:5173` publicada.
4. `curl -H 'Host: outro.exemplo' http://127.0.0.1:5173/` responde 421.
5. `docker compose down` e `up`: os dados continuam; com `down -v`, somem.
6. Nenhuma imagem contém `.env` nem `dados/`.

Para validar o compose, use `docker compose config -q`. **Sem `-q` ele exibe a chave.**

## Critérios de aceite
- [ ] A verificação sem Docker passou; a com Docker está listada como não verificada, sem afirmar que funciona.
- [ ] Só o frontend publica porta, e em `127.0.0.1`.
- [ ] Nenhum segredo em arquivo, imagem ou argumento de build.
- [ ] Execução com Maven e Node inalterada; testes passam.
- [ ] README com a seção nova.

## Fora
PostgreSQL, CI, HTTPS, login, Actuator, publicar imagens, instalar o Docker.

## Regras comuns
- Branch `feature/docker`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-15.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- Nenhum segredo em código, log, erro ou commit. Não abra o `.env`.
- Se algo não funcionar como descrito, pare e escale em vez de mudar a arquitetura.
