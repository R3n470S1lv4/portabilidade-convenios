package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.TipoFalha;

/** O detalhe é curto e seguro: não traz corpo, chave, assinatura nem conta. */
public class FalhaCentralException extends RuntimeException {

    private final TipoFalha tipo;
    private final String detalhe;

    public FalhaCentralException(TipoFalha tipo, String detalhe) {
        super("Falha na Central: " + tipo + " (" + detalhe + ")");
        this.tipo = tipo;
        this.detalhe = detalhe;
    }

    public TipoFalha tipo() {
        return tipo;
    }

    public String detalhe() {
        return detalhe;
    }
}
