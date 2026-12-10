# T-07 Backend: estados da operação

**Agente**: dev-java · **Depende de**: T-06 · **Entrega**: todas as regras de mudança de estado no domínio, testadas sem Spring, banco ou rede.

## Contexto
`OperacaoPortabilidade` (pacote `br.com.portabilidade.dominio.operacao`, Java puro) já nasce PENDENTE. São duas dimensões: `status` (decisão da Central: PENDENTE, CONFIRMADA, REJEITADA) e `situacaoAcompanhamento` (nosso processamento). Falha nossa **nunca** muda o `status`.

## Configuração: `PoliticaAcompanhamento` (valor imutável)
5 tentativas; espera entre falhas 1 s, dobrando (1, 2, 4, 8); espera de pendente 2 s, dobrando até 30 s; limite de 5 min.

## Comportamento
Todos recebem o instante atual. Em operação CONFIRMADA ou REJEITADA, os métodos de resposta da Central **não fazem nada** (CA-04.4).

| Método | Efeito |
|---|---|
| `registrarProtocolo(p)` | Guarda o protocolo; zera contadores; `AUTOMATICO`; acompanhamento começa agora; próxima execução em 2 s. Evento `PROTOCOLO_RECEBIDO` (detalhe: protocolo). Ignorado se já houver protocolo |
| `registrarAindaPendente(retryAfter?)` | Zera falhas. Se `NOVA_TENTATIVA`: volta a `AUTOMATICO` e o acompanhamento recomeça agora. Se já passaram 5 min: `EM_ANALISE_PROLONGADA`, sem próxima execução, evento `ACOMPANHAMENTO_PAUSADO`. Senão, próxima execução em `retryAfter`, se veio, ou na espera crescente. Sem evento por consulta |
| `registrarFalha(tipo, detalhe)` | Evento `FALHA_INTEGRACAO` com o tipo. Conta +1. Para em `FALHA_INTEGRACAO`, sem próxima execução, se: era `NOVA_TENTATIVA`; ou tipo `RECUSA_TECNICA`; ou chegou a 5, caso em que gera também `TENTATIVAS_ESGOTADAS`. Senão, espera crescente |
| `confirmar()` | Exige protocolo. `CONFIRMADA`, `ENCERRADO`, conta vigente desde agora. Eventos `CONFIRMADA` (PENDENTE → CONFIRMADA) e `CONTA_ATUALIZADA` |
| `rejeitar(motivo?)` | `REJEITADA`, `ENCERRADO`, guarda o motivo. Evento `REJEITADA` (PENDENTE → REJEITADA; detalhe: motivo ou "Motivo não informado"). Permitido sem protocolo (recusa no registro) |
| `tentarNovamente()` | De `FALHA_INTEGRACAO` ou `EM_ANALISE_PROLONGADA`: `NOVA_TENTATIVA`, zera falhas, próxima execução agora, evento `NOVA_TENTATIVA`. Em `AUTOMATICO` ou `NOVA_TENTATIVA`: nada. Em estado final: erro `OperacaoFinalizadaException` |

Toda resposta da Central, falha ou não, atualiza `ultimaTentativaEm`. Eventos novos ficam no agregado até serem gravados. Mantenha a reconstrução a partir do banco, sem gerar eventos (T-06). O agregado não tem anotações JPA nem `versao`: a entidade JPA é separada, em `infra.persistencia`.

`TipoFalha` (T-04): INDISPONIBILIDADE, TIMEOUT, RESPOSTA_INESPERADA, RECUSA_TECNICA. Mova-o para o domínio se estiver fora.

## Critérios de aceite e testes previstos (unitários, com instantes fixos)
- [ ] Um teste por linha da tabela e por transição proibida; estados finais imutáveis (RN-05).
- [ ] RNF-03: esperas 1, 2, 4, 8 e parada na 5ª falha; pendentes 2, 4, 8, 16, 30, 30; `retryAfter` respeitado; parada aos 5 min; pendente não conta como falha.
- [ ] CA-04.2 e CA-04.3: conta vigente só na confirmação e uma só vez.
- [ ] CA-06.3: falhas esgotadas mantêm PENDENTE.
- [ ] CA-06.8: segundo "tentar de novo" não faz nada; nova falha volta a `FALHA_INTEGRACAO` após uma só chamada.
- [ ] Toda mudança de status gera evento (RN-07).

## Fora
Banco, agendador, HTTP.

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-07.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
