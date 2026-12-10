package br.com.portabilidade.aplicacao;

import java.util.List;

/** Ao menos uma das parcelas pedidas não pode ser portada; por isso, nenhuma é. */
public class ParcelasInelegiveisException extends RuntimeException {

    // transient: a exceção é serializável e o record não; ela nunca é serializada.
    private final transient List<ParcelaRecusada> recusadas;

    public ParcelasInelegiveisException(List<ParcelaRecusada> recusadas) {
        super("há parcelas inelegíveis no pedido");
        this.recusadas = List.copyOf(recusadas);
    }

    public List<ParcelaRecusada> recusadas() {
        return recusadas;
    }
}
