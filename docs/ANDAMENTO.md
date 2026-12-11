# Andamento: portabilidade-convenios

Branch: `docs/andamento-publicacao` (uma branch e uma PR por tarefa, a partir da `main`; vale sobre a branch citada nas tarefas)

## Etapa atual
1. Requisitos: **feita e aprovada** (`docs/requisitos/requisitos.md`)
2. Arquitetura: **feita e aprovada** (`docs/arquitetura/arquitetura.md`), com Spring Data JPA
3. Implementação: **concluída** (tarefas em `docs/arquitetura/tarefas/`)
   - Feitas e com merge: T-01 (PR #1), T-02 (PR #2), T-03 (PR #3), T-04 (PR #4), T-05 (PR #6), T-06 (PR #7), refatoração de nulos e exceções (PR #8), T-07 (PR #9), T-08 (PR #10), T-09 (PR #11), T-10 (PR #12), T-11 (PR #13), T-12 (PR #14), T-13 (PR #15), T-14 (PR #16); backend e frontend estão completos
   - Todas as tarefas têm merge, e também as PRs #17 (`docs/uso-de-ia.md`) e #18 (perfil do revisor)
6. Publicação: **feita em 11/12/2026**; o repositório é público, com o `git clone` sem login conferido. Antes, a PR #23 corrigiu a atuação do QA no `docs/uso-de-ia.md` e destacou a participação humana
4. Testes funcionais (demanda inteira): **executados em 10/12/2026**, **aprovado** após o reteste: os 70 cenários passaram. Relatório em `docs/testes/2026-12-10-demanda-inteira.html`
   - Ciclo QA → dev: 0 rodadas, 0 defeitos `Crítica`. DEF-01 (Baixa) corrigido, revisado e retestado; nenhum defeito aberto
5. Docker Compose, agora a única forma de subir os serviços: **concluído**, com merge (PR #21); tarefas T-15 e T-16, ADR-13
   - QA via Docker: **aprovado** após o reteste, 90 de 90 cenários (`docs/testes/2026-12-10-docker.html`); 0 rodadas, 0 defeitos `Crítica`; DEF-02 (Baixa) corrigido, nenhum defeito aberto

## Decisões aprovadas
- Docker Compose é a única forma de subir os serviços (antes, era opção adicional); o README mantém no fim uma seção curta "Para desenvolver", com Maven e Node; Docker 28 ou mais novo é recomendado, não exigido; o H2 fica, em volume
- DB-01: sem resposta da Central, a operação continua PENDENTE, com aviso claro ao usuário final e botão "tentar de novo"
- DB-02: conta de recebimento passa a valer na confirmação, registrada na plataforma, sem chamada extra à Central
- DB-03: autorização vale só para o convênio informado; o backend filtra os demais (evolução futura: filtro na própria Central)
- DB-04: sem login; uso local, dados fictícios e limitação declarada no README
- Persistência do backend: Spring Data JPA no lugar de JdbcClient, por ser o mais comum no mercado; H2 e Flyway continuam (ADR-03)
- Resposta tardia com o acompanhamento parado: pendente ou falha não o reativa; protocolo reativa
- Recusa técnica na 5ª falha também gera `TENTATIVAS_ESGOTADAS`
- Plataforma fora do ar por mais de 5 min: ao voltar, consulta uma vez e, se pendente, pausa
- Protocolo da Central acima de 255 caracteres: `RESPOSTA_INESPERADA` na leitura
- Exceções dedicadas ao negócio, uma por conceito; as genéricas ficam só para falha técnica (ex.: SHA-256 indisponível, configuração inválida)
- Sem Lombok, nem para o log: continua o `LoggerFactory` (motivo no ADR-12)
- A Central não recusa parcela inexistente ou liquidada; quem checa é o backend, na T-06
- Id de parcela fora do formato: falha da Central (502), mesmo derrubando a agenda inteira
- Parcela pedida que vem repetida na agenda: falha da Central (502)
- `acompanhamento_desde` nasce igual a `criada_em`; tamanhos no banco: protocolo 255, motivo e detalhe 300, credora 100
- Erros 4xx sem código próprio (404, 405, 415): `REQUISICAO_INVALIDA`
- Valor da parcela: `ABERTA` exige maior que zero; liquidada com zero é aceita e não esconde as demais; negativo é sempre recusado (RN-09)
- Espera pedida pela Central (`Retry-After`): no máximo 1 minuto
- Banco H2 com `WRITE_DELAY=0`: a morte do processo não perde operação confirmada; queda de energia segue como limitação declarada
- Erro inesperado nosso em uma operação: repete a cada 30 s, sem limite, por ora
- Novo agente `qa-funcional`: testa cada tarefa testável liberada, ou a pedido. Defeito `Crítica` vai ao dev sem OK, em até 3 rodadas; o resto o usuário decide (regras no `CLAUDE.md`).
- A trilha pode mostrar o código HTTP da falha (ex.: "HTTP 503"), mas não nome de classe Java (CA-06.6)

## Em aberto (não bloqueia)
- Prazo de entrega
- PDF do desafio em `docs/`, fora do Git: o usuário decide se entra
- Node.js 24.24.0 está instalado via nvm, fora do PATH: `export PATH="$HOME/.nvm/versions/node/v24.24.0/bin:$PATH"`

## Pontos de atenção
- O `fetch` não tem tempo limite: se o backend aceitar a conexão e não responder, a tela espera (na T-13, "Tentando..." fica até recarregar)

## Evoluções futuras (não implementar agora)
- Extrair `ChaveAssinatura` e `ChaveAssinaturaConfig`, hoje repetidas no `backend` e na `central-simulada`, para uma dependência usada pelos dois. Implica rever a regra de não compartilhar código entre os módulos (pedido do usuário na revisão da PR #1)

## Próximo passo
Enviar o link do repositório (https://github.com/R3n470S1lv4/portabilidade-convenios), o que cabe ao usuário. A busca por segredos em todo o histórico foi refeita em 11/12/2026, até a PR #23, antes de publicar, e nada foi encontrado.
