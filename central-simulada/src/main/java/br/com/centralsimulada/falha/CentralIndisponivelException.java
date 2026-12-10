package br.com.centralsimulada.falha;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Indisponibilidade simulada. */
@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class CentralIndisponivelException extends RuntimeException {

    public CentralIndisponivelException() {
        super("indisponibilidade simulada");
    }
}
