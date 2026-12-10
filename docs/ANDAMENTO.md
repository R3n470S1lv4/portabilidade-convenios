# Andamento: portabilidade-convenios

Branch: `feature/t-06-criar-operacao` (uma branch e uma PR por tarefa, a partir da `main`; vale sobre a branch citada nas tarefas)

## Etapa atual
1. Requisitos: **feita e aprovada** (`docs/requisitos/requisitos.md`)
2. Arquitetura: **feita e aprovada** (`docs/arquitetura/arquitetura.md`), com Spring Data JPA
3. Implementação: **em andamento** (tarefas em `docs/arquitetura/tarefas/`)
   - Feitas e com merge: T-01 (PR #1), T-02 (PR #2), T-03 (PR #3), T-04 (PR #4), T-05 (PR #6)
   - Em revisão pelo usuário, na PR: T-06
   - Pendentes: T-07 (próxima) a T-14

## Decisões aprovadas
- DB-01: sem resposta da Central, a operação continua PENDENTE, com aviso claro ao usuário final e botão "tentar de novo"
- DB-02: conta de recebimento passa a valer na confirmação, registrada na plataforma, sem chamada extra à Central
- DB-03: autorização vale só para o convênio informado; o backend filtra os demais (evolução futura: filtro na própria Central)
- DB-04: sem login; uso local, dados fictícios e limitação declarada no README
- Persistência do backend: Spring Data JPA no lugar de JdbcClient, por ser o mais comum no mercado; H2 e Flyway continuam (ADR-03)
- Sem Lombok, nem para o log: continua o `LoggerFactory` (motivo no ADR-12)
- A Central não recusa parcela inexistente ou liquidada; quem checa é o backend, na T-06
- Id de parcela fora do formato: falha da Central (502), mesmo derrubando a agenda inteira
- Parcela pedida que vem repetida na agenda: falha da Central (502)
- `acompanhamento_desde` nasce igual a `criada_em`; tamanhos no banco: protocolo 255, motivo e detalhe 300, credora 100
- Erros 4xx sem código próprio (404, 405, 415): `REQUISICAO_INVALIDA`
- Valor da parcela: `ABERTA` exige maior que zero; liquidada com zero é aceita e não esconde as demais; negativo é sempre recusado (RN-09)

## Em aberto (não bloqueia)
- Prazo de entrega
- Node.js: necessário a partir da T-10

## Pontos de atenção para as próximas tarefas
- T-07: a operação ainda não muda de estado, e `OperacaoEntity` só sabe incluir
- T-08: definir um limite para a espera pedida pela Central (`Retry-After`). Ela é lida por `Pendente.espera()`, em que zero significa "não pediu"; a tarefa ainda cita `retryAfter`
- T-10: id com barra (`%2F`) na URL devolve 400 em HTML; validar o id na tela e não presumir JSON em todo erro

## Evoluções futuras (não implementar agora)
- Extrair `ChaveAssinatura` e `ChaveAssinaturaConfig`, hoje repetidas no `backend` e na `central-simulada`, para uma dependência usada pelos dois. Implica rever a regra de não compartilhar código entre os módulos (pedido do usuário na revisão da PR #1)

## Próximo passo
1. O usuário revisa a PR #7 (T-06) e faz o merge.
2. Antes da T-07, refatoração já autorizada, sem mudar o comportamento, em branch e PR próprias a partir da `main` atualizada. O `dev-java` aplica ao código existente duas regras do seu perfil: as 28 checagens `== null`/`!= null` e as 30 exceções genéricas de negócio, domínio ou integração. As 10 de falha técnica (ex.: SHA-256 indisponível, chave de configuração) ficam. Ex.: `CentralConveniosHttp` deve capturar `ParcelaInvalidaException`, não `IllegalArgumentException`.
3. Depois, quando o usuário pedir, a T-07 (`docs/arquitetura/tarefas/T-07-estados.md`).

Ao fim de cada uma: `revisor-codigo`, conferir os testes, apresentar e oferecer a PR.
