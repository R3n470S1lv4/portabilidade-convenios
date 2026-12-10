# Portabilidade de Convênios

Plataforma para uma empresa assumir, como nova credora, parcelas de desconto em folha que hoje pertencem a outro credor. O operador registra a autorização do beneficiário, consulta a agenda de descontos, escolhe as parcelas e acompanha a operação até a Central de Convênios confirmar ou rejeitar.

A Central não existe de verdade: este repositório também traz uma, simulada.

> **Só para uso local, com dados fictícios.** Não há login. As aplicações só aceitam conexões da própria máquina (`127.0.0.1`).

```mermaid
flowchart LR
  N[Navegador] --> F["frontend<br/>React + TypeScript<br/>127.0.0.1:5173"]
  F -- "/api (proxy do Vite)" --> B["backend<br/>Spring Boot<br/>127.0.0.1:8080"]
  B -- "HTTP assinado (HMAC)" --> C["central-simulada<br/>Spring Boot<br/>127.0.0.1:8081"]
  B --> D[("H2 em arquivo")]
```

Outros documentos: [uso de IA](docs/uso-de-ia.md) · [roteiro da apresentação](docs/apresentacao.md) · [requisitos](docs/requisitos/requisitos.md) · [arquitetura](docs/arquitetura/arquitetura.md) · [ADRs](docs/arquitetura/adr/ADRs.md)

## Como executar

**Pré-requisitos**: Java 17, Node 24 (24.15 ou mais novo) e internet na primeira vez. O Maven vem pelo `mvnw`; não é preciso instalar banco. As portas 8080, 8081 e 5173 devem estar livres.

### 1. Clonar e criar a chave (uma vez)

```bash
git clone https://github.com/R3n470S1lv4/portabilidade-convenios.git
cd portabilidade-convenios
./scripts/gerar-chave.sh
```

O script usa o `openssl` para criar o `.env`, ignorado pelo Git, com a chave que assina as mensagens. Sem ela, o backend e a Central não sobem.

### 2. Subir, cada comando em um terminal, a partir da raiz

```bash
./mvnw -pl central-simulada spring-boot:run    # Central, 8081
```
```bash
./mvnw -pl backend spring-boot:run             # backend, 8080
```
```bash
cd frontend && npm ci && npm run dev           # frontend, 5173
```

Abra **http://127.0.0.1:5173**. Para encerrar, use `Ctrl+C` em cada terminal.

### Windows

No PowerShell, crie a chave assim (substitui um `.env` existente):

```powershell
$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
"CENTRAL_HMAC_SECRET=" + -join ($bytes | ForEach-Object { $_.ToString('x2') }) | Set-Content -Encoding ascii .env
```

Ou copie `.env.example` para `.env` e preencha com um texto aleatório de 32 caracteres ou mais. Depois, use os comandos acima com `.\mvnw.cmd` no lugar de `./mvnw` e, no frontend, um comando por linha (`cd frontend`, `npm ci`, `npm run dev`). O passo a passo foi testado só no Linux.

### Com Docker (opcional)

Em vez dos passos acima, sem instalar Java nem Node. **Pré-requisito**: Docker 28 ou mais novo, com Compose v2 (nos anteriores, outra máquina da rede local poderia alcançar a porta, e não há login); só a porta 5173 precisa estar livre. Crie a chave (passo 1) e, na raiz:

```bash
docker compose up --build    # sobe tudo em http://127.0.0.1:5173
docker compose down          # para e mantém o banco
docker compose down -v       # para e apaga o banco
```

Todos precisam do `.env`, inclusive para parar. Parar, com `Ctrl+C` ou `down`, apaga a memória da Central: espere as operações pendentes terminarem antes (ver [limitações](#trade-offs-e-limitações)). O banco do Docker fica em um volume próprio, separado dos dados da execução com Maven.

### Testes

```bash
./mvnw test                          # backend e Central
cd frontend && npm ci && npm test    # frontend
```

Não exigem chave nem aplicações no ar.

### Zerar os dados

Pare o backend e a Central, apague a pasta `backend/dados/` e suba os dois de novo. Reinicie **também a Central**, que guarda tudo em memória: assim os cenários recomeçam do zero.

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

Outros testes: consultar um beneficiário sem autorização; registrar o convênio `CONV-FORA` (sempre falha); reiniciar o backend durante uma operação.

## Como a Central foi simulada

É uma aplicação separada, para que timeout, queda e assinatura ocorram em chamadas HTTP reais. Ela segue o contrato do desafio: aceita a operação com 202 e protocolo, e só decide 8 s depois. Contrato completo em [contrato-central.md](docs/arquitetura/contrato-central.md). Duas adaptações:

- **Assinatura no cabeçalho**, e não no corpo: o corpo não pode conter a assinatura de si mesmo, e `GET` e 204 não têm corpo. O HMAC-SHA256 vale **nos dois sentidos**: uma resposta sem assinatura válida nunca confirma nem rejeita.
- **`Idempotency-Key`**: se a resposta se perde, o reenvio com a mesma chave devolve o mesmo protocolo.

## Decisões de arquitetura

| Decisão | Motivo | Custo aceito |
|---|---|---|
| Hexagonal leve, regras em Java puro | Regras críticas testadas sem Spring nem rede | Interfaces e conversões a mais |
| H2 em arquivo, com JPA e Flyway | Nada a instalar | Não é banco de produção |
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
| H2 | Banco embutido, sem instalação |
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
- **Central em memória**: se só ela reiniciar, esquece os protocolos, e as operações pendentes que já tinham protocolo ficam com falha de integração, sem recuperação. As sem protocolo são reenviadas.
- **Sem a Central não se cria operação**: a elegibilidade é sempre conferida nela.
- **Sem tempo limite nas chamadas da tela**: se o backend aceitar a conexão e não responder, a tela espera até ser recarregada.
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
