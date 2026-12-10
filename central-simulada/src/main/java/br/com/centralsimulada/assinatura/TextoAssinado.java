package br.com.centralsimulada.assinatura;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Texto canônico coberto pela assinatura. Campos ausentes (nulos) viram linhas vazias. */
public final class TextoAssinado {

    private TextoAssinado() {
    }

    public static String daRequisicao(String metodo, String caminho, String timestamp, String correlacao,
            String chaveIdempotencia, byte[] corpo) {
        return String.join("\n", "REQ", metodo, caminho, timestamp, correlacao,
                vazioSeAusente(chaveIdempotencia), sha256(corpo));
    }

    public static String daResposta(int codigoHttp, String correlacao, String timestamp, String retryAfter,
            byte[] corpo) {
        return String.join("\n", "RES", String.valueOf(codigoHttp), correlacao, timestamp,
                vazioSeAusente(retryAfter), sha256(corpo));
    }

    private static String vazioSeAusente(String campo) {
        return campo == null ? "" : campo;
    }

    private static String sha256(byte[] corpo) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(corpo));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }
}
