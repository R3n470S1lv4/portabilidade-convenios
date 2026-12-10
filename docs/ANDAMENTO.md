# Andamento: portabilidade-convenios

Branch: `feature/portabilidade-convenios`

## Etapa atual
1. Requisitos: **feita e aprovada** (`docs/requisitos/requisitos.md`)
2. Arquitetura: **feita e aprovada** (`docs/arquitetura/arquitetura.md`), com Spring Data JPA
3. Implementação: **em andamento** (tarefas em `docs/arquitetura/tarefas/`)
   - Em andamento: T-01
   - Pendentes: T-02 a T-14

## Decisões aprovadas
- DB-01: sem resposta da Central, a operação continua PENDENTE, com aviso claro ao usuário final e botão "tentar de novo"
- DB-02: conta de recebimento passa a valer na confirmação, registrada na plataforma, sem chamada extra à Central
- DB-03: autorização vale só para o convênio informado; o backend filtra os demais (evolução futura: filtro na própria Central)
- DB-04: sem login; uso local, dados fictícios e limitação declarada no README
- Persistência do backend: Spring Data JPA no lugar de JdbcClient, por ser o mais comum no mercado; H2 e Flyway continuam (ADR-03)

## Em aberto (não bloqueia)
- Prazo de entrega
- Node.js: necessário a partir da T-10

## Próximo passo
`dev-java` conclui a T-01 (`docs/arquitetura/tarefas/T-01-fundacao.md`); depois, OK do usuário para a T-02.
