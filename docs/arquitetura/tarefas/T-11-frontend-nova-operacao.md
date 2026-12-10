# T-11 Frontend: agenda e nova operação

**Agente**: dev-react · **Depende de**: T-10, T-06 · **Entrega**: o operador consulta a agenda, escolhe parcelas, informa a conta e cria a operação.

## Contexto
Projeto em `frontend/` (React, TypeScript, React Router, TanStack Query). Reutilize o cliente de `src/api`, os erros tipados e `formatacao.ts` (T-10). Código em `src/funcionalidades/nova-operacao/`, rota `/operacoes/nova`, que aceita `?beneficiario=<id>`.

## Contrato
`GET /api/beneficiarios/{beneficiarioId}/agenda` → 200:
```ts
{ beneficiarioId: string; parcelas: {
    parcelaId: string; convenioId: string; valor: number; dataDesconto: string; status: string;
    elegivel: boolean; motivoInelegibilidade: 'STATUS_NAO_ABERTA'|'DATA_NAO_FUTURA'|'EM_OPERACAO'|null }[] }
```
`POST /api/operacoes`, cabeçalho `Idempotency-Key: <UUID>`:
```ts
{ beneficiarioId: string; parcelaIds: string[];
  contaRecebimento: { banco: string; agencia: string; conta: string } } // cada um: ^[0-9Xx.-]{1,20}$
```
→ 201 (nova) ou 200 (repetida), com `{ id: string, ... }`. No 422, o motivo da parcela pode ser também `NAO_ENCONTRADA`.

**Erros** (`application/problem+json`): `{status, title, detail, codigo, campos?: [{campo, mensagem}], parcelas?: [{parcelaId, motivo}]}`. `detail` já vem em português e pode ser exibido. Códigos: 400 `VALIDACAO`, 403 `SEM_AUTORIZACAO`, 404 `OPERACAO_NAO_ENCONTRADA`, 409 `CHAVE_IDEMPOTENCIA_CONFLITO` e `OPERACAO_FINALIZADA`, 422 `PARCELA_INELEGIVEL`, 502 `CENTRAL_RESPOSTA_INESPERADA`, 503 `CENTRAL_INDISPONIVEL`, 504 `CENTRAL_TIMEOUT`, 500 `ERRO_INTERNO`.

## Comportamento
1. Informa o beneficiário e consulta. A tabela mostra valor em reais, data, convênio, status e elegibilidade; inelegível tem seleção desabilitada e o motivo em português.
2. Seleciona parcelas, vê quantidade e total (some em centavos, para não errar no arredondamento), preenche a conta e confirma.
3. Sucesso: vai para `/operacoes/{id}`.
4. **Chave de idempotência**: um UUID (`crypto.randomUUID`) por intenção. Reenviar o **mesmo** conteúdo após falha usa a **mesma** chave; mudar parcelas, conta ou beneficiário gera outra.
5. A conta completa não vai para URL, armazenamento do navegador ou console.

## Critérios de aceite e testes previstos
- [ ] CA-02.1, CA-02.2 (403: orientação e link para `/autorizacoes`), CA-02.4 ("Nenhum desconto futuro encontrado") e CA-02.5 (erro com "Tentar de novo", nunca lista vazia).
- [ ] CA-03.1 e CA-03.2: criação; seleção vazia e campos em branco apontados sem chamar a API.
- [ ] CA-03.3: 422 identifica a parcela e o motivo, e oferece atualizar a agenda.
- [ ] CA-03.4: clique duplo envia uma só vez; reenvio após erro usa a mesma chave; conteúdo alterado, chave nova.
- [ ] 409 de chave: mensagem e nova chave na próxima confirmação.
- [ ] Trocar o beneficiário limpa a seleção.

## Fora
Painel e detalhe (T-12); mudanças no backend.

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-11.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
