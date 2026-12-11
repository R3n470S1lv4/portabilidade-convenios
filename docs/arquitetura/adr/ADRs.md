# Decisões de arquitetura (ADRs)

**ADR-01 Central simulada como aplicação separada.** Motivo: timeout, queda e assinatura acontecem em uma chamada HTTP real, como seria em produção. Descartado: endpoints no backend (integração "de mentira") e WireMock avulso (difícil ter estado, assinatura e atraso na decisão). Custo: um processo a mais para subir.

**ADR-02 Hexagonal leve.** Domínio em Java puro, portas para Central e banco. Motivo: regras críticas testáveis sem Spring nem rede. Descartado: camadas simples com entidades anêmicas e módulos Maven por camada (excesso). Custo: algumas interfaces e o mapeamento entre domínio e entidades JPA.

**ADR-03 H2 em arquivo, com Spring Data JPA e Flyway.** Motivo: o H2 sobrevive a reinício e atende ao uso local, e trocá-lo exigiria mexer em migrações e testes já aprovados; JPA, por decisão do usuário, é o mais comum no mercado. Descartado: PostgreSQL (com o Docker não exigiria instalação, mas traria essa revisão sem ganho no uso local) e `JdbcClient` (escolha inicial; SQL explícito, porém menos usual). Custo: H2 não é banco de produção; mais classes (entidades e mapeamento) e cuidados com o ORM, restritos a `infra/persistencia`. O banco é embutido, sem porta de rede nem console. Regras de uso:
- **Esquema**: Flyway cria; Hibernate valida (`ddl-auto=validate`); `open-in-view=false`.
- **Ids**: tabela com `UNIQUE` de negócio usa `id` automático. Com id atribuído e sem `@Version`, `save()` vira `merge()` e poderia **sobrescrever a reserva de outra operação** sem erro. Em `operacao` (UUID atribuído), `versao` é `Long` nulo até gravar, o que faz o `save()` incluir.
- **Violação de `UNIQUE`**: `saveAndFlush` faz o erro surgir na hora, mas a transação fica perdida; a exceção sai do método transacional e é tratada **fora** dele, com nova leitura em nova transação.
- **`versao` fora do domínio**: carregar, alterar e salvar ocorrem na mesma transação, e assim o `@Version` protege. Entre transações (ADR-05), a versão tomada é comparada explicitamente.
- **Trilha**: `@Immutable` não impede exclusão; por isso o repositório estende `Repository`, e não `JpaRepository`.

**ADR-04 Idempotência garantida pelo banco.** A tela gera um UUID por intenção (`Idempotency-Key`); `UNIQUE` na chave e na reserva da parcela decidem as corridas; a chave segue até a Central. Descartado: travas em memória (perdem-se no reinício) e deduplicação por conteúdo (impediria repetir pedido legítimo após rejeição).

**ADR-05 Banco como fila, com processador agendado.** A operação gravada já é o trabalho pendente; nada se perde se o processo cair. Cada execução toma a operação por 30 s (`UPDATE` condicional com `@Modifying`, que também incrementa `versao`, pois atualização em massa não aciona o `@Version`), chama a Central fora de transação e grava o resultado só se a `versao` ainda for a da tomada. Descartado: Kafka/RabbitMQ (infra demais), `@Async`/Spring Retry (perdem o estado no reinício). Custo: atraso de até 500 ms e consultas periódicas ao banco.

**ADR-06 `status` separado de `situacaoAcompanhamento`.** Atende DB-01: falha nossa nunca se confunde com decisão da Central. "Tentar de novo" faz **uma** chamada imediata: falhou, o aviso volta na hora; respondeu, o ciclo automático recomeça. Descartado: novo ciclo de 5 tentativas (até 40 s em "Tentando...").

**ADR-07 HMAC em cabeçalhos, sobre texto canônico.** Cobre método, caminho, hora, correlação, chave e corpo; vale para GET e 204. A correlação impede reaproveitar resposta de outra chamada. Descartado: campo no corpo (circular e não cobre GET) e certificado digital (fora do escopo). O código é duplicado de propósito nas duas aplicações.

