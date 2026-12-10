package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.EventoOperacao;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import java.util.List;

/** Operação com a sua história completa, do evento mais antigo ao mais novo. */
public record OperacaoComEventos(OperacaoPortabilidade operacao, List<EventoOperacao> eventos) {

    public OperacaoComEventos {
        eventos = List.copyOf(eventos);
    }
}
