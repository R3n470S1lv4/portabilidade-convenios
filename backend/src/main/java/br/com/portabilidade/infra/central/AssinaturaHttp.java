package br.com.portabilidade.infra.central;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;

/** Aplica a assinatura do contrato às mensagens HTTP: assina o que sai e confere o que chega. */
class AssinaturaHttp {

    static final String CORRELACAO = "X-Correlacao";

    private static final String TIMESTAMP = "X-Timestamp";
    private static final String ASSINATURA = "X-Assinatura";
    private static final String IDEMPOTENCIA = "Idempotency-Key";
    private static final String AUSENTE = "";
    private static final long TOLERANCIA_SEGUNDOS = 300;

    private final Assinador assinador;
    private final Clock relogio;

    AssinaturaHttp(Assinador assinador, Clock relogio) {
        this.assinador = assinador;
        this.relogio = relogio;
    }

    HttpHeaders cabecalhosPara(RequisicaoCentral requisicao) {
        String timestamp = String.valueOf(agora());
        String correlacao = UUID.randomUUID().toString();
        String texto = TextoAssinado.daRequisicao(requisicao.metodo().name(), requisicao.caminho(), timestamp,
                correlacao, requisicao.chaveIdempotencia(), requisicao.corpo());

        HttpHeaders cabecalhos = new HttpHeaders();
        cabecalhos.set(TIMESTAMP, timestamp);
        cabecalhos.set(CORRELACAO, correlacao);
        cabecalhos.set(ASSINATURA, assinador.assinar(texto));
        if (requisicao.temChaveIdempotencia()) {
            cabecalhos.set(IDEMPOTENCIA, requisicao.chaveIdempotencia());
        }
        return cabecalhos;
    }

    boolean respostaAutentica(int codigo, HttpHeaders cabecalhos, byte[] corpo, String correlacaoEnviada) {
        String timestamp = valorUnico(cabecalhos, TIMESTAMP);
        String correlacao = valorUnico(cabecalhos, CORRELACAO);
        String assinatura = valorUnico(cabecalhos, ASSINATURA);
        String retryAfter = retryAfter(cabecalhos);

        boolean respondeAEstaChamada = correlacao.equals(correlacaoEnviada);
        String texto = TextoAssinado.daResposta(codigo, correlacao, timestamp, retryAfter, corpo);
        return respondeAEstaChamada && dentroDaJanela(timestamp) && assinador.confere(texto, assinatura);
    }

    static String retryAfter(HttpHeaders cabecalhos) {
        return valorUnico(cabecalhos, HttpHeaders.RETRY_AFTER);
    }

    // Um cabeçalho repetido é ambíguo: não se sabe qual valor foi assinado. Vale como ausente.
    private static String valorUnico(HttpHeaders cabecalhos, String nome) {
        List<String> valores = cabecalhos.getOrEmpty(nome);
        return valores.size() == 1 ? valores.get(0) : AUSENTE;
    }

    private boolean dentroDaJanela(String timestamp) {
        try {
            long enviado = Long.parseLong(timestamp);
            long agora = agora();
            long maisAntigoAceito = agora - TOLERANCIA_SEGUNDOS;
            long maisRecenteAceito = agora + TOLERANCIA_SEGUNDOS;
            return maisAntigoAceito <= enviado && enviado <= maisRecenteAceito;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private long agora() {
        return relogio.instant().getEpochSecond();
    }
}
