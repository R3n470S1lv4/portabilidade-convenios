# Requisitos: Plataforma de Portabilidade de Convênios

Fonte: PDF "Desafio Técnico — Desenvolvedor(a) Fullstack (React + Java)", mantido fora do repositório.
Situação: **pronto para a arquitetura**. As 4 dúvidas bloqueantes foram decididas pelo usuário (seção 8).

Como ler: **[PDF]** é exigência do desafio. **[DB-xx]** é decisão do usuário (seção 8). **[P-xx]** é premissa nossa, que pode ser trocada. Os números de tempo e tentativa são premissas.

## 1. Problema e objetivo

Uma empresa quer assumir, como nova credora, parcelas de desconto em folha que hoje pertencem a outro credor. Para isso depende de um sistema externo, a Central de Convênios, que pode demorar, falhar ou rejeitar o pedido.

A solução deve conduzir esse processo da autorização do beneficiário até a troca da conta de recebimento, sem duplicar operações e com histórico confiável. Como a Central real não existe, ela também será simulada.

| Ator | Papel |
|---|---|
| Operador | Usuário da empresa credora: registra autorizações, inicia e acompanha operações |
| Beneficiário | Dono dos descontos. Não acessa o sistema; o operador registra a autorização dele [P-01] |
| Central de Convênios | Sistema externo (simulado) que guarda autorizações e agenda e decide as operações |
| Avaliador | Executa o projeto, lê a documentação e conduz o code review |

## 2. Glossário

| Termo | Significado |
|---|---|
| Convênio | Acordo de desconto em folha que origina parcelas |
| Autorização (opt-in) | Consentimento do beneficiário para a consulta da sua agenda, com identificador único |
| Agenda | Lista de descontos futuros do beneficiário, fornecida pela Central |
| Parcela | Um desconto da agenda: identificador, convênio de origem, valor, data de desconto e status |
| Parcela elegível | Parcela que pode ser portada agora (RN-02) |
| Operação de portabilidade | Pedido para transferir uma ou mais parcelas de um beneficiário à nova credora |
| Credor cessionário | A nova credora: a empresa que usa a plataforma |
| Conta de recebimento | Banco, agência e conta onde a nova credora receberá as parcelas |
| Conta solicitada / vigente | Solicitada: informada no pedido, ainda sem valer. Vigente: passou a valer para as parcelas, após a confirmação |
| Protocolo | Identificador que a Central devolve ao aceitar o pedido para análise; não significa confirmação |
| Chave de idempotência | Identificador de uma intenção de operação, repetido em todos os seus reenvios |
| Trilha de eventos | Histórico de uma operação, que só recebe inclusões |
| Falha de integração | Indisponibilidade, timeout ou resposta inesperada da Central. Não é rejeição |
| Rejeição | Decisão de negócio da Central de negar a operação, com motivo |

## 3. Escopo

**Dentro**: os 6 fluxos do desafio (RF-01 a RF-06), o simulador da Central (RF-07), testes dos cenários críticos, README e documentação do uso de IA.

**Fora** (evoluções possíveis):
- Integração com Central real, certificado digital e movimentação de dinheiro.
- Login e perfis de acesso [DB-04].
- Revogação e expiração da autorização; acesso do próprio beneficiário.
- Cancelamento ou desfazimento de operação; confirmação parcial.
- Filtros, relatórios, exportação, notificações por e-mail e aviso ativo (webhook) da Central.
- Implantação em nuvem.

## 4. Requisitos funcionais

Todos são **essenciais**.

### RF-01 Registrar autorização (opt-in) [PDF]
O operador informa beneficiário e convênio; o sistema registra a autorização na Central e exibe seu identificador único.

**Exceções**: campo vazio é recusado com indicação do campo; par já autorizado devolve a autorização existente [P-02]; em falha de integração, nada é dado como autorizado.

