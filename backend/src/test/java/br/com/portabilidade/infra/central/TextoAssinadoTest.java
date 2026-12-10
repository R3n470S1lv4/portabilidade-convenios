package br.com.portabilidade.infra.central;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class TextoAssinadoTest {

    private static final String CORRELACAO = "11111111-1111-4111-8111-111111111111";
    private static final String SHA256_DE_ZERO_BYTES =
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

    @Test
    void requisicaoConfereComOExemploDoContrato() {
        byte[] corpo = "{\"beneficiarioId\":\"BENEF-001\",\"convenioId\":\"CONV-A\"}".getBytes(StandardCharsets.UTF_8);

        String texto = TextoAssinado.daRequisicao("POST", "/autorizacoes", "1700000000", CORRELACAO, "", corpo);

        assertThat(texto).isEqualTo("""
                REQ
                POST
                /autorizacoes
                1700000000
                11111111-1111-4111-8111-111111111111

                c89522cf1c661405a27d8c2ab9832a7627324912f3bd04b590b4bdd1a7b661a6""");
    }

    @Test
    void requisicaoIncluiAChaveDeIdempotencia() {
        String texto = TextoAssinado.daRequisicao(
                "POST", "/operacoes-portabilidade", "1700000000", CORRELACAO, "chave-1", new byte[0]);

        assertThat(texto.lines().toList().get(5)).isEqualTo("chave-1");
    }

    @Test
    void respostaSemCorpoUsaOHashDeZeroBytes() {
        String texto = TextoAssinado.daResposta(204, CORRELACAO, "1700000000", "7", new byte[0]);

        assertThat(texto).isEqualTo(
                "RES\n204\n" + CORRELACAO + "\n1700000000\n7\n" + SHA256_DE_ZERO_BYTES);
    }
}
