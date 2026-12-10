package br.com.centralsimulada.config;

import java.nio.charset.StandardCharsets;
import org.apache.commons.lang3.StringUtils;

/** Chave de assinatura HMAC. Não é record porque o toString gerado exibiria o valor. */
public final class ChaveAssinatura {

    private static final int TAMANHO_MINIMO = 32;

    private final byte[] valor;

    public ChaveAssinatura(String valor) {
        if (StringUtils.isBlank(valor) || valor.length() < TAMANHO_MINIMO) {
            throw new IllegalArgumentException(
                    "a chave deve ter pelo menos " + TAMANHO_MINIMO + " caracteres");
        }
        this.valor = valor.getBytes(StandardCharsets.UTF_8);
    }

    public byte[] bytes() {
        return valor.clone();
    }

    @Override
    public String toString() {
        return "ChaveAssinatura[***]";
    }
}