- **CA-01.1** Dado um par beneficiário/convênio sem autorização, quando o operador a registra, então vê o identificador único e ela passa a valer.
- **CA-01.2** Dado um par já autorizado, quando é registrado de novo, então o mesmo identificador é exibido e não há segunda autorização.
- **CA-01.3** Dado beneficiário ou convênio vazio ou só com espaços, quando o operador envia, então o campo é apontado e a Central não é chamada.
- **CA-01.4** Dada a Central indisponível, quando o operador registra, então vê mensagem de falha com opção de tentar de novo, e a agenda continua bloqueada.

### RF-02 Consultar agenda de descontos [PDF]
O operador informa o beneficiário e vê as parcelas com valor, data de desconto, convênio de origem, status e indicação de elegibilidade.

**Exceções**: sem autorização, acesso negado; sem parcelas, mensagem própria; falha de integração nunca aparece como agenda vazia.

- **CA-02.1** Dado um beneficiário autorizado com parcelas futuras, quando a agenda é consultada, então cada parcela mostra valor em reais, data, convênio, status e se é elegível.
- **CA-02.2** Dado um beneficiário sem autorização, quando a agenda é consultada, inclusive por chamada direta ao backend, então o acesso é negado com orientação de registrar o opt-in e nenhuma parcela é revelada.
- **CA-02.3** Dada autorização só para CONV-A, quando a agenda traz parcelas de CONV-A e CONV-B, então o backend devolve e a tela exibe só as de CONV-A [DB-03].
- **CA-02.4** Dada uma agenda vazia, quando consultada, então aparece "nenhum desconto futuro encontrado".
- **CA-02.5** Dada a Central em falha, quando a agenda é consultada, então aparece erro de integração com opção de tentar de novo.
- **CA-02.6** Dado CA-02.3, quando o operador registra a autorização para CONV-B e consulta de novo, então vê as parcelas dos dois convênios.
- **CA-02.7** Dada uma agenda só com parcelas de convênios não autorizados, quando consultada, então o resultado é o do CA-02.4, sem revelar que elas existem.

### RF-03 Selecionar parcelas e iniciar operação [PDF]
O operador seleciona parcelas elegíveis, informa a conta de recebimento e confirma. O sistema cria a operação como PENDENTE, com a conta como **solicitada** [DB-02], registra o primeiro evento, envia-a assinada à Central e guarda o protocolo.

**Exceções**: seleção vazia, conta incompleta ou parcela inelegível são recusadas sem criar operação; reenvio devolve a operação existente (RN-04); falha no envio segue o RF-06.

- **CA-03.1** Dadas 2 parcelas elegíveis e conta completa, quando o operador confirma, então uma operação PENDENTE é criada e, após o aceite da Central, seu protocolo é exibido.
- **CA-03.2** Dada seleção vazia ou banco, agência ou conta em branco, quando o operador confirma, então o erro é apontado e nada é criado.
- **CA-03.3** Dada uma parcela inelegível na seleção, quando o pedido chega ao backend, mesmo sem passar pela tela, então é recusado por inteiro, identificando a parcela.
- **CA-03.4** Dado um duplo clique ou reenvio com mesma chave e mesmo conteúdo, inclusive simultâneos, quando processados, então existe uma só operação na plataforma e uma só na Central, e todos recebem o mesmo identificador.
- **CA-03.5** Dada uma chave já usada, quando chega com conteúdo diferente, então é recusada por conflito e a operação original não muda.
- **CA-03.6** Dadas duas operações simultâneas (chaves diferentes) com uma parcela em comum, quando processadas, então só uma é criada e a outra é recusada.
- **CA-03.7** Dado que a Central registrou o pedido mas a resposta se perdeu (timeout), quando a plataforma reenvia, então recebe o mesmo protocolo e não há duplicidade.

### RF-04 Acompanhar confirmação e atualizar conta [PDF]
A plataforma consulta a Central, sem ação do operador, até a decisão final. O operador vê o status em uma lista de operações e no detalhe de cada uma.

Na **confirmação**, a conta solicitada passa a vigente para as parcelas, sem nova chamada à Central [DB-02]. Na **rejeição**, nada muda na conta e as parcelas voltam a poder ser elegíveis (RN-02).

