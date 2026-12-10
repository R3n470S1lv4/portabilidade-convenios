# Contrato: Central de Convênios (simulada)

Base: `http://127.0.0.1:8081`. Adaptações ao contrato sugerido no desafio: a `assinatura` saiu do corpo e foi para o cabeçalho (o corpo não pode conter a assinatura de si mesmo, e GET e 204 não têm corpo); foi acrescentado o cabeçalho `Idempotency-Key`.

## Endpoints da Central

| Operação | Envio | Retornos |
|---|---|---|
| `POST /autorizacoes` | `{beneficiarioId, convenioId}` | 201 `{autorizacaoId}`; 200 com o mesmo id se o par já existe |
| `GET /beneficiarios/{beneficiarioId}/agenda` | | 200 `[{parcelaId, convenioId, valor, dataDesconto, status}]`; desconhecido: `[]` |
| `POST /operacoes-portabilidade` + `Idempotency-Key` | `{beneficiarioId, parcelas: ["id"], credorCessionario, contaRecebimento: {banco, agencia, conta}}` | 202 `{protocolo}`; mesma chave e conteúdo: 202 com o mesmo protocolo; mesma chave e conteúdo diferente: 409; recusa de negócio: 422 `{motivo}` |
| `GET /operacoes-portabilidade/{protocolo}` | | 200 `{status, motivoRejeicao}` com status `PENDENTE`, `CONFIRMADA` ou `REJEITADA`; ou 204 com `Retry-After` (segundos), que significa pendente; 404 |

Em qualquer um: 400 (inválido), 401 (assinatura ausente ou inválida), 503 (indisponível).

## Assinatura (nos dois sentidos)

HMAC-SHA256 em hexadecimal minúsculo, chave `CENTRAL_HMAC_SECRET` (bytes UTF-8). Texto em UTF-8, linhas unidas por `\n`, sem `\n` no fim. Campo ausente vira linha vazia. `SHA256(corpo)` é o hash hexadecimal dos **bytes exatos** transmitidos; sem corpo (GET, 204), usa-se o hash de zero bytes.

| Mensagem | Cabeçalhos | Texto assinado (uma linha por item) |
|---|---|---|
| Requisição | `X-Timestamp` (segundos epoch), `X-Correlacao` (UUID novo a cada chamada), `X-Assinatura` | `REQ`, método, caminho (ex.: `/autorizacoes`), timestamp, correlação, `Idempotency-Key`, SHA256(corpo) |
| Resposta | os mesmos; `X-Correlacao` repete o da requisição | `RES`, código HTTP, correlação, timestamp, `Retry-After`, SHA256(corpo) |

Quem recebe recusa se faltar cabeçalho, se o timestamp diferir mais de 300 s do relógio, se a correlação da resposta não for a da requisição ou se a assinatura não bater (comparação em tempo constante, `MessageDigest.isEqual`).

Exemplo para os testes do **texto assinado** (as chaves dos testes são geradas em tempo de execução, nunca literais). Requisição com corpo `{"beneficiarioId":"BENEF-001","convenioId":"CONV-A"}`, sem `Idempotency-Key`:

```
REQ
POST
/autorizacoes
1700000000
11111111-1111-4111-8111-111111111111

c89522cf1c661405a27d8c2ab9832a7627324912f3bd04b590b4bdd1a7b661a6
```

SHA-256 de zero bytes: `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855`
