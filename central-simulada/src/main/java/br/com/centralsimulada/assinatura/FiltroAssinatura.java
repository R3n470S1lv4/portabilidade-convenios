package br.com.centralsimulada.assinatura;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.Collections;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Recusa requisições sem assinatura válida e assina as respostas das demais. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class FiltroAssinatura extends OncePerRequestFilter {

    public static final String IDEMPOTENCIA = "Idempotency-Key";

    private static final Logger LOG = LoggerFactory.getLogger(FiltroAssinatura.class);
    private static final String TIMESTAMP = "X-Timestamp";
    private static final String CORRELACAO = "X-Correlacao";
    private static final String ASSINATURA = "X-Assinatura";
    private static final List<String> CABECALHOS_DA_ASSINATURA =
            List.of(TIMESTAMP, CORRELACAO, IDEMPOTENCIA, ASSINATURA);
    // Um pedido comum ocupa menos de 1 KB; a folga permite milhares de parcelas.
    private static final int LIMITE_DO_CORPO = 64 * 1024;
    private static final long TOLERANCIA_SEGUNDOS = 300;

    private final Assinador assinador;
    private final Clock relogio;

    public FiltroAssinatura(Assinador assinador, Clock relogio) {
        this.assinador = assinador;
        this.relogio = relogio;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requisicao, HttpServletResponse resposta, FilterChain cadeia)
            throws IOException {
        if (!cabecalhosValidos(requisicao)) {
            recusar(resposta);
            return;
        }
        byte[] corpo = lerCorpo(requisicao);
        boolean corpoAutentico = corpo.length <= LIMITE_DO_CORPO && assinaturaValida(requisicao, corpo);
        if (!corpoAutentico) {
            recusar(resposta);
            return;
        }

        RespostaRetida retida = new RespostaRetida(resposta);
        executar(cadeia, new RequisicaoComCorpo(requisicao, corpo), retida);
        assinar(retida, requisicao.getHeader(CORRELACAO));
        retida.copyBodyToResponse();
    }

    private static void executar(FilterChain cadeia, RequisicaoComCorpo requisicao, RespostaRetida resposta)
            throws IOException {
        try {
            cadeia.doFilter(requisicao, resposta);
        } catch (ServletException | RuntimeException e) {
            // Tratada aqui para que também o erro inesperado saia assinado.
            LOG.error("Falha inesperada ao atender a requisição", e);
            resposta.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private static void recusar(HttpServletResponse resposta) {
        LOG.warn("Requisição recusada: assinatura ausente ou inválida");
        resposta.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }

    private boolean cabecalhosValidos(HttpServletRequest requisicao) {
        return cabecalhosSemRepeticao(requisicao)
                && StringUtils.isNotBlank(requisicao.getHeader(CORRELACAO))
                && StringUtils.isNotBlank(requisicao.getHeader(ASSINATURA))
                && dentroDaJanela(requisicao.getHeader(TIMESTAMP));
    }

    /** Lê no máximo um byte além do limite, o bastante para saber que ele foi ultrapassado. */
    private static byte[] lerCorpo(HttpServletRequest requisicao) throws IOException {
        return requisicao.getInputStream().readNBytes(LIMITE_DO_CORPO + 1);
    }

    private boolean assinaturaValida(HttpServletRequest requisicao, byte[] corpo) {
        String texto = TextoAssinado.daRequisicao(requisicao.getMethod(), requisicao.getRequestURI(),
                requisicao.getHeader(TIMESTAMP), requisicao.getHeader(CORRELACAO),
                requisicao.getHeader(IDEMPOTENCIA), corpo);
        return assinador.confere(texto, requisicao.getHeader(ASSINATURA));
    }

    // Repetido, o valor lido pelo controller poderia não ser o que foi assinado.
    private static boolean cabecalhosSemRepeticao(HttpServletRequest requisicao) {
        for (String cabecalho : CABECALHOS_DA_ASSINATURA) {
            List<String> valores = Collections.list(requisicao.getHeaders(cabecalho));
            if (valores.size() > 1) {
                return false;
            }
        }
        return true;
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

    private void assinar(RespostaRetida resposta, String correlacao) {
        String timestamp = String.valueOf(agora());
        String texto = TextoAssinado.daResposta(resposta.getStatus(), correlacao, timestamp,
                resposta.getHeader(HttpHeaders.RETRY_AFTER), resposta.getContentAsByteArray());
        resposta.setHeader(CORRELACAO, correlacao);
        resposta.setHeader(TIMESTAMP, timestamp);
        resposta.setHeader(ASSINATURA, assinador.assinar(texto));
    }

    private long agora() {
        return relogio.instant().getEpochSecond();
    }
}
