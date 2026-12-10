package br.com.centralsimulada.assinatura;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.centralsimulada.config.ChaveAssinatura;
import br.com.centralsimulada.config.ChaveDeTeste;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class AssinadorTest {

    private static final String TEXTO = "REQ\nação";

    private final ChaveAssinatura chave = new ChaveAssinatura(ChaveDeTeste.aleatoria(64));
    private final Assinador assinador = new Assinador(chave);

    @Test
    void assinaComHmacSha256EmHexadecimalMinusculo() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(chave.bytes(), "HmacSHA256"));
        String esperado = HexFormat.of().formatHex(mac.doFinal(TEXTO.getBytes(StandardCharsets.UTF_8)));

        assertThat(assinador.assinar(TEXTO)).isEqualTo(esperado);
    }

    @Test
    void confereAssinaturaDoMesmoTexto() {
        assertThat(assinador.confere(TEXTO, assinador.assinar(TEXTO))).isTrue();
    }

    @Test
    void naoConfereOutroTextoNemOutraChaveNemAssinaturaAusente() {
        Assinador outro = new Assinador(new ChaveAssinatura(ChaveDeTeste.aleatoria(64)));

        assertThat(assinador.confere(TEXTO + "x", assinador.assinar(TEXTO))).isFalse();
        assertThat(assinador.confere(TEXTO, outro.assinar(TEXTO))).isFalse();
        assertThat(assinador.confere(TEXTO, null)).isFalse();
    }
}