**ADR-08 Tela atualiza por consulta periódica (2 s).** Motivo: simples e cumpre os 5 s. Descartado: SSE/WebSocket (mais estado e reconexão, sem ganho aqui).

**ADR-09 Elegibilidade e valores sempre da Central.** No pedido, o backend consulta a agenda de novo; não confia em valores vindos da tela. Descartado: usar a última agenda exibida (poderia estar velha ou adulterada). Custo: sem Central, não se cria operação.

**ADR-10 Cenários do simulador por identificador.** Ex.: `BENEF-REJEITA` sempre rejeita. Descartado: painel ou endpoint de controle (mais código e porta aberta). `BENEF-001` mantém falhas aleatórias.

**ADR-11 Versões.** Java 17 (a instalada); Spring Boot 4.1.x, por ser a linha suportada mais estável (3.5 perdeu o suporte gratuito e a 4.2.0 acabou de sair). Frontend: React Router (rotas), TanStack Query (cache e consulta periódica), Vitest, Testing Library e MSW (testes). Sem biblioteca de formulários, de estado global ou de componentes: não são necessárias.

**ADR-12 Sem Lombok.** Por decisão do usuário, avaliada na T-05 para trocar o `LoggerFactory` por `@Slf4j`. Motivo: o ganho é pequeno. Só duas classes têm log, cada uma com uma linha de declaração, e os `record` já dispensam getters e construtores escritos à mão em boa parte dos tipos. O custo não compensa: mais uma dependência que gera código na compilação e exige suporte da IDE, além do risco de uso de `@Data` e `@Setter`, que atrapalham em entidades JPA e enfraquecem o domínio ao permitir alterar o estado livremente. Descartado: Lombok só para o `@Slf4j`. Rever se o número de classes com log ou de código repetitivo crescer muito.

**ADR-13 Docker Compose como única forma de subir os serviços.** Por decisão do usuário, que antes o tinha como opcional, `docker compose up --build` sobe as três aplicações. Motivo: um só caminho para explicar e testar, sem instalar Java nem Node. Maven e Node ficam para desenvolver e rodar os testes (seção curta no fim do README). Descartado: manter as duas formas lado a lado (instruções em dobro, com dados separados). O código não muda: endereço, URL da Central e pasta do banco já aceitam variáveis de ambiente. Escolhas:
- **Nginx serve o build do Vite e repassa `/api`.** Descartado: `vite dev` no contêiner (servidor de desenvolvimento) e servir a tela pelo Spring (mudaria o backend). O Nginx **recusa `Host` diferente de `localhost` e `127.0.0.1`**, como o Vite já faz: sem login, um site malicioso poderia apontar o domínio dele para a máquina e usar a API (*DNS rebinding*).
- **Só o frontend publica porta, em `127.0.0.1:5173`** (DB-04). `SERVER_ADDRESS=0.0.0.0` fica apenas no compose, nunca no `application.yml` nem na imagem, para que executar fora dele continue restrito à máquina. Docker 28 ou mais novo é **recomendado**, não exigido: nos anteriores, outra máquina da rede local poderia alcançar a porta, e não há login. O README mantém esse alerta.
- **Chave só na execução**, lida do `.env` pelo compose, com erro claro se faltar. O `.dockerignore` é uma **lista do que entra**: um segredo novo, ou o banco local com contas, fica fora mesmo que ninguém se lembre dele. Descartado: lista do que sai. Custo: a chave fica visível em `docker inspect` e `docker compose config`, para quem já controla o Docker da máquina.
- **H2 em volume nomeado** (ADR-03). Descartado: pasta do projeto montada (permissões diferentes em cada sistema) e PostgreSQL. Custo: os dados ficam fora da pasta do projeto; para zerá-los, `docker compose down -v`.
- **Sem Actuator**: a checagem de saúde só testa se a porta do backend abriu, o que basta para ordenar a subida.

Custo: quem só quer usar precisa do Docker, e parar tudo (`Ctrl+C` ou `down`) apaga a memória da Central; para reiniciar só o backend, `docker compose restart backend`. A entrega foi verificada com Docker na máquina de desenvolvimento (Linux), instalado depois desta decisão.
