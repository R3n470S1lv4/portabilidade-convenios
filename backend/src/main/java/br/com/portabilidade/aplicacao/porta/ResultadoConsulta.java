package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.MotivoRejeicao;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.PoliticaAcompanhamento;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public sealed interface ResultadoConsulta extends ResultadoDaChamada {

    /** Sem decisão ainda. A Central pode pedir uma espera antes da próxima consulta; zero se não pediu. */
    record Pendente(Duration espera) implements ResultadoConsulta {

        public Pendente {
            boolean esperaInvalida = Objects.isNull(espera) || espera.isNegative();
            if (esperaInvalida) {
                throw new EsperaInvalidaException("espera deve ser zero ou positiva");
            }
        }

        public static Pendente semEspera() {
            return new Pendente(Duration.ZERO);
        }

        public static Pendente comEspera(Duration espera) {
            return new Pendente(espera);
        }

        @Override
        public void aplicarEm(OperacaoPortabilidade operacao, PoliticaAcompanhamento politica, Instant agora) {
            operacao.registrarAindaPendente(espera, politica, agora);
        }
    }

    record Confirmada() implements ResultadoConsulta {

        @Override
        public void aplicarEm(OperacaoPortabilidade operacao, PoliticaAcompanhamento politica, Instant agora) {
            operacao.confirmar(agora);
        }
    }

    record Rejeitada(MotivoRejeicao motivo) implements ResultadoConsulta {

        @Override
        public void aplicarEm(OperacaoPortabilidade operacao, PoliticaAcompanhamento politica, Instant agora) {
            operacao.rejeitar(motivo, agora);
        }
    }

    record Falha(TipoFalha tipo, String detalhe) implements ResultadoConsulta {

        @Override
        public void aplicarEm(OperacaoPortabilidade operacao, PoliticaAcompanhamento politica, Instant agora) {
            operacao.registrarFalha(tipo, detalhe, politica, agora);
        }
    }
}
