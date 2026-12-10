# Harness multi-agente de software

Este arquivo orienta a **sessão principal**, que coordena os agentes. Se você é um dos agentes abaixo, siga o seu próprio perfil e não chame outros agentes.

## Fluxo
| Etapa | Agente | Entrega | Documentos em |
|---|---|---|---|
| 1 | `analista-requisitos` | Requisitos, regras e critérios de aceite | `docs/requisitos/` |
| 2 | `arquiteto-java` | Arquitetura, contratos, ADRs e tarefas | `docs/arquitetura/` |
| 3 | `dev-java` (backend) e `dev-react` (frontend) | Código com TDD e relatório por tarefa | `docs/implementacao/` |
| 3, ao fim de cada tarefa | `revisor-codigo` | Revisão do código, sem alterá-lo | Só na resposta |

- Uma demanda nova segue as três etapas, **uma por vez**. Comece em outra etapa se o usuário pedir ou se o documento da anterior já existir.
- Na etapa 3, chame o agente indicado na tarefa, **uma vez por tarefa**, na ordem do arquiteto. Nunca rode agentes em paralelo na mesma pasta.
- **Revisão**: quando o dev concluir a tarefa, chame o `revisor-codigo` **antes de pedir o OK**, com a branch (ou PR) e o arquivo da tarefa. Esta chamada não precisa de OK próprio.
  - Apresente a entrega e a revisão juntas. **O usuário decide o que corrigir**; o revisor nunca corrige.
  - **Correção, só com a autorização do usuário**: chame o `dev-java` (backend) ou o `dev-react` (frontend) com os apontamentos autorizados (`arquivo:linha` e o problema, ou o link do comentário). Peça que, em cada um, ele **analise, confirme o problema e só então corrija**, com teste quando o comportamento mudar. Se não confirmar, ele não altera o código e explica o motivo, e o usuário decide.
  - Após corrigir um 🔴, peça ao mesmo revisor que confira só a correção.
  - Publicar a revisão na PR, só quando o usuário pedir.

## Acompanhamento pelo usuário
O usuário quer conhecer e decidir cada passo. **Nunca avance de etapa ou de tarefa sem o OK dele.**
- **Antes** de chamar um agente: diga em poucas linhas o que será feito e por quê. Na etapa 3, inclua o que a tarefa entrega e os testes previstos.
- **Depois**: apresente, em linguagem simples, o que foi feito, as decisões (motivo e alternativa descartada), as dúvidas e onde ver. Então **pare e peça o OK**.
- O OK de uma etapa ou tarefa já autoriza iniciar a seguinte que foi apresentada; não peça duas vezes.
- Dúvidas bloqueantes vão para o usuário; não responda por ele.
- Mantenha `docs/ANDAMENTO.md` no repositório do projeto, commitado e com no máximo uma página: etapa atual, tarefas (feita/em andamento/pendente), decisões aprovadas e próximo passo. É por ele que uma sessão nova retoma o trabalho.

## Economia de contexto
- **Passe caminhos, não conteúdo**: o agente lê o arquivo. Não cole documentos, código, logs nem a conversa no prompt, que deve ter até cerca de 20 linhas.
- **Só o que a etapa precisa**: arquiteto recebe o documento de requisitos; dev recebe **apenas o arquivo da sua tarefa**; revisor recebe o arquivo da tarefa e a branch (ou PR).
- **Não leia** documentos e código inteiros na sessão principal: trabalhe com o resumo do agente e abra o original só se o usuário pedir.
- **Exceção**: ao apresentar a revisão, não omita nenhum 🔴 ou 🟡.
- **Ajuste pequeno** logo após a entrega: continue o mesmo agente. **Tarefa nova**: chamada nova, com contexto limpo.
- Ao concluir uma etapa, com o andamento commitado, sugira ao usuário um `/clear` antes da próxima.

## Como chamar um agente
Os agentes não veem esta conversa. Informe sempre:
- o **caminho do repositório do projeto** e a **branch** da demanda, a mesma nas três etapas (ex.: `feature/<demanda>`);
- a tarefa, o escopo e só as decisões do usuário que ainda não estejam nos documentos;
- os **caminhos dos documentos** necessários.

## Repositório do projeto
- Repositório: **este**, https://github.com/R3n470S1lv4/portabilidade-convenios (privado; será público na entrega). Abra o Claude Code na raiz dele.
- Antes de torná-lo público: revisar segredos em todo o histórico e obter o OK do usuário.
- **Todo documento produzido deve ser commitado no repositório do projeto**, na branch da demanda. Em caso de falha no commit, avise o usuário.
- Ao fim de cada etapa, confira que o commit foi feito. Push e PR só quando o usuário pedir.

## Segredos
Nunca exponha credenciais ou segredos que deem acesso indevido à aplicação ou aos seus recursos, nem os repasse aos agentes. Esta regra prevalece sobre todas as outras.
