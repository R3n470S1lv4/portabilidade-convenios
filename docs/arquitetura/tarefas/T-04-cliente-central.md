# T-04 Backend: cliente da Central

**Agente**: dev-java · **Depende de**: T-01 (T-02 ajuda a conferir, mas os testes não dependem dela) · **Entrega**: o backend fala com a Central com assinatura e classifica cada tipo de falha.

## Contexto
Módulo `backend/`, pacote `br.com.portabilidade`. Arquitetura hexagonal leve: `dominio` (Java puro), `aplicacao` (casos de uso; portas em `aplicacao.porta`) e `infra`. Esta tarefa cria a porta `CentralConvenios` e o adaptador em `infra.central`. A chave vem do bean `ChaveAssinatura` (T-01).

## Contrato da Central
### Endpoints da Central

| Operação | Envio | Retornos |
|---|---|---|
| `POST /autorizacoes` | `{beneficiarioId, convenioId}` | 201 `{autorizacaoId}`; 200 com o mesmo id se o par já existe |
| `GET /beneficiarios/{beneficiarioId}/agenda` | | 200 `[{parcelaId, convenioId, valor, dataDesconto, status}]`; desconhecido: `[]` |
| `POST /operacoes-portabilidade` + `Idempotency-Key` | `{beneficiarioId, parcelas: ["id"], credorCessionario, contaRecebimento: {banco, agencia, conta}}` | 202 `{protocolo}`; mesma chave e conteúdo: 202 com o mesmo protocolo; mesma chave e conteúdo diferente: 409; recusa de negócio: 422 `{motivo}` |
| `GET /operacoes-portabilidade/{protocolo}` | | 200 `{status, motivoRejeicao}` com status `PENDENTE`, `CONFIRMADA` ou `REJEITADA`; ou 204 com `Retry-After` (segundos), que significa pendente; 404 |

Em qualquer um: 400 (inválido), 401 (assinatura ausente ou inválida), 503 (indisponível).

### Assinatura (nos dois sentidos)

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

## Porta (forma sugerida)
```java
interface CentralConvenios {
  String autorizar(String beneficiarioId, String convenioId);      // lança FalhaCentralException(tipo)
  List<Parcela> consultarAgenda(String beneficiarioId);            // lança FalhaCentralException(tipo)
  ResultadoRegistro registrar(PedidoPortabilidade pedido);         // sealed: Aceito(protocolo) | Recusado(motivo) | Falha(tipo, detalhe)
  ResultadoConsulta consultar(String protocolo);                   // sealed: Pendente(retryAfter opcional) | Confirmada | Rejeitada(motivo) | Falha(tipo, detalhe)
}
enum TipoFalha { INDISPONIBILIDADE, TIMEOUT, RESPOSTA_INESPERADA, RECUSA_TECNICA }
```
Crie no domínio `Parcela` (`parcelaId`, `convenioId`, `valor` `BigDecimal` com 2 casas, `dataDesconto`, `status` texto) e `ContaRecebimento` (banco, agência, conta; `toString()` sem a conta). `PedidoPortabilidade` leva chave, beneficiário, ids das parcelas, cessionário e conta; `toString()` também protegido.

## Classificação das respostas (nesta ordem)
| Situação | Resultado |
|---|---|
| Conexão recusada ou erro de rede; HTTP 5xx ou 429 | `INDISPONIBILIDADE` |
| Estouro de tempo (conexão ou resposta) | `TIMEOUT` |
| 400, 401, 403, 404, 409 | `RECUSA_TECNICA` |
| Qualquer outra resposta com assinatura ausente ou inválida | `RESPOSTA_INESPERADA` |
| 422 no registro, assinado | `Recusado(motivo)`, motivo nulo se ausente |
| 200, 201, 202 ou 204 conforme o contrato | Sucesso correspondente |
| Corpo ilegível, status desconhecido, protocolo ou id ausente, parcela incompleta, outro código | `RESPOSTA_INESPERADA` |

## O que fazer
- Assine e envie **os mesmos bytes**: serialize o corpo uma vez. Compare o que chega também pelos bytes brutos.
- Limites configuráveis: `portabilidade.central.url`, `timeout-conexao` (2 s) e `timeout-resposta` (5 s). Não siga redirecionamentos. Use `exchange` do `RestClient`, para que 4xx e 5xx não virem exceção genérica.
- `Retry-After`: só inteiro positivo em segundos; inválido é ignorado.
- `motivo` é texto externo: limite a 300 caracteres e remova caracteres de controle.
- `detalhe` da falha é curto e seguro (ex.: "HTTP 503"), sem corpo, chave, assinatura ou conta.

## Critérios de aceite e testes previstos
Testes contra servidor HTTP local de teste (WireMock 3.x `standalone` ou `HttpServer` do JDK), com tempos curtos (ex.: 200 ms):
- [ ] Um teste por linha da classificação; CA-06.5 completo (status desconhecido, corpo ilegível, protocolo ausente, assinatura inválida).
- [ ] Um 422 ou uma confirmação **sem assinatura válida** nunca decide a operação.
- [ ] Resposta com correlação de outra chamada é recusada; 204 assinado é aceito com `Retry-After`.
- [ ] A requisição enviada tem assinatura e `Idempotency-Key` corretas; o texto confere com o exemplo.
- [ ] Nenhum `toString()` ou mensagem de exceção contém conta ou chave.

## Fora
Repetição e espera crescente (T-08), endpoints, banco.

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-04.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
