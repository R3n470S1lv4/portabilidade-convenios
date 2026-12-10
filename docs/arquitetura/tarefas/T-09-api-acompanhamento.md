# T-09 Backend: consulta e nova tentativa

**Agente**: dev-java · **Depende de**: T-08 · **Entrega**: API do painel, do detalhe com trilha e do botão "Tentar de novo". Fecha o backend.

## Contexto
Módulo `backend/`, com Spring Data JPA (`open-in-view=false`; `OperacaoEntity` com `@Version` e parcelas em `@ElementCollection`). O `POST /api/operacoes` (T-06) já devolve o tipo `Operacao` completo: reutilize-o. Agregado com `tentarNovamente()` (T-07) e processador em segundo plano (T-08). Erros em `problem+json` com `codigo`.

## Contrato
| Método e caminho | Sucesso | Erros |
|---|---|---|
| `GET /api/operacoes` | 200 `{operacoes: [{id, beneficiarioId, quantidadeParcelas, valorTotal, status, situacaoAcompanhamento, criadaEm}]}`, mais recente primeiro | |
| `GET /api/operacoes/{id}` | 200 `Operacao`, eventos em ordem cronológica (desempate pela ordem de gravação) | 404 `OPERACAO_NAO_ENCONTRADA` (também para id malformado) |
| `POST /api/operacoes/{id}/tentativas` | 202 `Operacao` | 404; 409 `OPERACAO_FINALIZADA` |

- A nova tentativa **só marca** a operação (`NOVA_TENTATIVA`, pronta agora); quem chama a Central é o processador. Se já estiver em `AUTOMATICO` ou `NOVA_TENTATIVA`, responde 202 sem efeito.
- Exija `Content-Type: application/json` (corpo `{}`): sem login, isso impede que outro site dispare a ação por um formulário. Não habilite CORS.
- Carregar, marcar e salvar na mesma transação. Cliques simultâneos: o perdedor recebe `OptimisticLockingFailureException`; trate **fora** da transação, recarregando e reaplicando em uma nova (até 3 vezes), o que resulta em 202 sem efeito.
- O painel usa uma consulta agregada (JPQL com projeção em DTO: contagem e soma das parcelas), sem uma busca por operação.
- Leituras em `@Transactional(readOnly = true)`, com a conversão para DTO dentro dela (as parcelas são carregadas sob demanda).
- Não existe endpoint para alterar ou apagar eventos.

## Critérios de aceite e testes previstos
- [ ] CA-05.1, CA-05.2, CA-05.4 e CA-05.5: trilha em ordem, preservada, sem conta completa, e painel vazio.
- [ ] CA-04.7: situação da conta em cada status.
- [ ] CA-06.4: nova tentativa sem protocolo reenvia com a mesma chave; com protocolo, consulta.
- [ ] CA-06.7: a situação persiste após reabrir o banco.
- [ ] CA-06.8 (sem `@Transactional` no teste): dois cliques simultâneos geram uma só tentativa e um só evento.
- [ ] 404, 409 e tipo de conteúdo errado (415).
- [ ] Teste de ponta a ponta do backend com Central substituída: autorizar, agenda, criar, processar, confirmar, consultar.

## Fora
Filtros, paginação, telas.

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-09.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
