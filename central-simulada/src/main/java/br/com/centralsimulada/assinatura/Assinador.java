package br.com.centralsimulada.assinatura;

import br.com.centralsimulada.config.ChaveAssinatura;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Objects;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class Assinador {

    private static final String ALGORITMO = "HmacSHA256";

    private final ChaveAssinatura chave;

    public Assinador(ChaveAssinatura chave) {
        this.chave = chave;
    }

    public String assinar(String texto) {
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            mac.init(new SecretKeySpec(chave.bytes(), ALGORITMO));
            return HexFormat.of().formatHex(mac.doFinal(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(ALGORITMO + " indisponível", e);
        }
    }

    public boolean confere(String texto, String assinatura) {
        // MessageDigest.isEqual compara em tempo constante, para não revelar o ponto da diferença.
        return Objects.nonNull(assinatura) && MessageDigest.isEqual(
                assinar(texto).getBytes(StandardCharsets.UTF_8), assinatura.getBytes(StandardCharsets.UTF_8));
    }
}
