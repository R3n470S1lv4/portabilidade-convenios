# Portabilidade de Convênios

Plataforma para uma empresa assumir, como nova credora, parcelas de desconto em folha que hoje pertencem a outro credor. O operador registra a autorização do beneficiário, consulta a agenda de descontos, escolhe as parcelas e acompanha a operação até a Central de Convênios confirmar ou rejeitar.

A Central não existe de verdade: este repositório também traz uma, simulada.

> **Só para uso local, com dados fictícios.** Não há login. Só a porta 5173 é acessível, e apenas na própria máquina (`127.0.0.1`).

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

Outros documentos: [uso de IA](docs/uso-de-ia.md) · [roteiro da apresentação](docs/apresentacao.md) · [requisitos](docs/requisitos/requisitos.md) · [arquitetura](docs/arquitetura/arquitetura.md) · [ADRs](docs/arquitetura/adr/ADRs.md)

## Como executar

**Pré-requisitos**: Git, Docker com Compose v2 (no Windows, o Docker Desktop), internet na primeira vez e a porta 5173 livre.

> **Docker 28 ou mais novo é recomendado.** Nos anteriores, outra máquina da rede local poderia alcançar a porta, e não há login.

### 1. Clonar e criar a chave (uma vez)

```bash
git clone https://github.com/R3n470S1lv4/portabilidade-convenios.git
cd portabilidade-convenios
./scripts/gerar-chave.sh
```

O script usa o `openssl` para criar o `.env`, ignorado pelo Git, com a chave que assina as mensagens. Todos os comandos do Docker precisam dele, inclusive para parar.

**No Windows**, em vez do script, crie a chave no PowerShell, na pasta do projeto (substitui um `.env` existente):

```powershell
$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
"CENTRAL_HMAC_SECRET=" + -join ($bytes | ForEach-Object { $_.ToString('x2') }) | Set-Content -Encoding ascii .env
```

Ou copie `.env.example` para `.env` e preencha com um texto aleatório de 32 caracteres ou mais, só com letras e números. Os comandos do Docker são iguais no Windows, mas o passo a passo foi testado só no Linux.

### 2. Subir

```bash
docker compose up --build
```

Abra **http://127.0.0.1:5173**.

### 3. Parar, reiniciar e zerar

Para parar, use `Ctrl+C` no terminal da aplicação. Os demais comandos rodam em outro terminal, na pasta do projeto:

| Para | Comando | Banco | Memória da Central |
|---|---|---|---|
| Parar | `Ctrl+C` ou `docker compose down` | Mantém | **Apaga** |
| Reiniciar só o backend | `docker compose restart backend` | Mantém | Mantém |
| Zerar os dados | `docker compose down -v` e subir de novo | **Apaga** | **Apaga** |

