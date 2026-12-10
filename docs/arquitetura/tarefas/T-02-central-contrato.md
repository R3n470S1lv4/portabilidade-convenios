# T-02 Central simulada: contrato e assinatura

**Agente**: dev-java · **Depende de**: T-01 · **Entrega**: a Central fictícia responde ao contrato completo, com mensagens assinadas, no caminho sem falhas.

## Contexto
Módulo `central-simulada/` (pacote `br.com.centralsimulada`, porta 8081), que faz o papel de um sistema externo. Estado só em memória, seguro para acesso simultâneo. A chave vem do bean `ChaveAssinatura` (T-01).

## Contrato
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

## O que fazer
1. Filtro que verifica a requisição (sobre os bytes do corpo, que devem continuar legíveis) e assina toda resposta, inclusive de erro e 204. Requisição inválida: 401 e nada é registrado. No 401, a assinatura da resposta é opcional.
2. Os 4 endpoints. A decisão sai após `simulador.atraso-decisao` (padrão 8 s), contado do registro; nesta tarefa é sempre `CONFIRMADA`.
3. Enquanto pendente: a 1ª consulta responde 200 com `PENDENTE`; as seguintes, 204 com `Retry-After: 2`.
4. Registro simultâneo com a mesma chave gera um só protocolo (operação atômica).
5. Dados iniciais: `BENEF-001` com 4 parcelas de `CONV-A` e 3 de `CONV-B` abertas, em meses futuros; mais, em `CONV-A`, uma com status `LIQUIDADA` e uma aberta com data passada. Datas relativas a hoje (`Clock` injetado); ids fixos (`BENEF-001-P01`...); valores com 2 casas. Nada parecido com CPF ou pessoa real.
6. Isole a decisão em uma estratégia, pois a T-03 acrescentará cenários de falha.

## Critérios de aceite e testes previstos
- [ ] CA-07.1: registro válido responde 202 de imediato; a decisão só aparece após o atraso (relógio de teste, sem espera).
- [ ] CA-07.4: mesma chave e conteúdo, inclusive em paralelo, devolvem o mesmo protocolo; conteúdo diferente, 409.
- [ ] CA-07.5: assinatura ausente, errada, corpo adulterado ou timestamp vencido: 401 e nada registrado.
- [ ] Texto assinado confere com o exemplo do contrato; respostas 200, 202 e 204 têm assinatura válida.
- [ ] Autorização repetida devolve o mesmo id; agenda de desconhecido é `[]`; protocolo desconhecido, 404.

## Fora
Falhas, rejeições e aleatoriedade (T-03). Qualquer código em `backend/`.

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-02.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
