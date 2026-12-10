# Roteiro da apresentação

## Preparação
- Subir as três aplicações e zerar os dados ([README](../README.md)).
- Registrar antes o opt-in de `BENEF-CONFIRMA`, `BENEF-REJEITA` e `BENEF-INDISPONIVEL`, todos com `CONV-A`.
- Se quiser mostrar `BENEF-LENTO`, criar a operação 5 min antes.

## Demonstração (cerca de 8 min)

| Passo | O que mostrar |
|---|---|
| 1. Consultar `BENEF-REJEITA-JA`, ainda sem opt-in | Acesso negado, com link para autorizar |
| 2. `BENEF-INDISPONIVEL`: criar a operação e deixar correndo | Serve ao passo 5 |
| 3. `BENEF-CONFIRMA`: criar e acompanhar | Status muda sozinho; conta passa a vigente; trilha |
| 4. `BENEF-REJEITA` | Motivo da Central; parcelas voltam a ficar livres |
| 5. Voltar ao `BENEF-INDISPONIVEL` | PENDENTE, nunca rejeitada; trilha com as 5 falhas; **Tentar de novo** |
| 6. Reiniciar o backend (`Ctrl+C`) com uma operação pendente | O acompanhamento continua, com o mesmo protocolo |

## Decisões: defesa e crítica

| Decisão | Defesa | Crítica honesta |
|---|---|---|
| Banco como fila (ADR-05) | Sobrevive a reinício, sem infraestrutura extra | Consulta o banco a cada 500 ms; com muito volume, uma fila de mensagens |
| Idempotência no banco (ADR-04) | O `UNIQUE` decide a corrida; trava em memória se perde no reinício | Colisão exige nova leitura, em outra transação: código mais difícil |
| Falha não é rejeição (ADR-06) | O operador sabe se a Central negou ou se não respondeu | Duas situações por operação; exige explicação |
| Central separada (ADR-01) | Timeout e assinatura são reais | Um processo a mais; memória se perde ao reiniciar |
| Domínio separado do JPA (ADR-02) | Regras testadas em Java puro | Conversões que um CRUD dispensaria |
| H2 (ADR-03) | Nada a instalar | Atraso na gravação em disco; em produção, PostgreSQL |

## Perguntas prováveis

**Onde está a regra de negócio?** Em `OperacaoPortabilidade`: só muda por métodos como `confirmar` e `rejeitar`, e cada mudança de status gera o evento da trilha.

**Dois cliques ao mesmo tempo?** A tela trava o segundo. Se os dois passarem, levam a mesma chave: o banco aceita um, e o outro recebe a operação existente.

**E duas pessoas na mesma parcela?** São chaves diferentes; o `UNIQUE` da reserva deixa passar só uma. A outra recebe 422.

**A Central registrou, mas a resposta se perdeu?** O reenvio usa a mesma chave e recebe o mesmo protocolo. É o cenário `BENEF-TIMEOUT`.

**Por que não `@Transactional` em `CriarOperacao` e `ProcessarOperacao`?** Para não prender uma conexão do banco enquanto a Central responde. As transações são curtas, antes e depois da chamada.

**Dois processamentos da mesma operação?** Quem processa a toma por 30 s, e o resultado só é gravado se a versão ainda for a mesma.

**Como funciona o retry?** Timeout de 5 s; 5 tentativas, com esperas de 1, 2, 4 e 8 s. Pendente não é falha: consulta a 2, 4, 8, 16 e 30 s, por até 5 min. Recusa técnica (ex.: assinatura) não se repete.

**Por que a assinatura inclui a correlação?** Para que a resposta de uma chamada não seja aproveitada em outra. O horário (±300 s) limita o reuso, mas não impede repetir a mesma requisição dentro da janela.

**Cai no meio, perde algo?** Em reinício normal, não. Em queda abrupta, o H2 pode perder cerca de 1 s de gravações, inclusive uma operação já aceita; foi descoberto na verificação final. Com `WRITE_DELAY=0` no endereço do banco, não houve perda nos ensaios. Um reenvio pela tela com a mesma chave não duplica na Central; um pedido novo, com outra chave, poderia duplicar.

**Por que H2 e JPA?** H2 para o avaliador não instalar nada; JPA por ser o mais comum. Trocar de banco afeta só `infra/persistencia` e as migrações.

**A trilha é mesmo imutável?** Pela aplicação, sim: não há método de alteração nem exclusão. Quem tem acesso direto ao banco ainda pode alterar.

**Por que consulta periódica e não WebSocket?** Cumpre os 5 s com menos estado e sem reconexão.

**E a segurança?** Só uso local, sem login (DB-04). O que existe: HMAC nos dois sentidos, chave fora do repositório, conta mascarada e fora do log.

**Como os testes não falham ao acaso?** Relógio e sorteio são injetados, e a Central só falha ao acaso com `BENEF-001`.

**Como a IA foi usada?** [uso-de-ia.md](uso-de-ia.md): agentes com papéis separados, spec por tarefa e decisão humana a cada passo.
