# T-10 Frontend: base e tela de autorização

**Agente**: dev-react · **Depende de**: T-05 · **Pré-condição**: Node 24 LTS (24.15 ou mais novo) instalado; sem ele, pare e avise · **Entrega**: aplicação React no ar, com menu e a tela de registro de opt-in.

## Contexto
Plataforma em que um operador transfere parcelas de desconto em folha para uma nova credora. Backend pronto em `http://127.0.0.1:8080`; crie tudo em `frontend/`. Sem login, por decisão do usuário.

## O que fazer
1. Projeto Vite + React 19 + TypeScript estrito. Bibliotecas: `react-router`, `@tanstack/react-query`; testes com `vitest`, `@testing-library/*`, `msw` e `jsdom`. Nenhuma outra sem necessidade. Versões estáveis compatíveis entre si, com `package-lock.json` commitado. Scripts `dev`, `build`, `test` (execução única).
2. Vite em `127.0.0.1:5173`, com `/api` encaminhado por proxy ao backend.
3. Estrutura:
   ```
   src/
     api/            cliente HTTP, tipos e erros (único lugar com fetch)
     componentes/    peças reutilizáveis
     funcionalidades/ autorizacao/ | nova-operacao/ | operacoes/
     formatacao.ts   moeda (pt-BR) e data/hora (America/Sao_Paulo)
   ```
4. Rotas: `/` e `/operacoes` (painel), `/operacoes/:id`, `/operacoes/nova`, `/autorizacoes`. As ainda não feitas mostram um texto provisório. Página própria para endereço inexistente.
5. Cliente HTTP: converte `problem+json` em erro tipado; sem resposta ou resposta não JSON (ex.: backend desligado) vira "Não foi possível acessar o servidor. Tente novamente.". Datas `AAAA-MM-DD` formatadas sem passar por fuso.
6. TanStack Query sem repetição automática: o usuário decide tentar de novo.
7. Estilo: CSS próprio, simples, legível e responsivo. Campos com rótulo, erros associados ao campo, foco visível.

## Contrato
`POST /api/autorizacoes` `{beneficiarioId, convenioId}` → 201 (nova) ou 200 (já existia): `{autorizacaoId, beneficiarioId, convenioId, registradaEm}`.

**Erros** (`application/problem+json`): `{status, title, detail, codigo, campos?: [{campo, mensagem}], parcelas?: [{parcelaId, motivo}]}`. `detail` já vem em português e pode ser exibido. Códigos: 400 `VALIDACAO`, 403 `SEM_AUTORIZACAO`, 404 `OPERACAO_NAO_ENCONTRADA`, 409 `CHAVE_IDEMPOTENCIA_CONFLITO` e `OPERACAO_FINALIZADA`, 422 `PARCELA_INELEGIVEL`, 502 `CENTRAL_RESPOSTA_INESPERADA`, 503 `CENTRAL_INDISPONIVEL`, 504 `CENTRAL_TIMEOUT`, 500 `ERRO_INTERNO`.

## Tela de autorização
Campos beneficiário e convênio (espaços das pontas removidos; `^[A-Za-z0-9_-]{1,50}$`). Sucesso mostra o `autorizacaoId` em destaque e um link para `/operacoes/nova?beneficiario=<id>`. Se a resposta foi 200, o texto diz que já existia.

## Critérios de aceite e testes previstos
- [ ] CA-01.1 e CA-01.2: novo e já existente exibem o identificador.
- [ ] CA-01.3: vazio ou só espaços aponta o campo e não chama a API; erro 400 do backend também aparece no campo.
- [ ] CA-01.4: 502, 503, 504 e servidor desligado mostram mensagem e "Tentar de novo", mantendo o digitado.
- [ ] Botão desabilitado durante o envio; mensagens anunciadas a leitores de tela.
- [ ] `npm run build` e `npm test` passam.

## Fora
Demais telas (T-11 a T-13); mudanças no backend.

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-10.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
