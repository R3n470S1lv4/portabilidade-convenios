package br.com.centralsimulada.falha;

import java.time.Duration;

/** Segura a resposta por um tempo. Isolada para os testes não esperarem de verdade. */
public interface Espera {

    void aguardar(Duration duracao);
}
