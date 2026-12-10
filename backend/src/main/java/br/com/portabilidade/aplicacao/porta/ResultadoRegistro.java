package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.MotivoRejeicao;
import br.com.portabilidade.dominio.operacao.TipoFalha;

public sealed interface ResultadoRegistro {

    record Aceito(String protocolo) implements ResultadoRegistro {
    }

    record Recusado(MotivoRejeicao motivo) implements ResultadoRegistro {
    }

    record Falha(TipoFalha tipo, String detalhe) implements ResultadoRegistro {
    }
}
