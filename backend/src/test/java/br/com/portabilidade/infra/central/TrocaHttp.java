package br.com.portabilidade.infra.central;

import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Uma requisição recebida pela Central de teste e a resposta em preparo. */
final class TrocaHttp {

    private static final int SEM_CORPO = -1;

    private final HttpExchange troca;
    private final byte[] corpo;

    TrocaHttp(HttpExchange troca) {
        this.troca = troca;
        try {
            this.corpo = troca.getRequestBody().readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    String metodo() {
        return troca.getRequestMethod();
    }

    String caminho() {
        return troca.getRequestURI().getRawPath();
    }

    byte[] bytes() {
        return corpo;
    }

    String corpo() {
        return new String(corpo, StandardCharsets.UTF_8);
    }

    List<String> recebidos(String cabecalho) {
        return troca.getRequestHeaders().getOrDefault(cabecalho, List.of());
    }

    String recebido(String cabecalho) {
        return String.join(",", recebidos(cabecalho));
    }

    String correlacao() {
        return recebido("X-Correlacao");
    }

    void cabecalho(String nome, String valor) {
        troca.getResponseHeaders().add(nome, valor);
    }

    void responder(int codigo, byte[] conteudo) {
        try (troca) {
            troca.sendResponseHeaders(codigo, conteudo.length == 0 ? SEM_CORPO : conteudo.length);
            troca.getResponseBody().write(conteudo);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Envia só o começo da resposta, para que o cliente fique esperando o resto. */
    void iniciarResposta(int codigo) {
        try {
            troca.sendResponseHeaders(codigo, 100);
            troca.getResponseBody().write('{');
            troca.getResponseBody().flush();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
