package br.com.centralsimulada.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.Assert;

@ConfigurationProperties("simulador")
public record SimuladorProperties(
        @DefaultValue("8s") Duration atrasoDecisao,
        @DefaultValue("8s") Duration atrasoResposta,
        @DefaultValue Falhas falhas) {

    /** Probabilidades do modo padrão, de 0 (nunca) a 1 (sempre). */
    public record Falhas(
            @DefaultValue("0.10") double indisponibilidade,
            @DefaultValue("0.10") double atraso,
            @DefaultValue("0.20") double rejeicao) {

        public Falhas {
            exigirProbabilidade("indisponibilidade", indisponibilidade);
            exigirProbabilidade("atraso", atraso);
            exigirProbabilidade("rejeicao", rejeicao);
            // As duas são alternativas do mesmo sorteio.
            exigirProbabilidade("indisponibilidade + atraso", indisponibilidade + atraso);
        }

        private static void exigirProbabilidade(String nome, double valor) {
            boolean entreZeroEUm = 0 <= valor && valor <= 1;
            Assert.isTrue(entreZeroEUm, () -> "simulador.falhas: " + nome + " deve estar entre 0 e 1");
        }
    }
}
