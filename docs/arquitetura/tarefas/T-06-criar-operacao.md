# T-06 Backend: criar operação sem duplicar

**Agente**: dev-java · **Depende de**: T-05 · **Entrega**: `POST /api/operacoes` cria a operação PENDENTE, com primeiro evento, reserva das parcelas e idempotência. Ainda sem envio à Central.

## Contexto
Módulo `backend/` (`dominio`, `aplicacao`, `infra`), com Spring Data JPA; só o Flyway altera o esquema (`ddl-auto=validate`, `open-in-view=false`). Já existem: agenda filtrada por convênio autorizado, `PoliticaElegibilidade`, tabela e entidade `parcela_reservada` (`id` automático, `UNIQUE (beneficiario_id, parcela_id)`), `ContaRecebimento`, tratamento de erros `problem+json` (T-04 e T-05).

## Contrato
`POST /api/operacoes`, cabeçalho `Idempotency-Key: <UUID>` obrigatório:
```json
{"beneficiarioId":"BENEF-001","parcelaIds":["BENEF-001-P01"],"contaRecebimento":{"banco":"001","agencia":"0001","conta":"12345-6"}}
```
201 com `Location: /api/operacoes/{id}` (nova) ou 200 (repetida), com corpo:
```ts
type Operacao = {
  id: string; beneficiarioId: string; status: 'PENDENTE'|'CONFIRMADA'|'REJEITADA'; protocolo: string | null;
  motivoRejeicao: string | null; criadaEm: string; valorTotal: number;
  parcelas: { parcelaId: string; convenioId: string; valor: number; dataDesconto: string }[];
  contaRecebimento: { banco: string; agencia: string; contaMascarada: string; situacao: 'SOLICITADA'|'VIGENTE'|'NAO_APLICADA' };
  acompanhamento: { situacao: 'AUTOMATICO'|'NOVA_TENTATIVA'|'FALHA_INTEGRACAO'|'EM_ANALISE_PROLONGADA'|'ENCERRADO'; ultimaTentativaEm: string | null };
  eventos: { ocorridoEm: string; tipo: string; tipoFalha: string | null; statusAnterior: string | null; statusNovo: string | null; detalhe: string | null }[];
};
```
Máscara: `****` mais os 2 últimos caracteres (só `****` se a conta tiver até 2). Situação da conta: `SOLICITADA` se PENDENTE, `VIGENTE` se CONFIRMADA, `NAO_APLICADA` se REJEITADA.

| Erro | Quando |
|---|---|
| 400 `VALIDACAO` + `campos` | chave ausente ou não UUID; ids fora de `^[A-Za-z0-9_-]{1,50}$`; `parcelaIds` vazio ou repetido; banco, agência ou conta fora de `^[0-9Xx.-]{1,20}$` |
| 403 `SEM_AUTORIZACAO` | beneficiário sem nenhuma autorização |
| 409 `CHAVE_IDEMPOTENCIA_CONFLITO` | chave já usada com conteúdo diferente |
| 422 `PARCELA_INELEGIVEL` + `parcelas: [{parcelaId, motivo}]` | motivos da política, mais `NAO_ENCONTRADA` (fora da agenda **ou** de convênio não autorizado, sem distinguir) |
| 502-504 | falha ao consultar a agenda; nada é criado |

## Passos do caso de uso
1. Busca pela chave. Achou: compara a impressão do conteúdo; igual devolve a existente (sem chamar a Central), diferente 409.
2. Consulta a agenda na Central (fora de transação) e confere todas as parcelas. Valores, convênios e datas vêm **da agenda**, nunca da tela.
3. Em uma transação, grava nesta ordem: operação, parcelas, reservas (ordenadas por id, evita deadlock) e evento `OPERACAO_SOLICITADA` (status nulo → PENDENTE).
4. **Antes de devolver 422 por elegibilidade, ou ao receber violação de unicidade, busca de novo pela chave, em nova transação**: o reenvio simultâneo pode ter acabado de reservar as parcelas e deve receber a operação existente, não um erro. Se a chave não existir e a causa foi violação de unicidade, releia as reservas: as parcelas reservadas vão em 422 `EM_OPERACAO`; se nenhuma estiver, relance o erro (500).