Antes de parar, espere as operações pendentes terminarem: sem a memória da Central, elas podem ficar com falha de integração (ver [limitações](#trade-offs-e-limitações)).

## Roteiro de demonstração

1. Em **Autorizações**, registre `BENEF-CONFIRMA` com o convênio `CONV-A`.
2. Siga o link **Criar operação**, marque parcelas, informe banco `001`, agência `0001`, conta `12345-67` e confirme.
3. No detalhe, veja o status mudar sozinho, em cerca de 10 s, e a trilha de eventos.
4. Repita com `BENEF-REJEITA` e `BENEF-INDISPONIVEL`. Neste, após uns 20 s, aparece o aviso com o botão **Tentar de novo**.

O identificador do beneficiário escolhe o comportamento da Central. Use sempre o convênio `CONV-A`:

| Beneficiário | O que acontece |
|---|---|
| `BENEF-CONFIRMA` | Confirma em cerca de 10 s |
| `BENEF-REJEITA` | Rejeita em cerca de 10 s, com motivo; as parcelas voltam a ficar livres |
| `BENEF-REJEITA-JA` | Recusa já no registro, sem protocolo |
| `BENEF-TIMEOUT` | As 2 primeiras respostas não chegam a tempo; o reenvio recebe o protocolo, sem duplicar |
| `BENEF-INSTAVEL` | Fora do ar nas 2 primeiras chamadas; recupera-se sozinha |
| `BENEF-INDISPONIVEL` | Fora do ar nas 5 tentativas automáticas; **Tentar de novo** resolve |
| `BENEF-LENTO` | Sem decisão por 6 min; aos 5, a plataforma para de consultar e avisa |
| `BENEF-SEM-PARCELAS` | Agenda vazia |
| `BENEF-AGENDA-FORA` | A agenda sempre falha |
| `BENEF-001` | Falhas sorteadas: 10% de atraso, 10% de indisponibilidade, 20% de rejeição. Tem parcelas inelegíveis e de `CONV-B` |

Outros testes: consultar um beneficiário sem autorização; registrar o convênio `CONV-FORA` (sempre falha); reiniciar o backend durante uma operação, com `docker compose restart backend` em outro terminal.

## Como a Central foi simulada

É uma aplicação separada, para que timeout, queda e assinatura ocorram em chamadas HTTP reais. Ela segue o contrato do desafio: aceita a operação com 202 e protocolo, e só decide 8 s depois. Contrato completo em [contrato-central.md](docs/arquitetura/contrato-central.md). Duas adaptações:

- **Assinatura no cabeçalho**, e não no corpo: o corpo não pode conter a assinatura de si mesmo, e `GET` e 204 não têm corpo. O HMAC-SHA256 vale **nos dois sentidos**: uma resposta sem assinatura válida nunca confirma nem rejeita.
- **`Idempotency-Key`**: se a resposta se perde, o reenvio com a mesma chave devolve o mesmo protocolo.

## Decisões de arquitetura

| Decisão | Motivo | Custo aceito |
|---|---|---|
| Hexagonal leve, regras em Java puro | Regras críticas testadas sem Spring nem rede | Interfaces e conversões a mais |
| H2 em arquivo, com JPA e Flyway | Atende ao uso local; trocá-lo exigiria mexer em migrações e testes aprovados | Não é banco de produção |
| Idempotência garantida pelo banco (`UNIQUE`) | Vale para cliques simultâneos e após reinício | Tratar a colisão em nova transação |
| A tabela de operações é a fila de trabalho | Retoma após reinício, sem Kafka nem RabbitMQ | Até 500 ms de atraso e consultas periódicas |
| Status separado do acompanhamento | Falha nossa nunca parece rejeição da Central | Duas informações por operação |
| A tela consulta a cada 2 s | Simples; mudança visível em até 5 s | Mais requisições que um WebSocket |

Alternativas descartadas nos [ADRs](docs/arquitetura/adr/ADRs.md).

## Bibliotecas

| Biblioteca | Por quê |
|---|---|
| Spring Boot 4.1 (Web MVC, Validation, RestClient) | Padrão de mercado; linha estável com suporte |
| Spring Data JPA | Acesso a dados mais comum no mercado Java |
| Flyway | Esquema do banco versionado |
| H2 | Banco embutido; atende ao uso local, e trocá-lo exigiria mexer em migrações e testes aprovados |
| Apache Commons Lang | Checagens de texto sem código manual |
| React 19, TypeScript, Vite | Telas com tipos conferidos e ambiente rápido |
| React Router | Rotas |
| TanStack Query | Estado das consultas e atualização periódica |
| JUnit, AssertJ, Mockito | Testes do Java |
| Vitest, Testing Library, MSW | Testes das telas pelo uso, com a API simulada |

**Sem** Lombok (ganho pequeno: os `record` já bastam) e sem bibliotecas de formulários, estado global ou componentes: não foram necessárias.

## Trade-offs e limitações

- **Sem login** e sem HTTPS: uso local, com dados fictícios.
- **Conta bancária sem criptografia** no H2 local, pois é necessária para reenviar o pedido. Nas telas e na API aparece mascarada.
- **Queda de energia** pode perder as últimas gravações, inclusive uma operação já aceita: o H2 não força a escrita física no disco. Se só o processo do backend morre, nada confirmado se perde.
- **Central em memória**: ao parar, sozinha ou com o resto (`Ctrl+C` ou `docker compose down`), ela esquece os protocolos. O banco fica, e as operações pendentes que já tinham protocolo ficam com falha de integração, sem recuperação. As sem protocolo são reenviadas.
- **Sem a Central não se cria operação**: a elegibilidade é sempre conferida nela.
- **Sem tempo limite nas chamadas da tela**: se o backend aceitar a conexão e não responder, a tela só avisa depois de 60 s, quando o Nginx desiste.
- **Erro inesperado nosso** em uma operação se repete a cada 30 s, sem limite, só com registro no log.
- **Painel sem paginação** e backend em uma só instância.

## Com mais tempo

1. **Login e perfis**, com o operador registrado na trilha.
2. **PostgreSQL**, que também resiste à queda de energia, e CI.
3. **Criptografia da conta** no banco.
4. **Agenda filtrada na própria Central.** O desafio não prevê agenda com convênios não autorizados; tratamos o opt-in como válido só para o convênio informado, e o backend descarta os demais. Melhor seria a Central nem os enviar (ex.: `GET /beneficiarios/{id}/agenda?convenioId=...`), com o nosso filtro como proteção extra.
5. **Revogação do opt-in**.
6. **Métricas e alertas**: falhas da Central e operações paradas.
7. **Tempo limite na tela, paginação** e testes automáticos de ponta a ponta no navegador.

## Para desenvolver

Só para mexer no código; para usar, siga [Como executar](#como-executar). Precisa de Java 17 e Node 24 (24.15 ou mais novo). Os testes não exigem chave nem Docker:

```bash
./mvnw test                            # backend e Central
(cd frontend && npm ci && npm test)    # frontend
```

Para rodar cada aplicação ao programar, com a chave criada e o Compose parado (a porta 5173 é a mesma), use um terminal para cada: `./mvnw -pl central-simulada spring-boot:run`, `./mvnw -pl backend spring-boot:run` e, em `frontend/`, depois do `npm ci`, `npm run dev`. O banco fica em `backend/dados/`, separado do volume do Docker. No Windows, use `.\mvnw.cmd` no lugar de `./mvnw` e um comando por linha no lugar do `&&`.
