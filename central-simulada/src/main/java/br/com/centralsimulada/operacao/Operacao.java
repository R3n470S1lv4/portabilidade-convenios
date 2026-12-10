package br.com.centralsimulada.operacao;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

public class Operacao {

    private final String protocolo;
    private final PedidoPortabilidade pedido;
    private final SituacaoOperacao decisao;
    private final Instant decididaEm;
    private final AtomicBoolean pendenciaInformada = new AtomicBoolean();

    Operacao(String protocolo, PedidoPortabilidade pedido, SituacaoOperacao decisao, Instant decididaEm) {
        this.protocolo = protocolo;
        this.pedido = pedido;
        this.decisao = decisao;
        this.decididaEm = decididaEm;
    }

    public String protocolo() {
        return protocolo;
    }

    boolean temConteudo(PedidoPortabilidade outro) {
        return pedido.equals(outro);
    }

    /** Vazio quando continua pendente e isso já foi informado em uma consulta anterior. */
    public Optional<SituacaoOperacao> consultar(Instant agora) {
        if (!agora.isBefore(decididaEm)) {
            return Optional.of(decisao);
        }
        return pendenciaInformada.compareAndSet(false, true)
                ? Optional.of(SituacaoOperacao.pendente())
                : Optional.empty();
    }
}
