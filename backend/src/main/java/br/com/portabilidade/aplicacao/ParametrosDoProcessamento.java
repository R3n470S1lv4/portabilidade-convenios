package br.com.portabilidade.aplicacao;

import java.time.Duration;
import java.util.Objects;

/** Com que frequência e quantas operações processar, e por quanto tempo cada uma fica tomada. */
public record ParametrosDoProcessamento(Duration intervalo, int threads, int lote, Duration duracaoDaTomada,
        Duration prazoDeEncerramento) {

    public ParametrosDoProcessamento {
        validarDuracaoPositiva("intervalo", intervalo);
        validarQuantidadePositiva("threads", threads);
        validarQuantidadePositiva("lote", lote);
        validarDuracaoPositiva("duracaoDaTomada", duracaoDaTomada);
        validarDuracaoPositiva("prazoDeEncerramento", prazoDeEncerramento);
    }

    private static void validarQuantidadePositiva(String nomeDoCampo, int quantidade) {
        if (quantidade < 1) {
            throw new ParametrosDoProcessamentoInvalidosException(nomeDoCampo + " deve ser maior que zero");
        }
    }

    private static void validarDuracaoPositiva(String nomeDoCampo, Duration duracao) {
        boolean positiva = Objects.nonNull(duracao) && duracao.compareTo(Duration.ZERO) > 0;
        if (!positiva) {
            throw new ParametrosDoProcessamentoInvalidosException(nomeDoCampo + " deve ser maior que zero");
        }
    }
}
