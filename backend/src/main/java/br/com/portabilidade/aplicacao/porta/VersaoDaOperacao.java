package br.com.portabilidade.aplicacao.porta;

import java.util.UUID;

/** Uma operação como estava em certo momento: a versão muda a cada gravação. */
public record VersaoDaOperacao(UUID id, long versao) {

    public VersaoDaOperacao seguinte() {
        return new VersaoDaOperacao(id, versao + 1);
    }
}
