package br.com.portabilidade.infra.central;

import java.time.Duration;
import java.util.Optional;

/** Resposta com a assinatura já conferida. */
record RespostaCentral(int codigo, String retryAfter, byte[] corpo) {

    boolean temCorpo() {
        return corpo.length > 0;
    }

    /** Espera pedida pela Central, se for um número inteiro e positivo de segundos. */
    Optional<Duration> espera() {
        try {
            int segundos = Integer.parseInt(retryAfter);
            return segundos > 0 ? Optional.of(Duration.ofSeconds(segundos)) : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
