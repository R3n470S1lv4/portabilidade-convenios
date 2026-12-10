# Contrato: API do backend (consumida pelo frontend)

Base `/api`, JSON. Datas com hora em ISO-8601 UTC; datas simples `AAAA-MM-DD`; valores em número com 2 casas. Identificadores `beneficiarioId`, `convenioId` e `parcelaId`: espaços das pontas removidos e depois `^[A-Za-z0-9_-]{1,50}$`.

## Erros
`application/problem+json`, sempre com `status`, `title`, `detail` (português, sem detalhe técnico) e `codigo`:

| HTTP | `codigo` | Extra |
|---|---|---|
| 400 | `VALIDACAO` | `campos: [{campo, mensagem}]` |
| 403 | `SEM_AUTORIZACAO` | |
| 404 | `OPERACAO_NAO_ENCONTRADA` | |
| 409 | `CHAVE_IDEMPOTENCIA_CONFLITO`, `OPERACAO_FINALIZADA` | |
| 422 | `PARCELA_INELEGIVEL` | `parcelas: [{parcelaId, motivo}]` |
| 502 / 503 / 504 | `CENTRAL_RESPOSTA_INESPERADA` / `CENTRAL_INDISPONIVEL` / `CENTRAL_TIMEOUT` | |
| 404, 405, 415 e outros 4xx fora das linhas acima | `REQUISICAO_INVALIDA` | |
| 500 | `ERRO_INTERNO` | |

## Endpoints

| Método e caminho | Sucesso | Erros |
|---|---|---|
| `POST /autorizacoes` `{beneficiarioId, convenioId}` | 201 (nova) ou 200 (já existia): `{autorizacaoId, beneficiarioId, convenioId, registradaEm}` | 400, 502-504 |
| `GET /beneficiarios/{beneficiarioId}/agenda` | 200 `Agenda` | 400, 403, 502-504 |
| `POST /operacoes`, cabeçalho `Idempotency-Key: <UUID>` | 201 (nova) ou 200 (repetida): `Operacao` | 400, 403, 409, 422, 502-504 |
| `GET /operacoes` | 200 `{operacoes: OperacaoResumo[]}`, mais recente primeiro | |
| `GET /operacoes/{id}` | 200 `Operacao` | 404 |
| `POST /operacoes/{id}/tentativas`, `Content-Type: application/json`, corpo `{}` | 202 `Operacao`; sem efeito se já há acompanhamento em andamento | 404, 409 `OPERACAO_FINALIZADA` |

## Tipos

```ts
type Agenda = { beneficiarioId: string; parcelas: ParcelaAgenda[] };
type ParcelaAgenda = {
  parcelaId: string; convenioId: string; valor: number; dataDesconto: string; status: string;
  elegivel: boolean;
  motivoInelegibilidade: 'STATUS_NAO_ABERTA' | 'DATA_NAO_FUTURA' | 'EM_OPERACAO' | null;
};
// No erro 422, motivo pode ser também 'NAO_ENCONTRADA' (inclui convênio não autorizado, sem revelar).

type NovaOperacao = {
  beneficiarioId: string; parcelaIds: string[];
  contaRecebimento: { banco: string; agencia: string; conta: string }; // cada um: ^[0-9Xx.-]{1,20}$
};

type Status = 'PENDENTE' | 'CONFIRMADA' | 'REJEITADA';
type SituacaoAcompanhamento =
  'AUTOMATICO' | 'NOVA_TENTATIVA' | 'FALHA_INTEGRACAO' | 'EM_ANALISE_PROLONGADA' | 'ENCERRADO';

type OperacaoResumo = {
  id: string; beneficiarioId: string; quantidadeParcelas: number; valorTotal: number;
  status: Status; situacaoAcompanhamento: SituacaoAcompanhamento; criadaEm: string;
};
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