Impressão do conteúdo: SHA-256 de uma forma canônica sem ambiguidade (ex.: JSON) de beneficiário, parcelas ordenadas, banco, agência e conta.

## Modelo e tabelas
Agregado `OperacaoPortabilidade`, com fábrica `solicitar(...)`: exige parcelas sem repetição e conta; nasce `PENDENTE`, `AUTOMATICO`, com próxima execução agora e **produz o evento**. Tem também uma forma de reconstrução a partir do banco, sem gerar eventos. Total = soma exata. Credora em `portabilidade.credor-cessionario` (padrão `CREDORA-DEMO`).

- `operacao`: `id` UUID PK, `chave_idempotencia` UNIQUE, `impressao_conteudo`, `beneficiario_id`, `credor_cessionario`, `banco`, `agencia`, `conta`, `status` (CHECK), `protocolo`, `motivo_rejeicao`, `conta_vigente_desde`, `situacao_acompanhamento` (CHECK), `falhas_consecutivas`, `consultas_pendentes`, `acompanhamento_desde`, `proxima_execucao_em`, `ultima_tentativa_em`, `criada_em`, `versao`.
- `operacao_parcela`: `operacao_id`, `parcela_id`, `convenio_id`, `valor DECIMAL(15,2)`, `data_desconto`.
- `evento_operacao`: `id` automático, `operacao_id`, `ocorrido_em`, `tipo`, `tipo_falha`, `status_anterior`, `status_novo`, `detalhe`. Só inclusão e leitura.

## Persistência (JPA)
Domínio sem anotações JPA e sem `versao`; entidades, repositórios e conversão em `infra.persistencia`.
- `OperacaoEntity`: UUID atribuído e `@Version Long versao`, **nulo até gravar** (é o que faz `save()` incluir, e não virar `merge()`). Parcelas em `@ElementCollection` (`operacao_parcela`), nunca alteradas depois. Sem `toString()` com a conta.
- `EventoOperacaoEntity`: `@Immutable`, `id` `IDENTITY`, `operacao_id` como coluna simples (sem associação nem cascata). `@Immutable` não impede exclusão: o repositório estende `Repository`, só com `save` e leitura.
- Transação do passo 3 em um bean próprio `@Transactional` (chamada interna na mesma classe não abre transação). `saveAndFlush` da operação **primeiro** (inclusões `IDENTITY` vão ao banco na hora e passariam à frente dela), depois reservas com `saveAndFlush` e o evento.
- Após violar `UNIQUE`, a transação está perdida: **não capture a exceção dentro dela**. Deixe-a sair do bean; o caso de uso, que não é `@Transactional`, a trata (passo 4). A porta expõe um erro próprio da aplicação no lugar de `DataIntegrityViolationException`.
- Para o `validate` passar: `Instant` ↔ `TIMESTAMP(6) WITH TIME ZONE`; textos em `VARCHAR` (inclusive o SHA-256); enums com `@Enumerated(STRING)` e `@JdbcTypeCode(SqlTypes.VARCHAR)`.
- Violações esperadas não podem levar dados ao log: silencie o logger de erros SQL do Hibernate.

## Critérios de aceite e testes previstos
- [ ] CA-03.1 (parte local): criada PENDENTE, com evento e conta mascarada.
- [ ] CA-03.2 e CA-03.3: entradas inválidas e parcela inelegível recusam tudo e não gravam nada.
- [ ] CA-03.4: mesma chave e conteúdo, em sequência e **em paralelo** (várias threads, H2 real): uma operação e o mesmo id para todos. Inclua o caso do passo 4.
- [ ] CA-03.5: mesma chave, conteúdo diferente: 409 e original intacta.
- [ ] CA-03.6: chaves diferentes e parcela em comum, em paralelo: só uma é criada.
- [ ] Testes de corrida e de desfazer sem `@Transactional` nem `@DataJpaTest` (uma só transação esconderia o problema).
- [ ] Reserva já existente nunca é sobrescrita: a segunda gravação falha.
- [ ] Erro ao gravar o evento desfaz tudo (RN-07). Log e erro não mostram a conta.

## Fora
Envio à Central (T-08), mudanças de estado (T-07), consultas e nova tentativa (T-09).

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-06.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