- **CA-04.1** Dada uma operação com protocolo, quando a Central ainda responde pendente (status PENDENTE ou 204), então ela continua PENDENTE e nova consulta é agendada, respeitando `Retry-After` quando enviado.
- **CA-04.2** Dada uma operação PENDENTE, quando a Central confirma, então passa a CONFIRMADA, a conta solicitada passa a vigente para as parcelas, a trilha registra "confirmada" e "conta atualizada" e nenhuma chamada extra é feita à Central.
- **CA-04.3** Dada uma operação PENDENTE, quando a Central rejeita, então passa a REJEITADA com o motivo visível, a conta não passa a vigente, não há evento "conta atualizada" e as parcelas são liberadas.
- **CA-04.4** Dada uma operação CONFIRMADA ou REJEITADA, quando chega outra resposta da Central, então o status não muda e a conta não é atualizada de novo.
- **CA-04.5** Dada a tela aberta em operação PENDENTE, quando o status muda na plataforma, então a tela reflete isso em até 5 s, sem recarregar [P-03].
- **CA-04.6** Dada uma operação PENDENTE, quando a plataforma é reiniciada, então o acompanhamento é retomado sem novo registro na Central [P-04].
- **CA-04.7** Dada uma operação, quando o detalhe é aberto, então mostra só a conta nova, com a situação: "solicitada" se PENDENTE, "vigente" se CONFIRMADA, "não aplicada" se REJEITADA. A conta antiga não é mostrada, pois a Central não a informa.

### RF-05 Painel e trilha de eventos [PDF]
O painel lista todas as operações, da mais recente à mais antiga, com identificador, beneficiário, quantidade e valor total das parcelas, status e data. O detalhe mostra a trilha em ordem cronológica: data e hora, tipo de evento, status anterior e novo (quando muda) e retorno da Central.

Eventos mínimos: operação solicitada; protocolo recebido; falha de integração; tentativas esgotadas; nova tentativa pelo operador; confirmada; rejeitada (com motivo); conta atualizada.

- **CA-05.1** Dada uma operação confirmada, quando o detalhe é aberto, então constam, em ordem, solicitada, protocolo recebido, confirmada e conta atualizada, com data e hora.
- **CA-05.2** Dada uma operação com eventos, quando ocorre outro, então os anteriores permanecem idênticos, e não há função para alterá-los ou apagá-los.
- **CA-05.3** Dadas várias falhas seguidas, quando a trilha é vista, então cada uma aparece com seu tipo (indisponibilidade, timeout, resposta inesperada).
- **CA-05.4** Dada qualquer operação, quando a trilha é vista, então não há chave, assinatura ou conta completa (RN-08).
- **CA-05.5** Dado que não há operações, quando o painel é aberto, então aparece mensagem de lista vazia.

### RF-06 Tratar rejeição e falha de integração [PDF]
O operador distingue "a Central negou" de "não conseguimos falar com a Central" e sabe o que fazer. Esgotadas as tentativas automáticas, a operação **continua PENDENTE**, sinalizada como "com falha de integração", e o operador pode tentar de novo [DB-01].

- **CA-06.1** Dada uma rejeição, quando o operador vê a operação, então lê o motivo da Central ou, se ausente, "motivo não informado".
- **CA-06.2** Dada falha temporária, quando a Central volta antes de se esgotarem as tentativas, então a operação segue sem ação do operador.
- **CA-06.3** Dadas tentativas esgotadas por falha, quando o operador abre a operação, então ela está PENDENTE (nunca REJEITADA), as parcelas seguem reservadas e um aviso visível, sem precisar abrir a trilha, informa:
  1. o problema: "Não conseguimos obter a resposta da Central de Convênios. Sua solicitação está salva, mas ainda não sabemos se foi aceita";
  2. o que fazer: "Você pode tentar novamente agora ou voltar mais tarde. Não é preciso criar outra solicitação";
  3. a data e hora da última tentativa e o botão "Tentar de novo".
