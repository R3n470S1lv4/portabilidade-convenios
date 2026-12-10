package br.com.centralsimulada.assinatura;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class TextoAssinadoTest {

    private static final String CORRELACAO = "11111111-1111-4111-8111-111111111111";
    private static final String SHA256_VAZIO = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
    private static final byte[] SEM_CORPO = new byte[0];

    @Test
    void requisicaoConfereComOExemploDoContrato() {
        byte[] corpo = "{\"beneficiarioId\":\"BENEF-001\",\"convenioId\":\"CONV-A\"}".getBytes(StandardCharsets.UTF_8);

        assertThat(TextoAssinado.daRequisicaoSemIdempotencia("POST", "/autorizacoes", "1700000000", CORRELACAO, corpo))
                .isEqualTo("REQ\nPOST\n/autorizacoes\n1700000000\n" + CORRELACAO + "\n\n"
                        + "c89522cf1c661405a27d8c2ab9832a7627324912f3bd04b590b4bdd1a7b661a6");
    }

    @Test
    void requisicaoIncluiChaveDeIdempotencia() {
        assertThat(TextoAssinado.daRequisicao("GET", "/x", "1", CORRELACAO, "chave-1", SEM_CORPO))
                .isEqualTo("REQ\nGET\n/x\n1\n" + CORRELACAO + "\nchave-1\n" + SHA256_VAZIO);
    }

    @Test
    void respostaSemRetryAfterTemLinhaVazia() {
        assertThat(TextoAssinado.daRespostaSemRetryAfter(200, CORRELACAO, "1700000000", SEM_CORPO))
                .isEqualTo("RES\n200\n" + CORRELACAO + "\n1700000000\n\n" + SHA256_VAZIO);
    }

    @Test
    void respostaIncluiRetryAfter() {
        assertThat(TextoAssinado.daResposta(204, CORRELACAO, "1700000000", "2", SEM_CORPO))
                .isEqualTo("RES\n204\n" + CORRELACAO + "\n1700000000\n2\n" + SHA256_VAZIO);
    }
}
