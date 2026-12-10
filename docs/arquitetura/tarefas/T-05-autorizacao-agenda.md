# T-05 Backend: autorização e agenda

**Agente**: dev-java · **Depende de**: T-04 · **Entrega**: API para registrar o opt-in e consultar só a agenda autorizada.

## Contexto
Módulo `backend/`, pacotes `dominio`, `aplicacao` (casos de uso e `porta`) e `infra` (`web`, `persistencia`, `central`). A porta `CentralConvenios` (T-04) já oferece `autorizar` e `consultarAgenda`, que lançam `FalhaCentralException(TipoFalha)`. Persistência com Spring Data JPA; só o Flyway altera o esquema (`ddl-auto=validate`, `open-in-view=false`, da T-01).

## Contrato
| Método e caminho | Sucesso | Erros |
|---|---|---|
| `POST /api/autorizacoes` `{beneficiarioId, convenioId}` | 201 (nova) ou 200 (já existia): `{autorizacaoId, beneficiarioId, convenioId, registradaEm}` | 400, 502-504 |
| `GET /api/beneficiarios/{beneficiarioId}/agenda` | 200 `{beneficiarioId, parcelas: [{parcelaId, convenioId, valor, dataDesconto, status, elegivel, motivoInelegibilidade}]}` | 400, 403, 502-504 |

Ids: remova espaços das pontas e exija `^[A-Za-z0-9_-]{1,50}$` (vão para a URL da Central). `valor`: número com 2 casas. `registradaEm`: ISO-8601 UTC.

**Erros**: `application/problem+json` com `status`, `title`, `detail` em português e `codigo`:
400 `VALIDACAO` (com `campos: [{campo, mensagem}]`), 403 `SEM_AUTORIZACAO` (orienta registrar o opt-in), 502 `CENTRAL_RESPOSTA_INESPERADA` (também para `RECUSA_TECNICA`), 503 `CENTRAL_INDISPONIVEL`, 504 `CENTRAL_TIMEOUT`, 500 `ERRO_INTERNO`. Nunca com detalhe técnico.

## Regras
- Par já autorizado localmente: devolve o existente, sem chamar a Central.
- Tabela `autorizacao` (`id` automático, `autorizacao_id`, `beneficiario_id`, `convenio_id`, `registrada_em`), com `UNIQUE (beneficiario_id, convenio_id)`. Dois registros simultâneos: quem perder a corrida devolve o existente (ver Persistência).
- Agenda: sem nenhuma autorização, 403 **sem chamar a Central**. Com alguma, descarta as parcelas de convênios não autorizados, sem avisar que existem. Ordene por data.
- **Elegibilidade** em `PoliticaElegibilidade` (domínio puro): status `ABERTA`, data posterior a hoje em `America/Sao_Paulo` (`Clock` injetado) e não reservada. Motivo, pela ordem: `STATUS_NAO_ABERTA`, `DATA_NAO_FUTURA`, `EM_OPERACAO`; nulo se elegível.
- Reservas: crie já a tabela `parcela_reservada` (`beneficiario_id`, `parcela_id`, `operacao_id` UUID; `id` automático e `UNIQUE (beneficiario_id, parcela_id)`) e a leitura dela; quem grava é a T-06.

## Persistência (JPA)
- O domínio não tem anotações JPA. Em `infra.persistencia`: entidades (`AutorizacaoEntity`, `ParcelaReservadaEntity`), repositórios Spring Data e adaptadores que implementam as portas e convertem entidade em domínio.
- Use `id` automático (`IDENTITY`), **não** chave composta: com id atribuído, `save()` vira `merge()` e sobrescreveria a linha de outro em vez de falhar.
- Corrida: grave com `saveAndFlush`. Ao violar o `UNIQUE`, a transação fica perdida: o caso de uso **não** é `@Transactional`, e o adaptador captura `DataIntegrityViolationException` fora da transação do repositório, relê e devolve o existente; se não houver, relança.
- Para o `validate` passar: `Instant` ↔ `TIMESTAMP(6) WITH TIME ZONE`; textos em `VARCHAR`; enums com `@Enumerated(STRING)` e `@JdbcTypeCode(SqlTypes.VARCHAR)`.
- Testes de corrida sem `@Transactional` nem `@DataJpaTest` (abrem uma transação por teste e escondem o problema); limpe as tabelas entre testes.

## Critérios de aceite e testes previstos
- [ ] CA-01.1 a CA-01.4: novo, repetido (um só registro, inclusive simultâneo), campo vazio ou só espaços (Central não chamada) e Central em falha (nada gravado).
- [ ] CA-02.1 a CA-02.7: elegível ou não, sem autorização, filtro por convênio, vazia, falha (nunca vira lista vazia), segundo convênio autorizado e só convênios não autorizados.
- [ ] Elegibilidade: teste unitário por motivo, com borda de "hoje" e virada do dia em Brasília.
- [ ] Autorização preservada ao reabrir o banco em arquivo (pasta temporária).
- [ ] Um teste por código de erro, sem detalhe interno.

## Fora
Operações (T-06 em diante). Telas.

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-05.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