- **CA-06.4** Dado CA-06.3, quando o operador tenta de novo, então a mesma operação é retomada: reenvio com a mesma chave se não há protocolo, consulta de status se há.
- **CA-06.7** Dado CA-06.3, quando o operador sai e volta em outro momento, mesmo após reinício da plataforma, então o aviso e o botão continuam lá; no painel, a operação aparece sinalizada.
- **CA-06.8** Dada uma nova tentativa em andamento, quando o operador clica outra vez, então não se inicia outra: o botão fica desabilitado com "Tentando...". Se falhar de novo, o aviso volta com a data e hora atualizadas; se a Central responder, o aviso some.
- **CA-06.9** Dado que a Central responde, mas segue pendente até o fim do acompanhamento automático (RNF-03), quando o operador abre a operação, então o aviso diz "A Central ainda está analisando sua solicitação. Você pode verificar novamente agora ou mais tarde", com o mesmo botão, sem falar em falha.
- **CA-06.5** Dada resposta fora do contrato (status desconhecido, corpo ilegível, protocolo ausente ou assinatura inválida), quando recebida, então é tratada como falha, sem mudar o status.
- **CA-06.6** Dado qualquer erro, quando exibido, então o texto é em português e sem detalhe técnico interno.

### RF-07 Simular a Central de Convênios [PDF]
Simulador que segue o contrato da seção 7, com dados iniciais fictícios.

- **CA-07.1** Dado um registro válido, quando recebido, então responde 202 com protocolo de imediato e a decisão só sai após atraso configurável, em segundos.
- **CA-07.2** Dado o simulador no modo padrão, quando usado, então ocorrem ocasionalmente timeout, indisponibilidade e rejeição.
- **CA-07.3** Dados os cenários documentados no README, quando o avaliador os aciona, então confirmação, rejeição, timeout e indisponibilidade ocorrem de forma previsível, sem depender de sorte [P-05].
- **CA-07.4** Dado o mesmo pedido repetido com a mesma chave, quando recebido, então devolve o mesmo protocolo.
- **CA-07.5** Dada mensagem com assinatura ausente ou inválida, quando recebida, então é recusada e nada é registrado.

## 5. Regras de negócio

- **RN-01 Autorização prévia**: só se consulta a agenda ou se porta parcela de beneficiário e convênio autorizados. A autorização vale só para o convênio informado, e o backend descarta as parcelas de outros convênios devolvidas pela Central [DB-03].
- **RN-02 Elegibilidade**: parcela com status ABERTA, data de desconto posterior a hoje (horário de Brasília), convênio autorizado e fora de operação PENDENTE ou CONFIRMADA. É verificada no momento do pedido [P-06].
- **RN-03 Operação**: tem um beneficiário, ao menos uma parcela sem repetição e uma conta de destino completa. Pode reunir convênios diferentes e é decidida por inteiro [P-07].
- **RN-04 Idempotência**: mesma chave e mesmo conteúdo resultam em uma única operação, na plataforma e na Central; mesma chave com conteúdo diferente é conflito.
- **RN-05 Estados**: só são permitidas PENDENTE → CONFIRMADA e PENDENTE → REJEITADA. Os estados finais não mudam, e só a Central decide: falta de resposta nunca vira rejeição.
- **RN-06 Conta de recebimento**: nasce solicitada e só passa a vigente com a confirmação, uma única vez por operação; na rejeição, nunca [DB-02].
- **RN-07 Trilha imutável**: eventos só são incluídos. Toda mudança de status gera evento; não existe uma sem o outro.
- **RN-08 Dados protegidos**: conta exibida só com os 2 últimos dígitos após o envio [P-08]; segredos nunca aparecem em tela, trilha, log ou erro.
- **RN-09 Valores**: em reais, com 2 casas; o total é a soma exata das parcelas. Parcela `ABERTA` tem valor maior que zero; nos demais status (ex.: `LIQUIDADA`), zero é aceito. Valor negativo é sempre inválido. Parcela inválida torna a resposta da Central uma falha de integração (CA-02.5).

