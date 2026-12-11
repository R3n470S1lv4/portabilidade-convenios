# Como a IA foi usada

Ferramenta: Claude Code, com agentes especializados. A IA produziu requisitos, arquitetura, código, testes e documentos; **uma pessoa decidiu cada passo**, revisou as PRs e fez os merges. Os commits feitos com IA trazem `Co-Authored-By`.

## Participação humana

**Os agentes propõem e executam; a pessoa decide.** Nenhuma etapa ou tarefa avança sem o OK dela.

| Momento | O que a pessoa faz |
|---|---|
| Requisitos e arquitetura | Responde às dúvidas de negócio, questiona as propostas e aprova |
| Cada tarefa | Autoriza o início e avalia a entrega |
| Revisão de código | Decide quais apontamentos serão corrigidos |
| Testes funcionais | Decide sobre os defeitos não críticos e desempata quando os agentes discordam |
| PRs | Revisa e faz o merge |
| Os próprios agentes | Ajusta os perfis e as regras conforme os resultados |

Exemplos estão em [Resultados que orientaram a implementação](#resultados-que-orientaram-a-implementação).

## Fluxo

```mermaid
flowchart LR
  R[analista-requisitos] -->|OK| A[arquiteto-java] -->|OK| D[dev-java / dev-react]
  D --> V[revisor-codigo] -->|usuário decide o que corrigir| D
  V -->|correções decididas| Q[qa-funcional]
  Q -->|defeito crítico, até 3 rodadas| D
  Q -->|OK e merge| P[próxima tarefa]
```

| Agente | Papel | O que deixa registrado |
|---|---|---|
| Sessão principal | Coordena; não implementa | [ANDAMENTO.md](ANDAMENTO.md) |
| [analista-requisitos](../.claude/agents/analista-requisitos.md) | Requisitos e critérios de aceite | [requisitos.md](requisitos/requisitos.md) |
| [arquiteto-java](../.claude/agents/arquiteto-java.md) | Arquitetura, contratos, ADRs, tarefas | [arquitetura/](arquitetura/) |
| [dev-java](../.claude/agents/dev-java.md), [dev-react](../.claude/agents/dev-react.md) | Código com TDD, uma tarefa por vez | [implementacao/](implementacao/) |
| [revisor-codigo](../.claude/agents/revisor-codigo.md) | Aponta problemas; nunca corrige | Seção "Correções da revisão" dos relatórios |
| [qa-funcional](../.claude/agents/qa-funcional.md) | Testa a aplicação contra os requisitos; nunca corrige | Relatório HTML, em `docs/testes/` |

O `revisor-codigo` entrou depois da T-03 (PR #5). As primeiras PRs foram revisadas sem ele.

O `qa-funcional` entrou depois da T-14 (PR #19) e testou as entregas em duas etapas. Nas duas, a aplicação foi aprovada após o reteste:

| O que testou | Resultado | Defeito encontrado, já corrigido |
|---|---|---|
| Demanda inteira, T-01 a T-14 (PR #20) | [70 de 70 cenários](testes/2026-12-10-demanda-inteira.html) | [DEF-01](testes/2026-12-10-demanda-inteira-defeitos.md), Baixa: a trilha mostrava o nome de uma classe Java |
| Execução via Docker, T-15 (PR #21) | [90 de 90 cenários](testes/2026-12-10-docker.html) | [DEF-02](testes/2026-12-10-docker-defeitos.md), Baixa: com o backend parado, a tela podia ficar até 60 s sem avisar |

Um defeito crítico iria ao dev sem esperar o OK, com limite de rodadas ([CLAUDE.md](../CLAUDE.md)). Como nenhum foi encontrado, **esse ciclo automático nunca foi acionado**.

## Prompts e restrições

Os prompts permanentes estão versionados: [CLAUDE.md](../CLAUDE.md) (fluxo) e [.claude/agents/](../.claude/agents/) (um perfil por agente). O pedido de cada tarefa é o próprio arquivo em [tarefas/](arquitetura/tarefas/). As restrições principais:

- **OK humano** entre etapas e tarefas; dúvida bloqueante volta para a pessoa. Única exceção: o ciclo de correção de defeitos críticos do QA, com limites e até hoje não acionado.
- **Segredos**: regra acima de todas as outras, reforçada por bloqueios de leitura em [.claude/settings.json](../.claude/settings.json).
- **Escopo**: só a tarefa recebida; decisão não prevista é escalada, não inventada.
- **TDD**: o teste falha antes do código.
- **Contexto enxuto**: o agente recebe caminhos, e cada tarefa traz tudo de que precisa, para não ler o projeto inteiro.

**Prompts da sessão principal.** Foram cerca de 110 mensagens em 18 sessões do Claude Code, a maioria curta: iniciar, aprovar ou mandar corrigir. O contexto vinha dos arquivos, não do prompt. Exemplos, com a ortografia ajustada:

| Objetivo | Prompt |
|---|---|
| Retomar em sessão limpa | "Leia docs/ANDAMENTO.md e inicie a T-08." |
| Questionar a arquitetura | "Na arquitetura menciona o uso de JdbcClient. Por que usar essa implementação? Não poderia usar Spring Data?" |
| Conferir com o enunciado | "Esse comportamento da Central estava previsto no desafio?" |
| Controlar o avanço | "Antes de continuar faz uma PR, porque quero ver o que foi feito e decidir se aprovo." |
| Definir regra de negócio | "Se a parcela liquidada tem valor zerado, ela não deveria impedir a visualização das demais pendentes." |
| Limitar o revisor | "O revisor não deve codificar ou resolver problemas." |
| Entender antes de aceitar | "Eu não conheço essa técnica. Ela tem fundamentos práticos?" (sobre `static` em método privado) |

## Specs: do requisito ao teste

Cada regra é rastreável. Exemplo, o duplo clique: `CA-03.4` ([requisitos](requisitos/requisitos.md)) → ADR-04 ([ADRs](arquitetura/adr/ADRs.md)) → [T-06](arquitetura/tarefas/T-06-criar-operacao.md) → [OperacoesSimultaneasTest](../backend/src/test/java/br/com/portabilidade/infra/web/OperacoesSimultaneasTest.java).

## Resultados que orientaram a implementação

**Decisões e correções da pessoa**

| O que houve | Efeito | Registro |
|---|---|---|
| A arquitetura propunha `JdbcClient` | Trocado por Spring Data JPA, mais comum no mercado | `d1e6549`, ADR-03 |
| Central sem resposta: criar o status FALHA? | Não: segue PENDENTE, com aviso e nova tentativa | DB-01, ADR-06 |
| Lombok, avaliado na T-05 | Recusado: ganho pequeno | `a1b8f7b`, ADR-12 |
| Preferência por utilitários a comparações com `null` e por exceções de negócio | Regras no perfil e refatoração | `b87554d`, `d8df5bb`, PR #8 |

**A revisão achou o que os testes não viam**

| Problema | Correção |
|---|---|
| Um valor como `1e50000000` vindo da Central travava a consulta (20 s no teste) | `ffe3249` |
| O nome do método `exigirTexto` não dizia o que ele fazia (comentário na PR #4) | Renomeado em `ffe3249`; a regra de nomes foi para o perfil do agente em `7dd188d` |
| A conta podia aparecer no log em DEBUG | `3d90ef0` |
| Risco ainda sem efeito: a porta de gravação permitia que dados antigos desfizessem uma decisão final | `3a5b882` |
| Erro da nova tentativa sumia para quem saía da tela e voltava | `b642dfd` |

**Os testes foram testados.** Em várias tarefas, defeitos foram postos de propósito para ver se os testes acusavam. Na T-08, 9 de 10 foram pegos, e o décimo revelou uma conferência que faltava. Na T-11, um de 11 passou, e o teste foi corrigido.

**O que a IA errou**

- Testes instáveis: um teste da T-12 deixava uma consulta vazar para o seguinte (`40807a8`).
- Confiança em um teste que não imitava a realidade: o ADR-05 diz que nada se perde numa queda, e os testes concordavam. O teste de reinício encerrava a aplicação **de forma ordenada**. Só na T-14, matando o processo, apareceu a perda das últimas gravações, corrigida em `2b27637` com um teste que mata o processo ([T-14](implementacao/T-14.md)).

**Entregas recusadas.** Não há registro de entrega recusada por inteiro: as tarefas passaram por correções antes do merge. O que a pessoa recusou foram escolhas pontuais, como o `JdbcClient`, condições difíceis de ler (`!agora.isBefore(decididaEm)`), `null` passado como parâmetro e exceções genéricas.

## Tempo

Até a abertura da PR #16: noite de 9/12 e dia 10/12/2026, das 8h25 às 18h50. Pelos registros das sessões, a atividade soma **de 6 a 10 horas**, conforme a pausa que se considere. É uma estimativa: mistura o trabalho da pessoa com a execução dos agentes e não inclui a criação inicial dos agentes, feita em outro projeto.

## Aprendizados

- Decisões registradas com a alternativa descartada evitaram rediscutir o mesmo ponto.
- Correção recorrente vira regra no perfil do agente; do contrário, volta na tarefa seguinte.
- O agente que corrige precisa antes confirmar o problema (`30e9f2f`): apontamento de revisor também pode estar errado.
