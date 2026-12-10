# T-13 Frontend: aviso de falha e nova tentativa

**Agente**: dev-react · **Depende de**: T-12 · **Entrega**: o operador entende que a Central não respondeu e pode tentar de novo.

## Contexto
Projeto em `frontend/`. O detalhe `/operacoes/:id` (em `src/funcionalidades/operacoes/`) já consulta `GET /api/operacoes/{id}` a cada 2 s enquanto PENDENTE. O tipo `Operacao` traz `status` e `acompanhamento: { situacao: 'AUTOMATICO'|'NOVA_TENTATIVA'|'FALHA_INTEGRACAO'|'EM_ANALISE_PROLONGADA'|'ENCERRADO', ultimaTentativaEm: string | null }`.

## Contrato
`POST /api/operacoes/{id}/tentativas`, `Content-Type: application/json`, corpo `{}` → 202 com a `Operacao` atualizada. A resposta da Central **não** vem aqui: chega pelas consultas seguintes. 404 `OPERACAO_NAO_ENCONTRADA`; 409 `OPERACAO_FINALIZADA` (a operação já foi decidida: busque o detalhe de novo, sem mostrar erro).

## Comportamento (aviso no topo do detalhe)
| Situação | Aviso |
|---|---|
| `FALHA_INTEGRACAO` | "Não conseguimos obter a resposta da Central de Convênios. Sua solicitação está salva, mas ainda não sabemos se foi aceita." + "Você pode tentar novamente agora ou voltar mais tarde. Não é preciso criar outra solicitação." + data e hora da última tentativa + botão "Tentar de novo" |
| `EM_ANALISE_PROLONGADA` | "A Central ainda está analisando sua solicitação. Você pode verificar novamente agora ou mais tarde." + mesmo botão, **sem falar em falha** |
| `NOVA_TENTATIVA`, ou envio do clique em andamento | Botão desabilitado com "Tentando..." |
| `AUTOMATICO`, `ENCERRADO` | Sem aviso |

## Critérios de aceite e testes previstos
- [ ] CA-06.3 e CA-06.9: textos, data e botão corretos em cada caso, sem abrir a trilha.
- [ ] CA-06.8: clique duplo gera uma só chamada; "Tentando..." até a situação mudar; nova falha traz o aviso com a data nova; resposta da Central remove o aviso.
- [ ] CA-06.7: recarregar a página mantém o aviso.
- [ ] Erro do próprio clique (500, servidor desligado): mensagem em português e botão liberado.
- [ ] 409 atualiza o detalhe. Aviso anunciado a leitores de tela.

## Fora
Mudanças no backend.

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-13.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