## 6. Requisitos não funcionais

| ID | Requisito | Verificação |
|---|---|---|
| RNF-01 | **Integridade [PDF]**: mensagens trocadas com a Central são assinadas e verificadas nos dois sentidos (simplificado, ex.: HMAC) [P-09] | Mensagem adulterada é recusada por quem recebe (CA-06.5, CA-07.5) |
| RNF-02 | **Idempotência [PDF]** no registro | CA-03.4 a CA-03.7 |
| RNF-03 | **Assincronia com retry e backoff [PDF]**: falha temporária é repetida com espera crescente e limite. Valores configuráveis: timeout de 5 s; 5 tentativas com esperas de 1, 2, 4 e 8 s; consulta de pendente a cada 2 s, dobrando até 30 s, por até 5 min [P-10]. Resposta pendente não conta como falha | Teste mostra espera crescente e parada no limite |
| RNF-04 | **Erros explícitos [PDF]**: indisponibilidade, timeout e resposta inesperada são distinguidos | CA-05.3, CA-06.5 |
| RNF-05 | **Auditoria [PDF]** não sobrescrita e preservada após reinício [P-04] | CA-05.2, CA-04.6 |
| RNF-06 | **Manutenção [PDF]**: código organizado e testável | Code review |
| RNF-07 | **Testes automatizados [PDF]**: ao menos idempotência, falha de integração e transições de estado, com resultado sempre igual (sem falha aleatória) | Suíte executa com o comando do README |
| RNF-08 | **Segredos**: chave de assinatura só por configuração externa, sem valor real no repositório | Revisão do repositório e do histórico |
| RNF-09 | **Dados fictícios**: nenhum CPF, conta ou pessoa real | Revisão dos dados iniciais |

Volume, disponibilidade e tempo de resposta não foram informados; assume-se uso local de demonstração.

## 7. Restrições e entregáveis [PDF]

**Técnicas**: backend em Java; frontend em React (TypeScript recomendado); banco livre; bibliotecas externas permitidas; Central em mock/stub (serviço separado, endpoints no backend ou ferramenta de mock).

**Contrato sugerido da Central** (ponto de partida, pode ser adaptado):

| Operação | Envio | Retorno |
|---|---|---|
| `POST /autorizacoes` | `beneficiarioId`, `convenioId` | 201 com identificador |
| `GET /beneficiarios/{beneficiarioId}/agenda` | (sem corpo) | lista de `parcelaId`, `convenioId`, `valor`, `dataDesconto` (AAAA-MM-DD), `status` ("ABERTA") |
| `POST /operacoes-portabilidade` | `beneficiarioId`, `parcelas[]`, `credorCessionario`, `contaRecebimento{banco, agencia, conta}`, `assinatura` | 202 com `protocolo` |
| `GET /operacoes-portabilidade/{protocolo}` | (sem corpo) | `status` (PENDENTE, CONFIRMADA, REJEITADA) e `motivoRejeicao` (texto ou nulo); se pendente, pode ser 204 com `Retry-After` |

**Lista de entrega**:
- [ ] Repositório público no GitHub, com segredos revisados em todo o histórico, e link enviado no prazo
- [ ] README: instruções de execução (backend, frontend e mock)
- [ ] README: decisões arquiteturais
- [ ] README: bibliotecas externas e justificativas
- [ ] README: como foi feita a simulação/integração com a Central
- [ ] README: trade-offs
- [ ] README: limitação declarada: sem login, só para uso local com dados fictícios [DB-04]
- [ ] README: o que faria com mais tempo
- [ ] Documentação do harness de IA: specs, decisões arquiteturais, prompts e restrições, e resultados que orientaram a implementação. **O "como" a IA foi usada será avaliado**
- [ ] Testes dos cenários críticos passando
- [ ] Preparação para o code review e a apresentação (decisões, trade-offs, evoluções)

## 8. Decisões e premissas

