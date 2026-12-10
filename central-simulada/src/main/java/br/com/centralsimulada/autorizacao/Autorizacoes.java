package br.com.centralsimulada.autorizacao;

import br.com.centralsimulada.falha.CentralIndisponivelException;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Component;

@Component
public class Autorizacoes {

    private static final String CONVENIO_FORA = "CONV-FORA";

    private final ConcurrentMap<Par, String> idPorPar = new ConcurrentHashMap<>();

    public Autorizacao autorizar(String beneficiarioId, String convenioId) {
        if (convenioId.equals(CONVENIO_FORA)) {
            throw new CentralIndisponivelException();
        }
        String novoId = UUID.randomUUID().toString();
        String idExistente = idPorPar.putIfAbsent(new Par(beneficiarioId, convenioId), novoId);
        boolean primeiraAutorizacaoDoPar = Objects.isNull(idExistente);
        if (primeiraAutorizacaoDoPar) {
            return Autorizacao.nova(novoId);
        }
        return Autorizacao.existente(idExistente);
    }

    private record Par(String beneficiarioId, String convenioId) {
    }
}
