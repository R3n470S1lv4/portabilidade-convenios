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
        boolean primeiraAutorizacaoDoPar = idExistente == null;
        if (primeiraAutorizacaoDoPar) {
            return Autorizacao.nova(novoId);
        }
        return Autorizacao.existente(idExistente);
    }

    private record Par(String beneficiarioId, String convenioId) {
    }
}
