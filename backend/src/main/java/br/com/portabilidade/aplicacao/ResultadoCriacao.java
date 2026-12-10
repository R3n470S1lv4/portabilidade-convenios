package br.com.portabilidade.aplicacao;

import br.com.portabilidade.aplicacao.porta.OperacaoComEventos;

public sealed interface ResultadoCriacao {

    OperacaoComEventos operacao();

    record Nova(OperacaoComEventos operacao) implements ResultadoCriacao {
    }

    record JaExistente(OperacaoComEventos operacao) implements ResultadoCriacao {
    }
}
