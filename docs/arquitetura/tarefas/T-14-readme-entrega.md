# T-14 README, uso de IA e verificação final

**Agente**: dev-java · **Depende de**: T-01 a T-13 · **Entrega**: projeto verificado de ponta a ponta e documentado para o avaliador.

## Contexto
Desafio técnico fullstack (React + Java). O avaliador vai executar, ler e conduzir um code review, e **avalia como a IA foi usada**. Fontes para resumir, sem copiar: `docs/arquitetura/` (ADRs), `docs/requisitos/requisitos.md` (seções 7 e 8), `docs/implementacao/`, `CLAUDE.md` e `.claude/agents/`. Nesta tarefa é permitido ler esses documentos.

## O que fazer
1. **`README.md`** (objetivo):
   - o que é, com diagrama; pré-requisitos (Java 17, Node 24);
   - execução passo a passo: `scripts/gerar-chave.sh`, Central (8081), backend (8080), frontend (5173), com alternativa manual para Windows; testes; como zerar os dados (apagar a pasta `dados/`, reiniciando também a Central);
   - roteiro de demonstração com a tabela de beneficiários da Central simulada;
   - como a Central foi simulada e o contrato adaptado (assinatura no cabeçalho, `Idempotency-Key`);
   - decisões, bibliotecas com justificativa, trade-offs;
   - **limitações**: sem login, só uso local com dados fictícios; conta sem criptografia no H2 local; Central em memória;
   - o que faria com mais tempo: login e perfis, PostgreSQL, contêineres e CI, métricas, criptografia da conta, revogação do opt-in, paginação, agenda filtrada por convênio na própria Central (explicar a DB-03 e sua nota, requisitos, seção 8).
2. **`docs/uso-de-ia.md`**: o fluxo (requisitos, arquitetura, implementação por tarefa, com OK humano), papel de cada agente, prompts e restrições (aponte `CLAUDE.md` e `.claude/agents/`), specs, e exemplos **reais**, com arquivo ou commit, de resultados que orientaram a implementação. Não invente: o que não achar registrado, liste no relatório para o usuário completar.
3. **`docs/apresentacao.md`** (até 2 páginas): roteiro da demonstração, decisões com defesa e crítica, perguntas prováveis do code review com resposta curta.
4. **Verificação**: suíte completa (Java e frontend) e, com Central e backend no ar, uma passada por `BENEF-CONFIRMA`, `BENEF-REJEITA`, `BENEF-TIMEOUT` e `BENEF-INDISPONIVEL` (com nova tentativa) por `curl`, conferindo status e trilha; reinício do backend no meio de uma operação (CA-04.6). Encerre só os processos que iniciou.
5. **Revisão para tornar público**: procure segredos e dados pessoais em todo o histórico (`git log -p` filtrado, ou `gitleaks` se houver). Relate só tipo e local.

## Critérios de aceite
- [ ] Seguindo só o README, em clone limpo, as três aplicações sobem.
- [ ] Todos os itens de "Lista de entrega" da seção 7 dos requisitos atendidos, ou apontados como pendência do usuário (repositório público, link, prazo).
- [ ] Os 4 cenários e o reinício conferidos, com o resultado no relatório.
- [ ] Revisão de segredos relatada.

## Fora
Tornar o repositório público, push, PR. Correção de defeitos: relate-os para virar tarefa.

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-14.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
