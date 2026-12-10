package br.com.centralsimulada.falha;

import java.time.Duration;
import org.springframework.stereotype.Component;

@Component
class EsperaReal implements Espera {

    @Override
    public void aguardar(Duration duracao) {
        try {
            Thread.sleep(duracao.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
