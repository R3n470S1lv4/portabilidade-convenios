package br.com.portabilidade.infra.central;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.portabilidade.config.ChaveAssinatura;
import br.com.portabilidade.config.ChaveDeTeste;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AssinadorTest {

    private static final String TEXTO_COM_ACENTO = "REQ\nação";

    private final ChaveAssinatura chave = new ChaveAssinatura(ChaveDeTeste.aleatoria(64));
    private final Assinador assinador = new Assinador(chave);

    @Test
    void assinaComHmacSha256EmHexadecimalMinusculo() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(chave.bytes(), "HmacSHA256"));
        byte[] hmac = mac.doFinal(TEXTO_COM_ACENTO.getBytes(StandardCharsets.UTF_8));
        String esperado = HexFormat.of().formatHex(hmac);

        assertThat(assinador.assinar(TEXTO_COM_ACENTO)).isEqualTo(esperado);
    }

    @Test
    void confereSomenteOTextoAssinado() {
        String assinatura = assinador.assinar("texto");

        assertThat(assinador.confere("texto", assinatura)).isTrue();
        assertThat(assinador.confere("texto adulterado", assinatura)).isFalse();
    }

    @Test
    void naoConfereAssinaturaDeOutraChave() {
        Assinador outro = new Assinador(new ChaveAssinatura(ChaveDeTeste.aleatoria(64)));

        assertThat(assinador.confere("texto", outro.assinar("texto"))).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "não é hexadecimal"})
    void naoConfereAssinaturaMalformada(String assinatura) {
        assertThat(assinador.confere("texto", assinatura)).isFalse();
    }
}
