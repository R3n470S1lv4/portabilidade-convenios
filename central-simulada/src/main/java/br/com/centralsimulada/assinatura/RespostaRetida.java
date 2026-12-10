package br.com.centralsimulada.assinatura;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.util.ContentCachingResponseWrapper;

/**
 * Retém a resposta até ela ser assinada. Os erros viram só o código HTTP: o sendError original faria o contêiner
 * escrever o corpo depois do filtro, e portanto sem assinatura.
 */
class RespostaRetida extends ContentCachingResponseWrapper {

    RespostaRetida(HttpServletResponse resposta) {
        super(resposta);
    }

    @Override
    public void sendError(int codigo) {
        resetBuffer();
        setStatus(codigo);
    }

    @Override
    public void sendError(int codigo, String mensagem) {
        sendError(codigo);
    }
}
