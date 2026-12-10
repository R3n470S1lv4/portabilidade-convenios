package br.com.centralsimulada;

import br.com.centralsimulada.falha.Espera;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Anota as esperas pedidas, sem esperar. Um teste pode agir durante a espera. */
public class EsperaDeTeste implements Espera {

    private static final Runnable NADA = () -> { };

    private final List<Duration> esperas = new CopyOnWriteArrayList<>();
    private volatile Runnable aoEsperar = NADA;

    public List<Duration> esperas() {
        return List.copyOf(esperas);
    }

    /** A ação roda antes de a resposta atrasada sair. */
    public void aoEsperar(Runnable acao) {
        aoEsperar = acao;
    }

    public void reiniciar() {
        esperas.clear();
        aoEsperar = NADA;
    }

    @Override
    public void aguardar(Duration duracao) {
        esperas.add(duracao);
        aoEsperar.run();
    }
}
