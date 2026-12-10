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

    String beneficiarioId() {
        return pedido.beneficiarioId();
    }

    boolean temConteudo(PedidoPortabilidade outro) {
        return pedido.equals(outro);
    }

    /** Vazio quando continua pendente e isso já foi informado em uma consulta anterior. */
    public Optional<SituacaoOperacao> consultar(Instant agora) {
        if (jaFoiDecidida(agora)) {
            return Optional.of(decisao);
        }
        boolean primeiraConsultaPendente = registrarPrimeiraConsultaPendente();
        if (primeiraConsultaPendente) {
            return Optional.of(SituacaoOperacao.pendente());
        }
        return Optional.empty();
    }

    private boolean jaFoiDecidida(Instant agora) {
        boolean aindaAguardaDecisao = agora.isBefore(decididaEm);
        return !aindaAguardaDecisao;
    }

    /** Devolve verdadeiro apenas na primeira chamada, mesmo com consultas simultâneas. */
    private boolean registrarPrimeiraConsultaPendente() {
        return pendenciaInformada.compareAndSet(false, true);
    }
}
