package br.com.centralsimulada.assinatura;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.Collections;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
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
        byte[] corpo = requisicao.getInputStream().readAllBytes();
        if (!autentica(requisicao, corpo)) {
            LOG.warn("Requisição recusada: assinatura ausente ou inválida");
            resposta.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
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

    private boolean autentica(HttpServletRequest requisicao, byte[] corpo) {
        String timestamp = requisicao.getHeader(TIMESTAMP);
        String correlacao = requisicao.getHeader(CORRELACAO);
        if (temCabecalhoRepetido(requisicao) || !StringUtils.hasText(correlacao) || !dentroDaJanela(timestamp)) {
            return false;
        }
        String texto = TextoAssinado.daRequisicao(requisicao.getMethod(), requisicao.getRequestURI(), timestamp,
                correlacao, requisicao.getHeader(IDEMPOTENCIA), corpo);
        return assinador.confere(texto, requisicao.getHeader(ASSINATURA));
    }

    // Repetido, o valor lido pelo controller poderia não ser o que foi assinado.
    private static boolean temCabecalhoRepetido(HttpServletRequest requisicao) {
        return CABECALHOS_DA_ASSINATURA.stream()
                .anyMatch(cabecalho -> Collections.list(requisicao.getHeaders(cabecalho)).size() > 1);
    }

    private boolean dentroDaJanela(String timestamp) {
        try {
            long enviado = Long.parseLong(timestamp);
            long agora = agora();
            return enviado >= agora - TOLERANCIA_SEGUNDOS && enviado <= agora + TOLERANCIA_SEGUNDOS;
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
