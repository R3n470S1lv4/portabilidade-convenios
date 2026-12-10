# T-01 Fundação do projeto

**Agente**: dev-java · **Depende de**: nada · **Entrega**: as duas aplicações Java compilam, sobem só na máquina local e exigem a chave por configuração externa.

## Contexto
Plataforma de portabilidade de convênios: `backend/` (a plataforma, porta 8080) conversa com `central-simulada/` (sistema externo fictício, porta 8081). São módulos Maven de um `pom.xml` raiz, **sem código compartilhado entre si**. O frontend virá depois em `frontend/`.

## O que fazer
1. `pom.xml` raiz (agregador, `groupId` `br.com.portabilidade`) e os 2 módulos, com Java 17 e Spring Boot 4.1.x estável (conferido: 4.1.3 existe). Maven Wrapper na raiz. Atenção: o Boot 4 usa Jackson 3 (`tools.jackson`) e starters renomeados (`spring-boot-starter-webmvc`, `-webmvc-test`, `-restclient`, `-flyway`).
2. Pacotes raiz: `br.com.portabilidade` (backend) e `br.com.centralsimulada` (Central). No backend, crie os pacotes só quando houver classe.
3. Dependências do backend: webmvc, validation, data-jpa, flyway, restclient, H2. Da Central: webmvc, validation. Testes: starters de teste. Sem Lombok, Actuator, Security ou DevTools.
4. Configuração dos dois:
   - `server.address: 127.0.0.1` e a porta;
   - `spring.config.import: optional:file:./.env[.properties],optional:file:../.env[.properties]`;
   - erros sem stack trace nem mensagem interna.
5. Backend: H2 em arquivo `jdbc:h2:file:./dados/portabilidade;LOCK_TIMEOUT=5000`, pasta alterável pela variável `PORTABILIDADE_DADOS`; console H2 desligado; Flyway ligado (sem migração ainda). JPA: `spring.jpa.hibernate.ddl-auto: validate` (só o Flyway altera o esquema), `spring.jpa.open-in-view: false` e SQL fora do log (nem `show-sql`, nem valores de parâmetros). Testes com H2 em memória.
6. **Chave** `CENTRAL_HMAC_SECRET`: a aplicação não sobe se ausente, vazia ou com menos de 32 caracteres, com mensagem que diz como resolver. **Não use `@ConfigurationProperties` nem `@Value` com Bean Validation para ela**: o relatório de erro do Spring imprime o valor. Leia do `Environment` em um `@Bean` que devolve um tipo `ChaveAssinatura` com `toString()` mascarado.
7. `.env.example` com `CENTRAL_HMAC_SECRET=` vazio e comentário, e `scripts/gerar-chave.sh`: cria `.env` com chave aleatória (`openssl rand -hex 32`), permissão 600, sem imprimir o valor e sem sobrescrever um existente.
8. `.gitignore`: incluir `dados/`.

## Critérios de aceite e testes previstos
- [ ] `./mvnw test` passa na raiz, sem `.env` e sem variáveis definidas (a chave dos testes é aleatória, gerada em tempo de execução).
- [ ] Teste de contexto nos dois módulos: sobem com chave válida e falham sem chave e com chave curta, sem o valor aparecer na mensagem.
- [ ] Teste: `server.address` é `127.0.0.1`; no backend, `ddl-auto` é `validate` e `open-in-view` é `false`; `ChaveAssinatura.toString()` não revela o valor.
- [ ] `git check-ignore .env dados/x` confirma os dois ignorados.

## Fora
Regras de negócio, endpoints, tabelas, frontend, README.

## Regras comuns
- Branch `feature/portabilidade-convenios`; sem push nem PR. Commits pequenos; relatório em `docs/implementacao/T-01.md`. Não altere `docs/requisitos/`, `docs/arquitetura/` nem `docs/ANDAMENTO.md`.
- TDD. Testes sempre com o mesmo resultado: sem sorte, sem espera real longa, sem depender de ordem.
- Nenhum segredo em código, teste, log, erro ou commit. Não abra o `.env`.
- Se algo do contrato não funcionar, pare e escale em vez de mudá-lo.
