package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;

/** Operação e a versão em que foi lida, exigida para gravá-la. */
public record OperacaoLida(OperacaoPortabilidade operacao, long versao) {
}
