package br.com.portabilidade.dominio.operacao;

import java.time.Duration;
import java.util.Objects;
import org.apache.commons.lang3.ObjectUtils;

/** Quanto esperar entre as chamadas à Central e quando parar de chamá-la sozinho. */
public record PoliticaAcompanhamento(int limiteDeFalhas, Duration esperaInicialEntreFalhas,
        Duration esperaInicialDePendente, Duration esperaMaximaDePendente, Duration esperaMaximaPedida,
        Duration duracaoMaxima) {

    public PoliticaAcompanhamento {
        validarLimiteDeFalhas(limiteDeFalhas);
        validarDuracaoPositiva("esperaInicialEntreFalhas", esperaInicialEntreFalhas);
        validarDuracaoPositiva("esperaInicialDePendente", esperaInicialDePendente);
        validarDuracaoPositiva("esperaMaximaDePendente", esperaMaximaDePendente);
        validarDuracaoPositiva("esperaMaximaPedida", esperaMaximaPedida);
        validarDuracaoPositiva("duracaoMaxima", duracaoMaxima);
        validarEsperaMaximaDePendente(esperaInicialDePendente, esperaMaximaDePendente);
    }

    public static PoliticaAcompanhamento padrao() {
        int limiteDeFalhas = 5;
        Duration esperaInicialEntreFalhas = Duration.ofSeconds(1);
        Duration esperaInicialDePendente = Duration.ofSeconds(2);
        Duration esperaMaximaDePendente = Duration.ofSeconds(30);
        Duration esperaMaximaPedida = Duration.ofMinutes(1);
        Duration duracaoMaxima = Duration.ofMinutes(5);
        return new PoliticaAcompanhamento(limiteDeFalhas, esperaInicialEntreFalhas, esperaInicialDePendente,
                esperaMaximaDePendente, esperaMaximaPedida, duracaoMaxima);
    }

    public boolean atingiuLimiteDeFalhas(int falhasConsecutivas) {
        return falhasConsecutivas >= limiteDeFalhas;
    }

    public boolean atingiuDuracaoMaxima(Duration duracao) {
        return duracao.compareTo(duracaoMaxima) >= 0;
    }

    /** A primeira falha espera o valor inicial, e cada falha seguinte, o dobro da anterior. */
    public Duration calcularEsperaAposFalha(int falhasConsecutivas) {
        Duration espera = esperaInicialEntreFalhas;
        for (int falha = 2; falha <= falhasConsecutivas; falha++) {
            espera = espera.multipliedBy(2);
        }
        return espera;
    }

    /** A primeira consulta pendente espera o valor inicial, e cada seguinte, o dobro da anterior, até o máximo. */
    public Duration calcularEsperaAposPendente(int consultasPendentes) {
        Duration espera = esperaInicialDePendente;
        for (int consulta = 2; consulta <= consultasPendentes; consulta++) {
            espera = ObjectUtils.min(espera.multipliedBy(2), esperaMaximaDePendente);
        }
        return espera;
    }

    /** A Central não pode adiar a próxima consulta além do máximo. */
    public Duration limitarEsperaPedida(Duration pedida) {
        return ObjectUtils.min(pedida, esperaMaximaPedida);
    }

    private static void validarLimiteDeFalhas(int limiteDeFalhas) {
        if (limiteDeFalhas < 1) {
            throw new PoliticaAcompanhamentoInvalidaException("limiteDeFalhas deve ser ao menos 1");
        }
    }

    private static void validarDuracaoPositiva(String nomeDoCampo, Duration duracao) {
        boolean positiva = Objects.nonNull(duracao) && duracao.compareTo(Duration.ZERO) > 0;
        if (!positiva) {
            throw new PoliticaAcompanhamentoInvalidaException(nomeDoCampo + " deve ser maior que zero");
        }
    }

    private static void validarEsperaMaximaDePendente(Duration inicial, Duration maxima) {
        boolean maximaMenorQueInicial = maxima.compareTo(inicial) < 0;
        if (maximaMenorQueInicial) {
            throw new PoliticaAcompanhamentoInvalidaException(
                    "esperaMaximaDePendente não pode ser menor que esperaInicialDePendente");
        }
    }
}
