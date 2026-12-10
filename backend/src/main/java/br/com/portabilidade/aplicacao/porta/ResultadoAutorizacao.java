package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.autorizacao.Autorizacao;

public sealed interface ResultadoAutorizacao {

    Autorizacao autorizacao();

    record Nova(Autorizacao autorizacao) implements ResultadoAutorizacao {
    }

    record JaExistente(Autorizacao autorizacao) implements ResultadoAutorizacao {
    }
}
