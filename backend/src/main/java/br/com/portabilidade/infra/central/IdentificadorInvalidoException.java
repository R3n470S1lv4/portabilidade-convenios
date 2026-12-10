package br.com.portabilidade.infra.central;

/** O identificador mudaria o caminho chamado na Central. */
class IdentificadorInvalidoException extends RuntimeException {

    IdentificadorInvalidoException(String mensagem) {
        super(mensagem);
    }
}
