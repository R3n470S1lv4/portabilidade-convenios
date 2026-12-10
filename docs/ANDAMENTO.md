# Andamento: portabilidade-convenios

Branch: `feature/t-02-central-contrato` (uma branch e uma PR por tarefa, a partir da `main`)

## Etapa atual
1. Requisitos: **feita e aprovada** (`docs/requisitos/requisitos.md`)
2. Arquitetura: **feita e aprovada** (`docs/arquitetura/arquitetura.md`), com Spring Data JPA
3. Implementação: **em andamento** (tarefas em `docs/arquitetura/tarefas/`)
   - Feitas: T-01 (aprovada; PR #1, merge feito)
   - Aguardando OK do usuário: T-02
   - Pendentes: T-03 a T-14

## Decisões aprovadas
- DB-01: sem resposta da Central, a operação continua PENDENTE, com aviso claro ao usuário final e botão "tentar de novo"
- DB-02: conta de recebimento passa a valer na confirmação, registrada na plataforma, sem chamada extra à Central
- DB-03: autorização vale só para o convênio informado; o backend filtra os demais (evolução futura: filtro na própria Central)
- DB-04: sem login; uso local, dados fictícios e limitação declarada no README
- Persistência do backend: Spring Data JPA no lugar de JdbcClient, por ser o mais comum no mercado; H2 e Flyway continuam (ADR-03)

## Em aberto (não bloqueia)
- Prazo de entrega
- Node.js: necessário a partir da T-10

## Evoluções futuras (não implementar agora)
- Extrair `ChaveAssinatura` e `ChaveAssinaturaConfig`, hoje repetidas no `backend` e na `central-simulada`, para uma dependência usada pelos dois. Implica rever a regra de não compartilhar código entre os módulos (pedido do usuário na revisão da PR #1)

## Próximo passo
Usuário revisa e aprova a T-02; depois, T-03 (`docs/arquitetura/tarefas/T-03-central-cenarios.md`), em branch nova a partir da `main`.
