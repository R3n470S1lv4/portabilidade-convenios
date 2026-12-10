# Decisões de arquitetura (ADRs)

**ADR-01 Central simulada como aplicação separada.** Motivo: timeout, queda e assinatura acontecem em uma chamada HTTP real, como seria em produção. Descartado: endpoints no backend (integração "de mentira") e WireMock avulso (difícil ter estado, assinatura e atraso na decisão). Custo: um processo a mais para subir.

**ADR-02 Hexagonal leve.** Domínio em Java puro, portas para Central e banco. Motivo: regras críticas testáveis sem Spring nem rede. Descartado: camadas simples com entidades anêmicas e módulos Maven por camada (excesso). Custo: algumas interfaces e mapeamentos.

**ADR-03 H2 em arquivo, com JdbcClient e Flyway.** Motivo: sobrevive a reinício e o avaliador não instala nada (não há Docker na máquina de desenvolvimento). SQL explícito deixa visíveis a atualização condicional e a trilha só de inclusão, sem duplicar o agregado em entidades JPA. Descartado: PostgreSQL (exige instalação) e JPA (dirty checking pode alterar sem querer). Custo: H2 não é banco de produção; a troca fica restrita a `infra/persistencia`. O banco é embutido, sem porta de rede nem console.

**ADR-04 Idempotência garantida pelo banco.** A tela gera um UUID por intenção (`Idempotency-Key`); `UNIQUE` na chave e na reserva da parcela decidem as corridas; a chave segue até a Central. Descartado: travas em memória (perdem-se no reinício) e deduplicação por conteúdo (impediria repetir pedido legítimo após rejeição).

**ADR-05 Banco como fila, com processador agendado.** A operação gravada já é o trabalho pendente; nada se perde se o processo cair. Cada execução toma a operação por 30 s (atualização condicional por `versao`), chama a Central fora de transação e grava o resultado. Descartado: Kafka/RabbitMQ (infra demais), `@Async`/Spring Retry (perdem o estado no reinício). Custo: atraso de até 500 ms e consultas periódicas ao banco.

**ADR-06 `status` separado de `situacaoAcompanhamento`.** Atende DB-01: falha nossa nunca se confunde com decisão da Central. "Tentar de novo" faz **uma** chamada imediata: falhou, o aviso volta na hora; respondeu, o ciclo automático recomeça. Descartado: novo ciclo de 5 tentativas (até 40 s em "Tentando...").

**ADR-07 HMAC em cabeçalhos, sobre texto canônico.** Cobre método, caminho, hora, correlação, chave e corpo; vale para GET e 204. A correlação impede reaproveitar resposta de outra chamada. Descartado: campo no corpo (circular e não cobre GET) e certificado digital (fora do escopo). O código é duplicado de propósito nas duas aplicações.

**ADR-08 Tela atualiza por consulta periódica (2 s).** Motivo: simples e cumpre os 5 s. Descartado: SSE/WebSocket (mais estado e reconexão, sem ganho aqui).

**ADR-09 Elegibilidade e valores sempre da Central.** No pedido, o backend consulta a agenda de novo; não confia em valores vindos da tela. Descartado: usar a última agenda exibida (poderia estar velha ou adulterada). Custo: sem Central, não se cria operação.

**ADR-10 Cenários do simulador por identificador.** Ex.: `BENEF-REJEITA` sempre rejeita. Descartado: painel ou endpoint de controle (mais código e porta aberta). `BENEF-001` mantém falhas aleatórias.

**ADR-11 Versões.** Java 17 (a instalada); Spring Boot 4.1.x, por ser a linha suportada mais estável (3.5 perdeu o suporte gratuito e a 4.2.0 acabou de sair). Frontend: React Router (rotas), TanStack Query (cache e consulta periódica), Vitest, Testing Library e MSW (testes). Sem biblioteca de formulários, de estado global ou de componentes: não são necessárias.
