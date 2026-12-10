package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.MotivoRejeicao;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.PoliticaAcompanhamento;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import java.time.Instant;

public sealed interface ResultadoRegistro extends ResultadoDaChamada {

    record Aceito(String protocolo) implements ResultadoRegistro {

        @Override
        public void aplicarEm(OperacaoPortabilidade operacao, PoliticaAcompanhamento politica, Instant agora) {
            operacao.registrarProtocolo(protocolo, politica, agora);
        }
    }

    record Recusado(MotivoRejeicao motivo) implements ResultadoRegistro {

        @Override
        public void aplicarEm(OperacaoPortabilidade operacao, PoliticaAcompanhamento politica, Instant agora) {
            operacao.rejeitar(motivo, agora);
        }
    }

    record Falha(TipoFalha tipo, String detalhe) implements ResultadoRegistro {

        @Override
        public void aplicarEm(OperacaoPortabilidade operacao, PoliticaAcompanhamento politica, Instant agora) {
            operacao.registrarFalha(tipo, detalhe, politica, agora);
        }
    }
}
