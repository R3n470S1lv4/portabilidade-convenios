# Andamento: portabilidade-convenios

Branch: `feature/t-03-central-cenarios` (uma branch e uma PR por tarefa, a partir da `main`; vale sobre a branch citada nas tarefas)

## Etapa atual
1. Requisitos: **feita e aprovada** (`docs/requisitos/requisitos.md`)
2. Arquitetura: **feita e aprovada** (`docs/arquitetura/arquitetura.md`), com Spring Data JPA
3. Implementação: **em andamento** (tarefas em `docs/arquitetura/tarefas/`)
   - Feitas e com merge: T-01 (PR #1), T-02 (PR #2)
   - Pendentes: T-03 (próxima) a T-14

## Decisões aprovadas
- DB-01: sem resposta da Central, a operação continua PENDENTE, com aviso claro ao usuário final e botão "tentar de novo"
- DB-02: conta de recebimento passa a valer na confirmação, registrada na plataforma, sem chamada extra à Central
- DB-03: autorização vale só para o convênio informado; o backend filtra os demais (evolução futura: filtro na própria Central)
- DB-04: sem login; uso local, dados fictícios e limitação declarada no README
- Persistência do backend: Spring Data JPA no lugar de JdbcClient, por ser o mais comum no mercado; H2 e Flyway continuam (ADR-03)

## Em aberto (não bloqueia)
- Prazo de entrega
- A Central deve recusar com 422 parcela inexistente ou liquidada? Recomendação: não, pois o backend checa na T-06; falta o usuário confirmar. Sem resposta, a T-03 segue como está escrita
- Node.js: necessário a partir da T-10

## Evoluções futuras (não implementar agora)
- Extrair `ChaveAssinatura` e `ChaveAssinaturaConfig`, hoje repetidas no `backend` e na `central-simulada`, para uma dependência usada pelos dois. Implica rever a regra de não compartilhar código entre os módulos (pedido do usuário na revisão da PR #1)

## Próximo passo
Após o `/clear`, quando o usuário pedir: chamar o `dev-java` para a T-03 (`docs/arquitetura/tarefas/T-03-central-cenarios.md`). Ao fim: conferir os testes, apresentar e oferecer a PR; o usuário revisa na PR antes de aprovar e faz o merge.
