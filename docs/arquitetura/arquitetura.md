# Arquitetura: Portabilidade de Convênios

Entrada: `docs/requisitos/requisitos.md`. Decisões e trade-offs: `adr/ADRs.md`. Contratos: `contrato-api.md` e `contrato-central.md`. Tarefas: `tarefas/`.

## 1. Visão geral

Três aplicações em um repositório, que sobem com Docker Compose (ADR-13). Só a porta 5173 é acessível, e apenas na máquina local:

```mermaid
flowchart LR
  N[Navegador] -- "127.0.0.1:5173" --> F
  subgraph Docker["Docker Compose (rede interna)"]
    F["frontend<br/>React + TS, servido pelo Nginx"]
    F -- "/api (Nginx)" --> B["backend<br/>Spring Boot, 8080"]
    B -- "HTTP assinado (HMAC)" --> C["central-simulada<br/>Spring Boot, 8081"]
    B --> D[("H2 em arquivo<br/>(volume)")]
  end
```

| Pasta | O que é | Stack |
|---|---|---|
| `backend/` | Plataforma: regras, API, processamento em segundo plano | Java 17, Spring Boot 4.1.x, Spring Data JPA, Flyway, H2 |
| `central-simulada/` | Central de Convênios fictícia, em memória | Java 17, Spring Boot 4.1.x |
| `frontend/` | Telas do operador | React 19, TypeScript, Vite, React Router, TanStack Query; Nginx no Docker |

`backend` e `central-simulada` são módulos Maven de um `pom.xml` raiz e **não compartilham código**: representam empresas diferentes e só têm em comum o contrato.

### Fluxo principal

```mermaid
sequenceDiagram
  participant T as Tela
  participant B as Backend
  participant D as Banco
  participant C as Central
  T->>B: POST /api/operacoes (Idempotency-Key)
  B->>C: GET agenda (confere elegibilidade)
  B->>D: 1 transação: operação + reservas + evento
  B-->>T: 201 PENDENTE
  loop processador (a cada 500 ms, operações vencidas)
    B->>C: sem protocolo: POST operação / com protocolo: GET status
    B->>D: 1 transação: novo estado + evento
  end
  T->>B: GET /api/operacoes/{id} (a cada 2 s, enquanto PENDENTE)
```

A **própria linha da operação é a fila de trabalho** (`proxima_execucao_em`): se o backend cair entre gravar e enviar, o processador retoma ao voltar (CA-03.7, CA-04.6).

## 2. Backend: pacotes

Hexagonal leve; as dependências apontam para dentro (`infra → aplicacao → dominio`).

```
br.com.portabilidade
  dominio/       Java puro, sem Spring
    autorizacao/ Autorizacao
    agenda/      Parcela, PoliticaElegibilidade, MotivoInelegibilidade
    operacao/    OperacaoPortabilidade (agregado), ContaRecebimento, EventoOperacao, enums, PoliticaAcompanhamento
  aplicacao/     casos de uso; porta/ com as interfaces CentralConvenios e Repositorio*
  infra/
    web/         controllers, DTOs, tratamento de erros
    persistencia/ entidades JPA, repositórios Spring Data e adaptadores das portas Repositorio*
    central/     cliente HTTP, assinatura
    processamento/ agendador
    config/
```

## 3. Modelo de domínio

| Elemento | Responsabilidade e invariantes |
|---|---|
| `Autorizacao` | Par beneficiário/convênio, único, com identificador da Central |
| `PoliticaElegibilidade` | RN-02: diz se a parcela é elegível e, se não, o motivo |
| `OperacaoPortabilidade` | Agregado. Guarda status, protocolo e acompanhamento; só muda por métodos de negócio, e **cada método que muda status produz o evento** (RN-05, RN-07) |
| `ContaRecebimento` | Banco, agência e conta; `toString()` mascarado (RN-08) |
| `EventoOperacao` | Item imutável da trilha |

Duas dimensões independentes, para cumprir DB-01 sem criar status novo:

| Dimensão | Valores |
|---|---|
| `status` (decisão da Central) | `PENDENTE` → `CONFIRMADA` ou `REJEITADA` |
| `situacaoAcompanhamento` (nosso processamento) | `AUTOMATICO`, `NOVA_TENTATIVA`, `FALHA_INTEGRACAO`, `EM_ANALISE_PROLONGADA`, `ENCERRADO` |

