# T-16 Docker como única forma de subir

**Agente**: dev-java · **Depende de**: T-15 · **Entrega**: `README.md` e `docs/apresentacao.md` ensinam a subir os serviços só com Docker.

## Contexto
ADR-03 e ADR-13 em `docs/arquitetura/adr/ADRs.md`; diagrama em `docs/arquitetura/arquitetura.md`, seção 1. **Só documentação**: nenhum código, configuração, script ou teste muda.

## O que fazer

### `README.md`
1. **Diagrama e aviso do topo**: mesmo desenho da arquitetura (Nginx repassa `/api`; só `127.0.0.1:5173` acessível). Sem "proxy do Vite".
2. **Como executar**, só com Docker:
   - Pré-requisitos: Git, Docker com Compose v2 (no Windows, Docker Desktop), internet na primeira vez e porta 5173 livre. Docker 28 ou mais novo é **recomendado**, com o alerta: nos anteriores, outra máquina da rede local poderia alcançar a porta, e não há login.
   - Passos: clonar; criar a chave (`./scripts/gerar-chave.sh` ou, no Windows, o bloco PowerShell atual ou o `.env.example`); `docker compose up --build`; abrir http://127.0.0.1:5173. Os comandos do Docker são iguais no Windows. Manter o aviso de que só o Linux foi testado.
   - Parar: `Ctrl+C` ou `docker compose down`, que mantêm o banco e apagam a memória da Central (manter o alerta e o link para as limitações).
   - Reiniciar só o backend, em outro terminal: `docker compose restart backend`.
   - Zerar os dados: `docker compose down -v` e subir de novo. Banco e Central recomeçam juntos.
   - Manter: todos os comandos precisam do `.env`.
   - Remover as seções "Com Docker (opcional)", "Testes" e "Zerar os dados" e os passos com Maven e Node.
3. **Roteiro**: em "Outros testes", apontar o comando de reiniciar o backend.
4. **H2** (tabelas de decisões e de bibliotecas): o motivo passa a ser "atende ao uso local; trocá-lo exigiria mexer em migrações e testes aprovados". Remover "nada a instalar" e "sem instalação".
5. **"Para desenvolver"**, última seção, com cerca de 8 linhas: Java 17 e Node 24 (24.15 ou mais novo); testes (`./mvnw test`; `cd frontend && npm ci && npm test`), que não exigem chave nem Docker; e os comandos para rodar cada aplicação ao programar (`./mvnw -pl central-simulada spring-boot:run`, `./mvnw -pl backend spring-boot:run`, `npm run dev` em `frontend/`), com a chave criada e o Compose parado, pois a porta 5173 é a mesma. Não apresentar como outra forma de usar.

### `docs/apresentacao.md`
1. **Preparação**: subir com `docker compose up --build` e, para zerar, `docker compose down -v` antes.
2. **Passo 6**: trocar `Ctrl+C` por `docker compose restart backend`, em outro terminal. Avisar que `Ctrl+C` para também a Central, que esquece os protocolos, e que a tela pode mostrar erro por alguns segundos até o backend voltar.
3. **H2** (tabela e "Por que H2 e JPA?"): mesmo motivo do README. Manter a crítica da queda de energia e a frase sobre trocar de banco.

## Verificação
Os dados do volume do Compose podem ser do usuário: **nunca rode `down -v`** no projeto dele. Use outro nome em todos os comandos, `docker compose -p portabilidade-t16 ...`. Se a porta 5173 estiver ocupada, não encerre o que a ocupa: registre e escale. Não abra o `.env`; use `docker compose config` só com `-q`.

1. Seguir o README no Linux: sobe e a tela abre; `down` e `up` mantêm uma autorização registrada; `down -v` e `up` a apagam.
2. Seguir o passo 6 da apresentação: depois do `restart backend`, a operação de `BENEF-LENTO` tem o mesmo protocolo e segue `PENDENTE`.
3. Os links e âncoras dos dois documentos funcionam.
4. Remover só o que criou: `docker compose -p portabilidade-t16 down -v`.

## Critérios de aceite
- [ ] Fora de "Para desenvolver", o README não manda usar Maven nem Node para subir, e nenhum trecho chama o Docker de opcional.
- [ ] O leitor de Windows consegue criar a chave e subir sem o script `.sh`.
- [ ] Docker 28 aparece como recomendado, com o alerta de segurança.
- [ ] Nenhum trecho justifica o H2 por não precisar instalar; as demais limitações do README continuam.
- [ ] A apresentação não manda usar `Ctrl+C` para reiniciar o backend.
- [ ] `git diff --stat` mostra só `README.md`, `docs/apresentacao.md` e `docs/implementacao/T-16.md`.

## Fora
Código, configurações, testes, `docker-compose.yml`, T-15 e seu relatório, `.claude/`, DEF-02, PostgreSQL.

## Regras comuns
- Branch `feature/docker`; sem push nem PR. Commits pequenos; relatório curto em `docs/implementacao/T-16.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- Nenhum segredo em documento, log ou commit. Não abra o `.env`.
- Se algo não funcionar como descrito, pare e escale em vez de mudar a arquitetura.
