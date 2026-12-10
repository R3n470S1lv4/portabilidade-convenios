package br.com.centralsimulada.operacao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.centralsimulada.operacao.PedidoPortabilidade.ContaRecebimento;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PedidoPortabilidadeTest {

    @Test
    void toStringDoPedidoNaoExpoeAConta() {
        ContaRecebimento conta = new ContaRecebimento("999", "8888", "77777-12");
        PedidoPortabilidade pedido = new PedidoPortabilidade("BENEF-001", List.of("P01"), "CREDOR-TESTE", conta);

        assertThat(pedido.toString()).contains("ContaRecebimento[***12]").doesNotContain("77777", "8888", "999");
    }

    // Com 2 dígitos ou menos, mostrar o final exporia a conta inteira.
    @ParameterizedTest
    @CsvSource({"12345-6, ***56", "123, ***23", "12, ***", "1-X, ***", "X, ***"})
    void contaMostraSoOsDoisUltimosDigitos(String numero, String esperado) {
        assertThat(new ContaRecebimento("999", "8888", numero)).hasToString("ContaRecebimento[" + esperado + "]");
    }

    @Test
    void contaAusenteNaoQuebraOToString() {
        assertThat(new ContaRecebimento("999", "8888", null)).hasToString("ContaRecebimento[***]");
    }
}
