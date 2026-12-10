package br.com.portabilidade.aplicacao.porta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class PedidoPortabilidadeTest {

    private static final UUID CHAVE = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final ContaRecebimento CONTA = new ContaRecebimento("001", "0042", "98765-4");

    @Test
    void toStringNaoRevelaContaNemChave() {
        PedidoPortabilidade pedido = new PedidoPortabilidade(CHAVE, "BENEF-001", List.of("P01"), "CREDORA", CONTA);

        assertThat(pedido.toString())
                .contains("BENEF-001")
                .doesNotContain("0042", "98765-4", CHAVE.toString());
    }

    @Test
    void naoMudaSeAListaOriginalMudar() {
        List<String> parcelas = new ArrayList<>(List.of("P01"));
        PedidoPortabilidade pedido = new PedidoPortabilidade(CHAVE, "BENEF-001", parcelas, "CREDORA", CONTA);

        parcelas.add("P02");

        assertThat(pedido.parcelas()).containsExactly("P01");
    }

    @Test
    void recusaChaveOuContaAusente() {
        UUID semChave = null;
        ContaRecebimento semConta = null;

        assertThatExceptionOfType(PedidoPortabilidadeInvalidoException.class).isThrownBy(
                () -> new PedidoPortabilidade(semChave, "BENEF-001", List.of("P01"), "CREDORA", CONTA));
        assertThatExceptionOfType(PedidoPortabilidadeInvalidoException.class).isThrownBy(
                () -> new PedidoPortabilidade(CHAVE, "BENEF-001", List.of("P01"), "CREDORA", semConta));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void recusaBeneficiarioOuCessionarioAusente(String ausente) {
        assertThatExceptionOfType(PedidoPortabilidadeInvalidoException.class).isThrownBy(
                () -> new PedidoPortabilidade(CHAVE, ausente, List.of("P01"), "CREDORA", CONTA));
        assertThatExceptionOfType(PedidoPortabilidadeInvalidoException.class).isThrownBy(
                () -> new PedidoPortabilidade(CHAVE, "BENEF-001", List.of("P01"), ausente, CONTA));
    }

    @ParameterizedTest
    @NullAndEmptySource
    void recusaListaDeParcelasNulaOuVazia(List<String> semParcelas) {
        assertThatExceptionOfType(PedidoPortabilidadeInvalidoException.class).isThrownBy(
                () -> new PedidoPortabilidade(CHAVE, "BENEF-001", semParcelas, "CREDORA", CONTA));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void recusaParcelaSemIdentificador(String ausente) {
        List<String> parcelas = Arrays.asList("P01", ausente);

        assertThatExceptionOfType(PedidoPortabilidadeInvalidoException.class).isThrownBy(
                () -> new PedidoPortabilidade(CHAVE, "BENEF-001", parcelas, "CREDORA", CONTA));
    }
}
