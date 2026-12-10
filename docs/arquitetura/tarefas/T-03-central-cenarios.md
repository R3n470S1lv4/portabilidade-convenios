# T-03 Central simulada: cenários de falha

**Agente**: dev-java · **Depende de**: T-02 · **Entrega**: rejeição, timeout e indisponibilidade, previsíveis por beneficiário ou ocasionais no modo padrão.

## Contexto
Módulo `central-simulada/`, já com o contrato e a assinatura prontos (T-02) e a decisão isolada em uma estratégia. O cliente desiste de esperar após 5 s e faz até 5 tentativas automáticas.

## Cenários previsíveis
Cada beneficiário abaixo tem 6 parcelas abertas e futuras em `CONV-A`, salvo indicação. Contadores são **por chave de idempotência**, então cada nova operação repete o cenário.

| Beneficiário | Comportamento |
|---|---|
| `BENEF-CONFIRMA` | Aceita e confirma após o atraso |
| `BENEF-REJEITA` | Aceita e rejeita após o atraso, com motivo "Margem consignável insuficiente" |
| `BENEF-REJEITA-JA` | Responde 422 com motivo no registro |
| `BENEF-TIMEOUT` | Nas 2 primeiras chamadas de registro, **registra** e só responde após 8 s; depois responde normalmente, com o mesmo protocolo |
| `BENEF-INSTAVEL` | 503 nas 2 primeiras chamadas de registro, sem registrar; depois aceita e confirma |
| `BENEF-INDISPONIVEL` | 503 nas 5 primeiras chamadas de registro; a 6ª aceita e confirma (demonstra "Tentar de novo") |
| `BENEF-LENTO` | Aceita e fica pendente por 6 min; depois confirma |
| `BENEF-SEM-PARCELAS` | Agenda vazia |
| `BENEF-AGENDA-FORA` | 503 sempre na agenda |

Convênio `CONV-FORA`: 503 sempre em `POST /autorizacoes`.

## Modo padrão (aleatório)
Vale para `BENEF-001`, só em `POST` e `GET` de `/operacoes-portabilidade`: 10% de resposta atrasada em 8 s, 10% de 503 e, na decisão, 20% de rejeição. A decisão é sorteada uma vez, no registro, e não muda. Probabilidades em `simulador.falhas.*` e `simulador.atraso-resposta`. Sorteio (`RandomGenerator`) e espera injetados, para o teste controlar.

## Critérios de aceite e testes previstos
- [ ] Um teste por linha da tabela, sem espera real.
- [ ] CA-07.2: com sorteio controlado, o modo padrão produz atraso, 503 e rejeição; com probabilidades zeradas, nunca.
- [ ] CA-07.3: cenários previsíveis nunca sofrem falha aleatória.
- [ ] No timeout, o pedido fica registrado e o reenvio devolve o mesmo protocolo.
- [ ] As verificações de assinatura da T-02 continuam passando.

## Fora
Endpoint ou tela de controle de cenários. Qualquer código em `backend/`.

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-03.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
