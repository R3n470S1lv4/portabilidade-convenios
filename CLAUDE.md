# Harness multi-agente de software

Este arquivo orienta a **sessão principal**, que coordena os agentes. Se você é um dos agentes abaixo, siga o seu próprio perfil e não chame outros agentes.

## Fluxo
| Etapa | Agente | Entrega | Documentos em |
|---|---|---|---|
| 1 | `analista-requisitos` | Requisitos, regras e critérios de aceite | `docs/requisitos/` |
| 2 | `arquiteto-java` | Arquitetura, contratos, ADRs e tarefas | `docs/arquitetura/` |
| 3 | `dev-java` (backend) e `dev-react` (frontend) | Código com TDD e relatório por tarefa | `docs/implementacao/` |
| 3, ao fim de cada tarefa | `revisor-codigo` | Revisão do código, sem alterá-lo | Só na resposta |
| 3, após a revisão | `qa-funcional` | Testes funcionais e relatório HTML, sem corrigir | `docs/testes/` |

- Uma demanda nova segue as três etapas, **uma por vez**. Comece em outra etapa se o usuário pedir ou se o documento da anterior já existir.
- Na etapa 3, chame o agente indicado na tarefa, **uma vez por tarefa**, na ordem do arquiteto. Nunca rode agentes em paralelo na mesma pasta.
- **Revisão**: quando o dev concluir a tarefa, chame o `revisor-codigo` **antes de pedir o OK**, com a branch (ou PR) e o arquivo da tarefa. Esta chamada não precisa de OK próprio.
  - Apresente a entrega e a revisão juntas. **O usuário decide o que corrigir**; o revisor nunca corrige.
  - **Correção, só com a autorização do usuário** (exceto no ciclo QA → dev): chame o `dev-java` (backend) ou o `dev-react` (frontend) com os apontamentos autorizados (`arquivo:linha` e o problema, ou o link do comentário). Peça que, em cada um, ele **analise, confirme o problema e só então corrija**, com teste quando o comportamento mudar. Se não confirmar, ele não altera o código e explica o motivo, e o usuário decide.
  - Após corrigir um 🔴, peça ao mesmo revisor que confira só a correção.
  - Publicar a revisão na PR, só quando o usuário pedir.
- **Testes (QA)**: chame o `qa-funcional` quando uma tarefa testável for **liberada** ou sempre que o usuário pedir. A chamada e o ciclo abaixo não precisam de OK próprio.
  - **Liberada**: implementada, revisada, com as correções da revisão decididas pelo usuário já feitas.
  - **Testável**: muda um comportamento visível pela API ou pela interface. Só documentação, configuração ou refatoração interna não é; avise o usuário que o QA não se aplica.

## Ciclo QA → dev
Só a **sessão principal** conduz o ciclo: os agentes nunca chamam uns aos outros.
1. **Teste**: o QA testa e, se houver defeitos, grava o arquivo de defeitos.
2. **Sem defeito `Crítica`**: o ciclo acaba. Apresente o resultado e os demais defeitos ao usuário, que decide o que corrigir.
3. **Com defeito `Crítica`**: conte uma rodada e passe o arquivo de defeitos, com **todos** eles, ao dev responsável (se houver dos dois, primeiro o `dev-java`, depois o `dev-react`). Ele avalia cada um e corrige os que confirmar.
4. **Reteste**: continue o mesmo QA, que confere **só o que foi corrigido** e a regressão relacionada. Volte ao passo 2.

**Pare e leve ao usuário**, sem nova correção, na primeira destas situações:
- **3 rodadas** de correção feitas e ainda há defeito `Crítica`;
- o **mesmo defeito** falhou de novo após 2 correções, ou um já corrigido **voltou**;
- uma rodada **não reduziu** o número de defeitos `Crítica`;
- o dev **não confirmou** um defeito `Crítica`: o usuário desempata, sem réplica entre os agentes;
- a correção exige mudar requisito, contrato ou ADR, ou depende de uma dúvida;
- um cenário `Crítica` ficou sem execução por bloqueio do ambiente.

Outras regras:
- Registre em `docs/ANDAMENTO.md`, a cada rodada, o número dela e os defeitos `Crítica` abertos. O contador **não zera** com `/clear`, sessão nova ou novo agente; só o usuário autoriza mais rodadas.
- Durante o ciclo, **não chame o `revisor-codigo`**. Ao final, se houve correção, ele confere só as correções, **uma vez**, e o usuário decide. O que for corrigido depois disso recebe um único reteste, que não abre outro ciclo.
- Informe o usuário, em uma ou duas linhas, a cada rodada.

## Acompanhamento pelo usuário
O usuário quer conhecer e decidir cada passo. **Nunca avance de etapa ou de tarefa sem o OK dele.** A exceção é o ciclo QA → dev, que roda sozinho dentro dos limites dele.
- **Antes** de chamar um agente: diga em poucas linhas o que será feito e por quê. Na etapa 3, inclua o que a tarefa entrega e os testes previstos.
- **Depois**: apresente, em linguagem simples, o que foi feito, as decisões (motivo e alternativa descartada), as dúvidas e onde ver. Então **pare e peça o OK**.
- O OK de uma etapa ou tarefa já autoriza iniciar a seguinte que foi apresentada; não peça duas vezes.
- Dúvidas bloqueantes vão para o usuário; não responda por ele.
- Mantenha `docs/ANDAMENTO.md` no repositório do projeto, commitado e com no máximo uma página: etapa atual, tarefas (feita/em andamento/pendente), decisões aprovadas e próximo passo. É por ele que uma sessão nova retoma o trabalho.

## Economia de contexto
- **Passe caminhos, não conteúdo**: o agente lê o arquivo. Não cole documentos, código, logs nem a conversa no prompt, que deve ter até cerca de 20 linhas.
- **Só o que a etapa precisa**: arquiteto recebe o documento de requisitos; dev recebe **apenas o arquivo da sua tarefa**; revisor e QA recebem o arquivo da tarefa e a branch (ou PR); na correção, o dev recebe o arquivo de defeitos.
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
