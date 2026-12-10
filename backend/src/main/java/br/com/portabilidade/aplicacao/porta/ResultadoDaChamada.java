package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.PoliticaAcompanhamento;
import java.time.Instant;

/** O que uma chamada à Central, de registro ou de consulta, muda na operação. */
public sealed interface ResultadoDaChamada permits ResultadoRegistro, ResultadoConsulta {

    void aplicarEm(OperacaoPortabilidade operacao, PoliticaAcompanhamento politica, Instant agora);
}
