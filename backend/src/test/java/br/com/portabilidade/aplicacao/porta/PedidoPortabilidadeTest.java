package br.com.portabilidade.aplicacao.porta;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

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
}
