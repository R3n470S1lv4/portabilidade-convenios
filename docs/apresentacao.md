# Roteiro da apresentação

## Preparação
- Na raiz do projeto, com a chave já criada ([README](../README.md#como-executar)): zerar os dados com `docker compose down -v` e subir com `docker compose up --build`.
- Registrar antes o opt-in de `BENEF-CONFIRMA`, `BENEF-REJEITA`, `BENEF-INDISPONIVEL` e `BENEF-LENTO`, todos com `CONV-A`.
- Se quiser mostrar também o aviso de análise prolongada, criar uma operação de `BENEF-LENTO` 5 min antes.

## Demonstração (cerca de 8 min)

| Passo | O que mostrar |
|---|---|
| 1. Consultar `BENEF-REJEITA-JA`, ainda sem opt-in | Acesso negado, com link para autorizar |
| 2. `BENEF-INDISPONIVEL`: criar a operação e deixar correndo | Serve ao passo 5 |
| 3. `BENEF-CONFIRMA`: criar e acompanhar | Status muda sozinho; conta passa a vigente; trilha |
| 4. `BENEF-REJEITA` | Motivo da Central; parcelas voltam a ficar livres |
| 5. Voltar ao `BENEF-INDISPONIVEL` | PENDENTE, nunca rejeitada; trilha com as 5 falhas; **Tentar de novo** |
| 6. Criar uma operação de `BENEF-LENTO`, esperar o protocolo e reiniciar só o backend, em outro terminal: `docker compose restart backend` | Continua pendente, com o mesmo protocolo e a mesma trilha |

No passo 6, **não use `Ctrl+C`**: ele para também a Central, que esquece os protocolos. A tela pode mostrar erro por alguns segundos, até o backend voltar.

## Decisões: defesa e crítica

| Decisão | Defesa | Crítica honesta |
|---|---|---|
| Banco como fila (ADR-05) | Sobrevive a reinício, sem infraestrutura extra | Consulta o banco a cada 500 ms; com muito volume, uma fila de mensagens |
| Idempotência no banco (ADR-04) | O `UNIQUE` decide a corrida; trava em memória se perde no reinício | Colisão exige nova leitura, em outra transação: código mais difícil |
| Falha não é rejeição (ADR-06) | O operador sabe se a Central negou ou se não respondeu | Duas situações por operação; exige explicação |
| Central separada (ADR-01) | Timeout e assinatura são reais | Um processo a mais; memória se perde ao reiniciar |
| Domínio separado do JPA (ADR-02) | Regras testadas em Java puro | Conversões que um CRUD dispensaria |
| H2 (ADR-03) | Atende ao uso local; trocá-lo exigiria mexer em migrações e testes aprovados | Uma queda de energia pode perder as últimas gravações; em produção, PostgreSQL |

## Perguntas prováveis

**Onde está a regra de negócio?** No pacote `dominio`. `PoliticaElegibilidade` decide se a parcela pode ser portada. `OperacaoPortabilidade` só muda por métodos como `confirmar` e `rejeitar`, e cada mudança de status gera o evento da trilha.

**Dois cliques ao mesmo tempo?** A tela trava o segundo. Se os dois passarem, levam a mesma chave: o banco aceita um, e o outro recebe a operação existente.

**E duas pessoas na mesma parcela?** São chaves diferentes; o `UNIQUE` da reserva deixa passar só uma. A outra recebe 422.

**A Central registrou, mas a resposta se perdeu?** O reenvio usa a mesma chave e recebe o mesmo protocolo. É o cenário `BENEF-TIMEOUT`.

**Por que não `@Transactional` em `CriarOperacao` e `ProcessarOperacao`?** Para não prender uma conexão do banco enquanto a Central responde. As transações são curtas, antes e depois da chamada.

**Dois processamentos da mesma operação?** Quem processa a toma por 30 s, e o resultado só é gravado se a versão ainda for a mesma.

**Como funciona o retry?** Timeout de 5 s; 5 tentativas, com esperas de 1, 2, 4 e 8 s. Pendente não é falha: a plataforma consulta de novo por até 5 min, com espera de 2, 4, 8, 16 e 30 s, ou a que a Central pedir no `Retry-After`. A Central simulada pede 2 s; por isso, na demonstração, as consultas são a cada 2 s. Recusa técnica (ex.: assinatura) não se repete.

**Por que a assinatura inclui a correlação?** Para que a resposta de uma chamada não seja aproveitada em outra. O horário (±300 s) limita o reuso, mas não impede repetir a mesma requisição dentro da janela.

**Cai no meio, perde algo?** Se o processo morre, nada confirmado se perde. Perdia até a verificação final, que o matou de propósito: o H2 gravava com atraso. A correção foi `WRITE_DELAY=0`, com teste que mata o processo (`QuedaAbruptaTest`). Se a resposta não chegou à tela, **Tentar de novo** usa a mesma chave e não duplica. Falta a queda de energia, pois o H2 não força a escrita física: uma operação já aceita poderia sumir, e um pedido novo, com outra chave, duplicaria o que a Central já tivesse recebido.

**Por que H2 e JPA?** O H2 atende ao uso local, e trocá-lo exigiria mexer em migrações e testes aprovados; JPA por ser o mais comum. Trocar de banco afeta só `infra/persistencia` e as migrações.

**A trilha é mesmo imutável?** Pela aplicação, sim: não há método de alteração nem exclusão. Quem tem acesso direto ao banco ainda pode alterar.

**Por que consulta periódica e não WebSocket?** Cumpre os 5 s com menos estado e sem reconexão.

**E a segurança?** Só uso local, sem login (DB-04). O que existe: HMAC nos dois sentidos, chave fora do repositório, conta mascarada e fora do log.

**Como os testes não falham ao acaso?** Relógio e sorteio são injetados, e a Central só falha ao acaso com `BENEF-001`.

**Como a IA foi usada?** [uso-de-ia.md](uso-de-ia.md): agentes com papéis separados, spec por tarefa e decisão humana a cada passo. O agente de QA, criado depois das entregas, pode acionar a correção de defeitos críticos sem esperar o OK, com limite de 3 rodadas; a pessoa decide o restante e faz o merge.
