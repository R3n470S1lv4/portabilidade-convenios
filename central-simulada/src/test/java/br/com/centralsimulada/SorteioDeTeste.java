package br.com.centralsimulada;

import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.random.RandomGenerator;

/** Sorteio com resultado escolhido pelo teste. Sem escolha, nenhuma falha é sorteada. */
public class SorteioDeTeste implements RandomGenerator {

    public static final double SEMPRE_FALHA = 0.0;
    public static final double NUNCA_FALHA = 0.999;

    private final Queue<Double> proximos = new ConcurrentLinkedQueue<>();
    private volatile double padrao = NUNCA_FALHA;

    /** Resultados dos próximos sorteios, em ordem; depois deles, volta a valer o resultado fixo. */
    public void proximos(Double... resultados) {
        proximos.addAll(List.of(resultados));
    }

    public void fixar(double resultado) {
        padrao = resultado;
    }

    public void reiniciar() {
        proximos.clear();
        padrao = NUNCA_FALHA;
    }

    @Override
    public double nextDouble() {
        Double proximo = proximos.poll();
        return Objects.requireNonNullElse(proximo, padrao);
    }

    @Override
    public long nextLong() {
        throw new UnsupportedOperationException();
    }
}
