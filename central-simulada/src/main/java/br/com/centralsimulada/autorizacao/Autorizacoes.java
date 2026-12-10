package br.com.centralsimulada.autorizacao;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Component;

@Component
public class Autorizacoes {

    private final ConcurrentMap<Par, String> idPorPar = new ConcurrentHashMap<>();

    public Autorizacao autorizar(String beneficiarioId, String convenioId) {
        String novoId = UUID.randomUUID().toString();
        String idExistente = idPorPar.putIfAbsent(new Par(beneficiarioId, convenioId), novoId);
        return idExistente == null ? new Autorizacao(novoId, true) : new Autorizacao(idExistente, false);
    }

    private record Par(String beneficiarioId, String convenioId) {
    }
}
