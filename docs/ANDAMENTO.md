# Andamento: portabilidade-convenios

Branch: `feature/t-12-painel-detalhe` (uma branch e uma PR por tarefa, a partir da `main`; vale sobre a branch citada nas tarefas)

## Etapa atual
1. Requisitos: **feita e aprovada** (`docs/requisitos/requisitos.md`)
2. Arquitetura: **feita e aprovada** (`docs/arquitetura/arquitetura.md`), com Spring Data JPA
3. Implementação: **em andamento** (tarefas em `docs/arquitetura/tarefas/`)
   - Feitas e com merge: T-01 (PR #1), T-02 (PR #2), T-03 (PR #3), T-04 (PR #4), T-05 (PR #6), T-06 (PR #7), refatoração de nulos e exceções (PR #8), T-07 (PR #9), T-08 (PR #10), T-09 (PR #11), T-10 (PR #12), T-11 (PR #13); o backend está completo
   - Em andamento: T-12, concluída e revisada (4 apontamentos opcionais, todos corrigidos), aguardando o merge da PR
   - Pendentes: T-13 (próxima) e T-14

## Decisões aprovadas
- DB-01: sem resposta da Central, a operação continua PENDENTE, com aviso claro ao usuário final e botão "tentar de novo"
- DB-02: conta de recebimento passa a valer na confirmação, registrada na plataforma, sem chamada extra à Central
- DB-03: autorização vale só para o convênio informado; o backend filtra os demais (evolução futura: filtro na própria Central)
- DB-04: sem login; uso local, dados fictícios e limitação declarada no README
- Persistência do backend: Spring Data JPA no lugar de JdbcClient, por ser o mais comum no mercado; H2 e Flyway continuam (ADR-03)
- Resposta tardia com o acompanhamento parado: pendente ou falha não o reativa; protocolo reativa
- Recusa técnica na 5ª falha também gera `TENTATIVAS_ESGOTADAS`
- Plataforma fora do ar por mais de 5 min: ao voltar, consulta uma vez e, se pendente, pausa
- Protocolo da Central acima de 255 caracteres: `RESPOSTA_INESPERADA` na leitura
- Exceções dedicadas ao negócio, uma por conceito; as genéricas ficam só para falha técnica (ex.: SHA-256 indisponível, configuração inválida)
- Sem Lombok, nem para o log: continua o `LoggerFactory` (motivo no ADR-12)
- A Central não recusa parcela inexistente ou liquidada; quem checa é o backend, na T-06
- Id de parcela fora do formato: falha da Central (502), mesmo derrubando a agenda inteira
- Parcela pedida que vem repetida na agenda: falha da Central (502)
- `acompanhamento_desde` nasce igual a `criada_em`; tamanhos no banco: protocolo 255, motivo e detalhe 300, credora 100
- Erros 4xx sem código próprio (404, 405, 415): `REQUISICAO_INVALIDA`
- Valor da parcela: `ABERTA` exige maior que zero; liquidada com zero é aceita e não esconde as demais; negativo é sempre recusado (RN-09)
- Espera pedida pela Central (`Retry-After`): no máximo 1 minuto
- Erro inesperado nosso em uma operação: repete a cada 30 s, sem limite, por ora

## Em aberto (não bloqueia)
- Prazo de entrega
- Node.js 24.24.0 está instalado via nvm, fora do PATH: `export PATH="$HOME/.nvm/versions/node/v24.24.0/bin:$PATH"`

## Pontos de atenção para as próximas tarefas
- Painel e detalhe (T-12) só foram vistos com respostas simuladas: falta testar com o backend e a Central reais
- T-13: trocar o espaço não separável literal de `frontend/src/funcionalidades/nova-operacao/consulta.test.tsx:38` por `\u00a0` (sugestão, a confirmar com o usuário)
- O `fetch` não tem tempo limite: se o backend aceitar a conexão e não responder, a tela espera

## Evoluções futuras (não implementar agora)
- Extrair `ChaveAssinatura` e `ChaveAssinaturaConfig`, hoje repetidas no `backend` e na `central-simulada`, para uma dependência usada pelos dois. Implica rever a regra de não compartilhar código entre os módulos (pedido do usuário na revisão da PR #1)

## Próximo passo
O usuário revisa e faz o merge da PR da T-12. Depois, a partir da `main` atualizada, criar a branch da T-13 e, com o OK do usuário, chamar o agente indicado na tarefa (em `docs/arquitetura/tarefas/`), avisando dos pontos de atenção e do PATH do Node.
