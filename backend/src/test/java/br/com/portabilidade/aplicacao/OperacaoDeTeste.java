package br.com.portabilidade.aplicacao;

import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.ParcelaDaOperacao;
import br.com.portabilidade.dominio.operacao.SolicitacaoPortabilidade;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/** Operações fictícias para os testes do processamento. */
public final class OperacaoDeTeste {

    public static final String BENEFICIARIO = "BENEF-001";
    public static final String CREDORA = "CREDORA-DEMO";
    public static final ContaRecebimento CONTA = new ContaRecebimento("001", "0001", "98765-4");

    private OperacaoDeTeste() {
    }

    public static OperacaoPortabilidade nova(UUID chave, Instant criadaEm, String... parcelaIds) {
        List<ParcelaDaOperacao> parcelas = Stream.of(parcelaIds).map(OperacaoDeTeste::parcela).toList();
        SolicitacaoPortabilidade solicitacao = new SolicitacaoPortabilidade(chave, "impressao-de-teste",
                BENEFICIARIO, CREDORA, parcelas, CONTA);
        return OperacaoPortabilidade.solicitar(solicitacao, criadaEm);
    }

    private static ParcelaDaOperacao parcela(String parcelaId) {
        return new ParcelaDaOperacao(parcelaId, "CONV-A", new BigDecimal("150.50"), LocalDate.parse("2030-02-05"));
    }
}
