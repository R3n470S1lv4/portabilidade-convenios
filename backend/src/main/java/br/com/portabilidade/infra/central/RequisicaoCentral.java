package br.com.portabilidade.infra.central;

import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpMethod;

/** Requisição pronta para assinar e enviar. Sem chave de idempotência ou sem corpo, o campo fica vazio. */
record RequisicaoCentral(HttpMethod metodo, URI endereco, String chaveIdempotencia, byte[] corpo) {

    private static final String SEM_CHAVE = "";
    private static final byte[] SEM_CORPO = {};

    static RequisicaoCentral consulta(URI endereco) {
        return new RequisicaoCentral(HttpMethod.GET, endereco, SEM_CHAVE, SEM_CORPO);
    }

    static RequisicaoCentral envio(URI endereco, byte[] corpo) {
        return new RequisicaoCentral(HttpMethod.POST, endereco, SEM_CHAVE, corpo);
    }

    static RequisicaoCentral envioIdempotente(URI endereco, UUID chave, byte[] corpo) {
        return new RequisicaoCentral(HttpMethod.POST, endereco, chave.toString(), corpo);
    }

    String caminho() {
        return endereco.getRawPath();
    }

    boolean temChaveIdempotencia() {
        return !chaveIdempotencia.isEmpty();
    }

    boolean temCorpo() {
        return corpo.length > 0;
    }

    /** Protegido: o gerado pelo record exibiria a chave de idempotência em logs e exceções. */
    @Override
    public String toString() {
        return "RequisicaoCentral[" + metodo + " " + caminho() + "]";
    }
}
