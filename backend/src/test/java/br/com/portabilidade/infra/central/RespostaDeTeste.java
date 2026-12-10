package br.com.portabilidade.infra.central;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

/** Resposta que a Central de teste dará. Nasce correta e assinada; cada método introduz uma diferença. */
final class RespostaDeTeste {

    private enum Assinatura { VALIDA, AUSENTE, DE_OUTRA_CHAVE, REPETIDA }

    private final int codigo;
    private final String corpo;
    private String corpoAssinado;
    private String retryAfter = "";
    private String retryAfterAssinado = "";
    private Duration diferencaDoRelogio = Duration.ZERO;
    private Assinatura assinatura = Assinatura.VALIDA;
    private boolean comCorrelacaoDeOutraChamada;
    private boolean semCorrelacao;
    private boolean semTimestamp;

    private RespostaDeTeste(int codigo, String corpo) {
        this.codigo = codigo;
        this.corpo = corpo;
        this.corpoAssinado = corpo;
    }

    static RespostaDeTeste com(int codigo, String corpo) {
        return new RespostaDeTeste(codigo, corpo);
    }

    static RespostaDeTeste semCorpo(int codigo) {
        return new RespostaDeTeste(codigo, "");
    }

    RespostaDeTeste semAssinatura() {
        assinatura = Assinatura.AUSENTE;
        return this;
    }

    RespostaDeTeste assinadaComOutraChave() {
        assinatura = Assinatura.DE_OUTRA_CHAVE;
        return this;
    }

    RespostaDeTeste comAssinaturaRepetida() {
        assinatura = Assinatura.REPETIDA;
        return this;
    }

    RespostaDeTeste comCorrelacaoDeOutraChamada() {
        comCorrelacaoDeOutraChamada = true;
        return this;
    }

    RespostaDeTeste semCorrelacao() {
        semCorrelacao = true;
        return this;
    }

    RespostaDeTeste semTimestamp() {
        semTimestamp = true;
        return this;
    }

    RespostaDeTeste comRelogioDiferenteEm(Duration diferenca) {
        diferencaDoRelogio = diferenca;
        return this;
    }

    /** A assinatura cobre outro corpo, como se o original tivesse sido trocado no caminho. */
    RespostaDeTeste comCorpoAdulteradoDe(String original) {
        corpoAssinado = original;
        return this;
    }

    RespostaDeTeste comRetryAfter(String valor) {
        retryAfter = valor;
        retryAfterAssinado = valor;
        return this;
    }

    RespostaDeTeste comRetryAfterAdulterado(String valor) {
        retryAfter = valor;
        return this;
    }

    void enviar(TrocaHttp troca, Assinador assinador, Assinador outraChave, long agora) {
        String correlacao = comCorrelacaoDeOutraChamada ? UUID.randomUUID().toString() : troca.correlacao();
        String timestamp = String.valueOf(agora + diferencaDoRelogio.toSeconds());
        String texto = TextoAssinado.daResposta(
                codigo, correlacao, timestamp, retryAfterAssinado, bytes(corpoAssinado));

        if (!semCorrelacao) {
            troca.cabecalho("X-Correlacao", correlacao);
        }
        if (!semTimestamp) {
            troca.cabecalho("X-Timestamp", timestamp);
        }
        if (!retryAfter.isEmpty()) {
            troca.cabecalho("Retry-After", retryAfter);
        }
        switch (assinatura) {
            case VALIDA -> troca.cabecalho("X-Assinatura", assinador.assinar(texto));
            case DE_OUTRA_CHAVE -> troca.cabecalho("X-Assinatura", outraChave.assinar(texto));
            case REPETIDA -> {
                troca.cabecalho("X-Assinatura", assinador.assinar(texto));
                troca.cabecalho("X-Assinatura", assinador.assinar(texto));
            }
            case AUSENTE -> { }
        }
        troca.responder(codigo, bytes(corpo));
    }

    private static byte[] bytes(String texto) {
        return texto.getBytes(StandardCharsets.UTF_8);
    }
}
