# T-12 Frontend: painel e detalhe

**Agente**: dev-react · **Depende de**: T-11, T-09 · **Entrega**: lista de operações e detalhe com trilha, atualizados sozinhos.

## Contexto
Projeto em `frontend/`. Reutilize `src/api` e `formatacao.ts`. Código em `src/funcionalidades/operacoes/`; rotas `/`, `/operacoes` e `/operacoes/:id`.

## Contrato
`GET /api/operacoes` → 200 `{operacoes: [{id, beneficiarioId, quantidadeParcelas, valorTotal, status, situacaoAcompanhamento, criadaEm}]}`, já ordenado do mais recente. `GET /api/operacoes/{id}` → 200 `Operacao` ou 404:
```ts
type Status = 'PENDENTE' | 'CONFIRMADA' | 'REJEITADA';
type SituacaoAcompanhamento =
  'AUTOMATICO' | 'NOVA_TENTATIVA' | 'FALHA_INTEGRACAO' | 'EM_ANALISE_PROLONGADA' | 'ENCERRADO';

type Operacao = {
  id: string; beneficiarioId: string; status: Status; protocolo: string | null;
  motivoRejeicao: string | null; criadaEm: string; valorTotal: number;
  parcelas: { parcelaId: string; convenioId: string; valor: number; dataDesconto: string }[];
  contaRecebimento: { banco: string; agencia: string; contaMascarada: string; // ex.: "****89"
                      situacao: 'SOLICITADA' | 'VIGENTE' | 'NAO_APLICADA' };
  acompanhamento: { situacao: SituacaoAcompanhamento; ultimaTentativaEm: string | null };
  eventos: Evento[]; // ordem cronológica
};
type Evento = {
  ocorridoEm: string;
  tipo: 'OPERACAO_SOLICITADA' | 'PROTOCOLO_RECEBIDO' | 'FALHA_INTEGRACAO' | 'TENTATIVAS_ESGOTADAS'
      | 'ACOMPANHAMENTO_PAUSADO' | 'NOVA_TENTATIVA' | 'CONFIRMADA' | 'REJEITADA' | 'CONTA_ATUALIZADA';
  tipoFalha: 'INDISPONIBILIDADE' | 'TIMEOUT' | 'RESPOSTA_INESPERADA' | 'RECUSA_TECNICA' | null;
  statusAnterior: Status | null; statusNovo: Status | null; // preenchidos só quando o status muda
  detalhe: string | null;
};
```

**Erros** (`application/problem+json`): `{status, title, detail, codigo, campos?: [{campo, mensagem}], parcelas?: [{parcelaId, motivo}]}`. `detail` já vem em português e pode ser exibido. Códigos: 400 `VALIDACAO`, 403 `SEM_AUTORIZACAO`, 404 `OPERACAO_NAO_ENCONTRADA`, 409 `CHAVE_IDEMPOTENCIA_CONFLITO` e `OPERACAO_FINALIZADA`, 422 `PARCELA_INELEGIVEL`, 502 `CENTRAL_RESPOSTA_INESPERADA`, 503 `CENTRAL_INDISPONIVEL`, 504 `CENTRAL_TIMEOUT`, 500 `ERRO_INTERNO`.

## Comportamento
- **Painel**: identificador (link), beneficiário, quantidade, valor total, status e data. Operação em `FALHA_INTEGRACAO` ganha a etiqueta "Com falha de integração"; em `EM_ANALISE_PROLONGADA`, "Em análise na Central".
- **Detalhe**: dados, protocolo, parcelas, conta nova mascarada com situação ("solicitada", "vigente", "não aplicada"), motivo da rejeição em destaque ("motivo não informado" se nulo) e a trilha: data e hora, evento em português, tipo da falha, mudança de status e detalhe.
- **Atualização**: a cada 2 s enquanto a operação (ou alguma da lista) estiver `PENDENTE`; depois para. Falha numa atualização mantém os dados na tela, com aviso discreto, e continua tentando.

## Critérios de aceite e testes previstos
- [ ] CA-05.1 e CA-05.3: trilha em ordem e falhas com seu tipo em português.
- [ ] CA-05.5: painel vazio com mensagem e link para nova operação.
- [ ] CA-04.5: muda de PENDENTE para CONFIRMADA sem recarregar (relógio simulado) e para de consultar.
- [ ] CA-04.7: conta nos 3 status, só a nova e mascarada. CA-06.1: rejeição com e sem motivo.
- [ ] Carregando, erro inicial com "Tentar de novo" e 404 com mensagem própria.
- [ ] Status não depende só de cor.

## Fora
Aviso completo e botão "Tentar de novo" da operação (T-13); filtros e paginação.

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-12.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
