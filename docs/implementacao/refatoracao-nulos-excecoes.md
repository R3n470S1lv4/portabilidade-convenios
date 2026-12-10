# Refatoração: nulos e exceções

As respostas da API não mudam. Commits: `b42f15d` (nulos) e `607d843` (exceções).

## Nulos
As 28 comparações foram trocadas; nenhuma ficou de fora.

| Troca | Onde |
|---|---|
| `Objects.isNull` / `Objects.nonNull` | Validações do domínio e das portas, e os demais casos |
| `Objects.requireNonNullElse` | `TextoAssinado`, `RequisicaoComCorpo` e `SorteioDeTeste` (`central-simulada`) |
| `ClassUtils.getSimpleName` | `ClienteCentral`: nome da classe de origem, com texto padrão |
| `ExceptionUtils.throwableOfType` | `TratadorDeErros`: substitui o laço que procurava a `SQLException` |

Utilitários descartados por mudarem o comportamento: `ObjectUtils.isEmpty` em `OperacaoRequest` (trocaria a lista vazia por nula) e `Charsets.toCharset` em `RequisicaoComCorpo` (o padrão seria o da máquina, não UTF-8).

## Exceções
Os 30 lançamentos foram trocados. Todas as novas estendem `RuntimeException`.

| Pacote | Exceção | Lançamentos |
|---|---|---|
| `dominio.agenda` | `ParcelaInvalidaException` | 8 |
| | `ElegibilidadeInvalidaException` | 1 |
| `dominio.autorizacao` | `AutorizacaoInvalidaException` | 2 |
| `dominio.operacao` | `SolicitacaoPortabilidadeInvalidaException` | 5 |
| | `SituacaoOperacaoInvalidaException` | 3 |
| | `ParcelaDaOperacaoInvalidaException` | 3 |
| | `ContaRecebimentoInvalidaException` | 1 |
| | `AcompanhamentoInvalidoException` | 1 |
| `aplicacao.porta` | `PedidoPortabilidadeInvalidoException` | 4 |
| | `EsperaInvalidaException` | 1 |
| `infra.central` | `IdentificadorInvalidoException` | 1 |

- **Mensagens**: as mesmas de antes; citam o campo, nunca o valor.
- **Na borda**: nenhuma tem tratador próprio; continuam 500 `ERRO_INTERNO`, pelo tratador geral. No log, que registra só o nome da classe, aparece o nome novo.

## Captura no cliente da Central
`CentralConveniosHttp` captura só `ParcelaInvalidaException`. O teste `defeitoNossoAoConverterAParcelaNaoViraRespostaInesperada` falhou antes da mudança (o defeito virava `FalhaCentralException`) e passa agora.

**502 que viraria 500: nenhum.** O bloco protegido só cria a `Parcela`, e toda recusa dela, inclusive o `ArithmeticException` do arredondamento, sai como `ParcelaInvalidaException`. JSON ilegível e parcela nula são tratados fora do bloco, como antes. Foram incluídos na agenda os casos de três casas decimais e de 14 dígitos inteiros, sem teste nesse nível.

## Correções da revisão
Os quatro apontamentos foram confirmados.

| Item | Situação |
|---|---|
| 1. `Assert.hasText` na rejeição sem motivo | `StringUtils.isBlank` e `SituacaoOperacaoInvalidaException`, própria da `central-simulada`; o teste falhou antes (`c7e0980`) |
| 2. `StringUtils` do Spring | Trocado pelo do Commons em `CentralConveniosHttp` e `FiltroAssinatura`, com o mesmo comportamento (`3a9c08d`) |
| 3. Exceções sem teste | `ParcelaDaOperacaoTest` e `AcompanhamentoTest`. Como o código já estava certo, foram conferidos trocando as exceções: todos falharam (`f5afe7a`) |
| 4. `T-04.md` | Cita `IdentificadorInvalidoException` |

## Testes
`./mvnw test`: `backend` 375 (eram 364) e `central-simulada` 152, todos passando.
