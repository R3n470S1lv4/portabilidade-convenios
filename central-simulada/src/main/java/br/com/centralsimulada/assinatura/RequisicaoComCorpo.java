package br.com.centralsimulada.assinatura;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Devolve o corpo já lido na verificação da assinatura, que o fluxo original só entrega uma vez. */
class RequisicaoComCorpo extends HttpServletRequestWrapper {

    private final byte[] corpo;

    RequisicaoComCorpo(HttpServletRequest requisicao, byte[] corpo) {
        super(requisicao);
        this.corpo = corpo;
    }

    @Override
    public ServletInputStream getInputStream() {
        ByteArrayInputStream bytes = new ByteArrayInputStream(corpo);
        return new ServletInputStream() {
            @Override
            public int read() {
                return bytes.read();
            }

            @Override
            public int read(byte[] destino, int inicio, int tamanho) {
                return bytes.read(destino, inicio, tamanho);
            }

            @Override
            public boolean isFinished() {
                return bytes.available() == 0;
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setReadListener(ReadListener ouvinte) {
                throw new UnsupportedOperationException();
            }
        };
    }

    @Override
    public BufferedReader getReader() {
        String nomeDaCodificacao = Objects.requireNonNullElse(getCharacterEncoding(), StandardCharsets.UTF_8.name());
        Charset codificacao = Charset.forName(nomeDaCodificacao);
        return new BufferedReader(new InputStreamReader(getInputStream(), codificacao));
    }
}
