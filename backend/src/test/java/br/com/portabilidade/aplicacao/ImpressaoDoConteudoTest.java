package br.com.portabilidade.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ImpressaoDoConteudoTest {

    private static final ContaRecebimento CONTA = new ContaRecebimento("001", "0001", "98765-4");
    private static final String ORIGINAL = impressao("BENEF-001", List.of("P01", "P02"), CONTA);

    @Test
    void ehUmSha256EmHexadecimal() {
        assertThat(ORIGINAL).matches("[0-9a-f]{64}");
    }

    @Test
    void naoDependeDaChaveNemDaOrdemDasParcelas() {
        assertThat(impressao("BENEF-001", List.of("P02", "P01"), CONTA)).isEqualTo(ORIGINAL);
    }

    @Test
    void mudaComQualquerCampo() {
        assertThat(List.of(
                impressao("BENEF-002", List.of("P01", "P02"), CONTA),
                impressao("BENEF-001", List.of("P01"), CONTA),
                impressao("BENEF-001", List.of("P01", "P02"), new ContaRecebimento("002", "0001", "98765-4")),
                impressao("BENEF-001", List.of("P01", "P02"), new ContaRecebimento("001", "0002", "98765-4")),
                impressao("BENEF-001", List.of("P01", "P02"), new ContaRecebimento("001", "0001", "98765-5"))))
                .doesNotContain(ORIGINAL)
                .doesNotHaveDuplicates();
    }

    @Test
    void camposVizinhosNaoSeConfundem() {
        assertThat(impressao("BENEF-001", List.of("P01"), new ContaRecebimento("1", "23", "4")))
                .isNotEqualTo(impressao("BENEF-001", List.of("P01"), new ContaRecebimento("12", "3", "4")));
    }

    private static String impressao(String beneficiarioId, List<String> parcelaIds, ContaRecebimento conta) {
        return ImpressaoDoConteudo.calcular(
                new PedidoDeOperacao(UUID.randomUUID(), beneficiarioId, parcelaIds, conta));
    }
}
