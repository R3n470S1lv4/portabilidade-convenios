# T-08 Backend: processador em segundo plano

**Agente**: dev-java · **Depende de**: T-07 · **Entrega**: as operações são enviadas à Central e acompanhadas sozinhas, com repetição, sem duplicar e sobrevivendo a reinício.

## Contexto
Módulo `backend/`. Já existem: a porta `CentralConvenios`, com `registrar(pedido)` → `Aceito(protocolo) | Recusado(motivo) | Falha(tipo, detalhe)` e `consultar(protocolo)` → `Pendente(retryAfter?) | Confirmada | Rejeitada(motivo) | Falha(tipo, detalhe)` (T-04); as tabelas, as entidades JPA (`OperacaoEntity` com `@Version`) e a criação (T-06); o agregado com todas as transições (T-07). A linha da operação é a própria fila: está pronta quando `status = PENDENTE` e `proxima_execucao_em <= agora`.

## O que fazer
1. Agendador (`infra.processamento`) a cada 500 ms: busca as prontas (id e `versao`) e as distribui a um grupo fixo de 4 threads, para que uma chamada lenta não trave as outras. Parâmetros em `portabilidade.processador.*` e `portabilidade.acompanhamento.*` (os da `PoliticaAcompanhamento`). Desligável por `portabilidade.processador.habilitado` (falso nos testes).
2. Caso de uso, para uma operação:
   1. **Toma** a operação: em transação própria e curta, `@Modifying(clearAutomatically = true) @Query` com `update OperacaoEntity o set o.proximaExecucaoEm = :ate, o.versao = o.versao + 1 where o.id = :id and o.versao = :versao and o.status = :pendente and o.proximaExecucaoEm <= :agora` (`:ate` = agora + 30 s). O incremento é manual porque atualização em massa não aciona o `@Version`. Se alterou 0 linhas, outro já a pegou: encerra.
   2. Chama a Central **fora de transação**: sem protocolo, `registrar` com a **chave original**; com protocolo, `consultar`.
   3. Em uma transação: recarrega; se a `versao` não for **a da tomada** (a lida + 1), descarta; senão aplica a transição e grava estado, eventos novos e, na rejeição, apaga as reservas das parcelas. Conflito de `@Version` (`OptimisticLockingFailureException`, tratado **fora** da transação): descarta com log; a próxima rodada resolve.

   Gravação (JPA): o adaptador busca a entidade já carregada na mesma transação, copia nela os campos mutáveis e faz `flush` antes de incluir os eventos. Use `@Transactional(propagation = MANDATORY)` nele: carregar e salvar em transações diferentes anularia o `@Version`. A `versao` fica fora do agregado; a porta a entrega junto com o id. Passos 1 e 3 em bean separado do que chama a Central (chamada interna na mesma classe não abre transação).
3. Se o processo cair no meio, após 30 s a operação volta a ficar pronta; o reenvio com a mesma chave é inofensivo.
4. Erro inesperado em uma operação é registrado em log (id e tipo, sem dados sensíveis) e não derruba o agendador nem as outras.
5. Encerramento limpo das threads ao desligar.

Resultado → transição: `Aceito` → `registrarProtocolo`; `Pendente` → `registrarAindaPendente`; `Confirmada` → `confirmar`; `Rejeitada` e `Recusado` → `rejeitar`; `Falha` → `registrarFalha`.

## Critérios de aceite e testes previstos
Chame o caso de uso direto, com relógio controlado, Central substituída e H2 real:
- [ ] CA-04.1 a CA-04.4: pendente, confirmada (sem chamada extra), rejeitada (reservas liberadas e parcela reaproveitável em nova operação) e resposta tardia ignorada.
- [ ] CA-03.7: timeout no registro e reenvio com a mesma chave; um só protocolo.
- [ ] CA-06.2, CA-06.3 e RNF-03: falha temporária se recupera; esgotadas, PENDENTE com reservas mantidas.
- [ ] CA-05.3: cada falha na trilha com seu tipo.
- [ ] CA-04.6: operação gravada e retomada por um novo contexto sobre o mesmo banco; com protocolo, só consulta.
- [ ] Duas execuções simultâneas da mesma operação: uma só chamada à Central.
- [ ] Operação retomada por outro durante a chamada (`versao` mudou): resultado descartado, sem evento.
- [ ] Estado e evento são gravados juntos: erro no evento desfaz o estado.
- [ ] Nenhuma transação aberta durante a chamada à Central.
- [ ] Testes de corrida e de desfazer sem `@Transactional` nem `@DataJpaTest` (uma só transação esconderia o problema).

## Fora
Endpoints (T-09).

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-08.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
