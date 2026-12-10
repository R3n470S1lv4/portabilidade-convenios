package br.com.portabilidade.infra.central;

import br.com.portabilidade.config.ChaveAssinatura;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

class Assinador {

    private static final String ALGORITMO = "HmacSHA256";

    private final ChaveAssinatura chave;

    Assinador(ChaveAssinatura chave) {
        this.chave = chave;
    }

    String assinar(String texto) {
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            mac.init(new SecretKeySpec(chave.bytes(), ALGORITMO));
            byte[] assinatura = mac.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(assinatura);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(ALGORITMO + " indisponível", e);
        }
    }

    boolean confere(String texto, String assinatura) {
        byte[] esperada = assinar(texto).getBytes(StandardCharsets.UTF_8);
        byte[] recebida = assinatura.getBytes(StandardCharsets.UTF_8);
        // Compara em tempo constante, para não revelar o ponto da diferença.
        return MessageDigest.isEqual(esperada, recebida);
    }
}
