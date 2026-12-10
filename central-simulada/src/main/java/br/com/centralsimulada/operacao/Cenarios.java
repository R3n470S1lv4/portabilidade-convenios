package br.com.centralsimulada.operacao;

import br.com.centralsimulada.config.SimuladorProperties;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.springframework.stereotype.Component;

/** Cenário de cada beneficiário. Só o {@link ModoPadrao} depende de sorteio. */
@Component
class Cenarios {

    static final String MOTIVO_REJEICAO = "Margem consignável insuficiente";

    private final Map<String, Cenario> porBeneficiario;

    Cenarios(SimuladorProperties simulador, RandomGenerator sorteio) {
        this.porBeneficiario = Map.of(
                "BENEF-001", new ModoPadrao(simulador.falhas(), sorteio),
                "BENEF-CONFIRMA", new Confirma(),
                "BENEF-REJEITA", new Rejeita(),
                "BENEF-REJEITA-JA", new RecusaNoRegistro(),
                "BENEF-TIMEOUT", new DemoraAResponder(2),
                "BENEF-INSTAVEL", new FicaIndisponivel(2),
                "BENEF-INDISPONIVEL", new FicaIndisponivel(5),
                "BENEF-LENTO", new DemoraADecidir(Duration.ofMinutes(6)));
    }

    Cenario doBeneficiario(String beneficiarioId) {
        return porBeneficiario.getOrDefault(beneficiarioId, new Confirma());
    }

    private record Confirma() implements Cenario {
    }

    private record Rejeita() implements Cenario {

        @Override
        public SituacaoOperacao decidir() {
            return SituacaoOperacao.rejeitada(MOTIVO_REJEICAO);
        }
    }

    private record RecusaNoRegistro() implements Cenario {

        @Override
        public Optional<String> motivoDaRecusa() {
            return Optional.of(MOTIVO_REJEICAO);
        }
    }

    private record DemoraAResponder(int chamadasAtrasadas) implements Cenario {

        @Override
        public CondicaoDaChamada aoRegistrar(int numeroDaChamada) {
            return numeroDaChamada <= chamadasAtrasadas ? CondicaoDaChamada.ATRASADA : CondicaoDaChamada.NORMAL;
        }
    }

    private record FicaIndisponivel(int chamadasIndisponiveis) implements Cenario {

        @Override
        public CondicaoDaChamada aoRegistrar(int numeroDaChamada) {
            return numeroDaChamada <= chamadasIndisponiveis
                    ? CondicaoDaChamada.INDISPONIVEL
                    : CondicaoDaChamada.NORMAL;
        }
    }

    private record DemoraADecidir(Duration atraso) implements Cenario {

        @Override
        public Duration atrasoDaDecisao(Duration atrasoPadrao) {
            return atraso;
        }
    }
}
