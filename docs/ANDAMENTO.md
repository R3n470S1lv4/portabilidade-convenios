# Andamento: portabilidade-convenios

Branch: `feature/portabilidade-convenios`

## Etapa atual
1. Requisitos: **feita e aprovada** (`docs/requisitos/requisitos.md`)
2. Arquitetura: **em andamento** (`docs/arquitetura/`)
3. Implementação: pendente

## Decisões aprovadas
- DB-01: sem resposta da Central, a operação continua PENDENTE, com aviso claro ao usuário final e botão "tentar de novo"
- DB-02: conta de recebimento passa a valer na confirmação, registrada na plataforma, sem chamada extra à Central
- DB-03: autorização vale só para o convênio informado; o backend filtra os demais
- DB-04: sem login; uso local, dados fictícios e limitação declarada no README

## Em aberto (não bloqueia)
- Prazo de entrega

## Próximo passo
Usuário revisa a arquitetura e a lista de tarefas e dá o OK para a etapa 3.