```mermaid
stateDiagram-v2
  [*] --> AUTOMATICO
  AUTOMATICO --> FALHA_INTEGRACAO: 5 falhas seguidas ou recusa técnica
  AUTOMATICO --> EM_ANALISE_PROLONGADA: 5 min pendente
  FALHA_INTEGRACAO --> NOVA_TENTATIVA: operador
  EM_ANALISE_PROLONGADA --> NOVA_TENTATIVA: operador
  NOVA_TENTATIVA --> FALHA_INTEGRACAO: falhou (1 chamada)
  NOVA_TENTATIVA --> AUTOMATICO: Central respondeu
  AUTOMATICO --> ENCERRADO: decisão final
  NOVA_TENTATIVA --> ENCERRADO: decisão final
```

## 4. Persistência (Spring Data JPA e Flyway)

O Flyway cria o esquema; o Hibernate só o confere (`ddl-auto=validate`). Entidades JPA ficam em `infra/persistencia`, separadas do domínio. Regras de uso: ADR-03.

| Tabela | Pontos importantes |
|---|---|
| `autorizacao` | `id` automático; `UNIQUE (beneficiario_id, convenio_id)` |
| `operacao` | `UNIQUE (chave_idempotencia)`; `impressao_conteudo` (SHA-256); `versao` (`@Version`, concorrência otimista) |
| `operacao_parcela` | Cópia da parcela no momento do pedido |
| `parcela_reservada` | `id` automático; `UNIQUE (beneficiario_id, parcela_id)`: impede a mesma parcela em duas operações. Apagada só na rejeição |
| `evento_operacao` | Só inclusão e leitura: entidade `@Immutable` e repositório sem métodos de exclusão |

Nenhuma transação de banco fica aberta durante chamada à Central.

## 5. Pontos transversais

- **Idempotência e concorrência**: chave gerada pela tela, com unicidade garantida pelo banco; a mesma chave segue até a Central (ADR-04).
- **Falhas da Central**: `INDISPONIBILIDADE`, `TIMEOUT`, `RESPOSTA_INESPERADA`, `RECUSA_TECNICA`. Só uma resposta com assinatura válida pode confirmar ou rejeitar.
- **Segredo**: `CENTRAL_HMAC_SECRET`, por variável de ambiente ou `.env` (ignorado pelo Git). Sem ela, as aplicações não sobem. Nenhum valor no repositório.
- **Sem login [DB-04]**: só a porta do frontend é publicada, e em `127.0.0.1`; o Nginx recusa outro `Host` (ADR-13). Fora do Docker, ao desenvolver, os serviços também só aceitam a própria máquina. Sem CORS, sem Actuator e sem console H2.
- **Tempo e sorte**: `Clock` e `RandomGenerator` injetados; agendador desligado nos testes.

## 6. Rastreabilidade

| Requisito | Tarefas |
|---|---|
| RF-01, RF-02 | T-05, T-10, T-11 |
| RF-03, RNF-02 | T-06, T-11 |
| RF-04 | T-07, T-08, T-12 |
| RF-05, RNF-05 | T-06 a T-09, T-12 |
| RF-06, RNF-03, RNF-04 | T-04, T-07 a T-09, T-13 |
| RF-07 | T-02, T-03 |
| RNF-01, RNF-08 | T-01, T-02, T-04 |
| Entregáveis | T-14, T-15 (Docker), T-16 (só Docker) |

## 7. Riscos e dívidas aceitas

| Item | Tratamento |
|---|---|
| Conta completa fica em texto no H2 local (necessária para reenviar) | Dados fictícios; em produção, criptografar. Declarar no README |
| Central simulada em memória | Se só ela reiniciar, operações pendentes viram "com falha de integração". Declarar no README |
| `POST /api/operacoes` depende da agenda da Central | Sem ela, responde erro e nada é criado; a tela reenvia com a mesma chave |
| Painel sem paginação; uma instância do backend | Aceitável no volume de demonstração |
| Docker anterior ao 28 pode expor a porta à rede local, e não há login | Recomendar 28 ou mais novo, com alerta no README (ADR-13) |