### Decididas pelo usuário

| ID | Pergunta | Decisão | Alternativa descartada |
|---|---|---|---|
| DB-01 | Como fica a operação se a Central não responder? | Continua PENDENTE, com aviso claro e botão "Tentar de novo" (CA-06.3 a CA-06.9) | Criar o status FALHA: vai além do PDF e exige regra para confirmação tardia |
| DB-02 | O que é "atualizar a conta de recebimento"? | Conta solicitada passa a vigente na confirmação, sem chamada extra; só a conta nova é exibida (RF-04, RN-06) | Nova chamada à Central: mais um ponto de falha |
| DB-03 | Qual o alcance da autorização? | Só o convênio informado; o backend filtra os demais (RN-01) | Toda a agenda: exporia convênios não autorizados |
| DB-04 | Haverá login? | Não: uso local, dados fictícios e limitação declarada no README | Login simples: aumentaria o escopo |

**Nota sobre a DB-03**: o desafio não prevê a agenda com convênios não autorizados nem pede o filtro. É interpretação nossa: o opt-in informa o convênio, mas a consulta da agenda não. **Evolução (com mais tempo)**: a Central oferecer a agenda filtrada por convênio (ex.: `GET /beneficiarios/{beneficiarioId}/agenda?convenioId=...`), sem enviar dados não autorizados; o filtro do backend ficaria como proteção extra.

### Não bloqueantes (seguimos com a premissa se não houver objeção)

| ID | Premissa recomendada |
|---|---|
| P-01 | O operador registra o opt-in em nome do beneficiário |
| P-02 | Opt-in repetido devolve o existente, em vez de erro |
| P-03 | A tela atualiza sozinha em até 5 s enquanto a operação está pendente |
| P-04 | Operações e trilha sobrevivem a reinício da plataforma |
| P-05 | O simulador tem falhas ocasionais e também cenários previsíveis para demonstração e testes |
| P-06 | O PDF não define "elegível"; adota-se a RN-02. Parcela rejeitada pode ser tentada de novo em outra operação |
| P-07 | Operação decidida por inteiro (o contrato dá um só status); pode misturar convênios; a credora cessionária é única e configurada |
| P-08 | A conta completa vai só para a Central; nas telas aparece mascarada |
| P-09 | Assinatura nos dois sentidos, embora o contrato só a mostre no registro, pois o PDF fala em "mensagens trocadas" |
| P-10 | Tempos e tentativas do RNF-03, ajustáveis por configuração |
| P-11 | Recusa imediata da Central no registro, com motivo de negócio, vira REJEITADA; recusa técnica (ex.: assinatura) é falha de integração e não é repetida automaticamente |

**A informar pelo usuário** (não impede começar): qual é o prazo de entrega?

## 9. Handoff para o arquiteto

Pontos que pedem decisão de arquitetura:
1. O contrato sugerido **não tem chave de idempotência**: é preciso estendê-lo para cumprir a RN-04 também na Central.
2. Operação gravada e envio à Central não ocorrem juntos: prever queda entre os dois (CA-03.7, CA-04.6).
3. Pedidos simultâneos com a mesma chave ou a mesma parcela (CA-03.4, CA-03.6).
4. Mudança de status e evento da trilha são indivisíveis (RN-07).
5. A resposta 204 não tem corpo, e as consultas GET também não: definir o que é assinado (RNF-01).
6. Testes sem espera real nem sorte (RNF-07, CA-07.3).
7. Sem login [DB-04], os serviços devem ficar acessíveis só na máquina local.

## 10. Rastreabilidade

| Item do PDF | Onde |
|---|---|
| Requisitos funcionais 1 a 6 | RF-01 a RF-06, na mesma ordem |
| Atualização da conta após confirmação | RF-04, RN-06, DB-02 |
| Painel com histórico/trilha | RF-05 |
| Mock da Central | RF-07 |
| Requisitos não funcionais | RNF-01 a RNF-07 |
| Uso de IA, README e entrega | Seção 7 |
