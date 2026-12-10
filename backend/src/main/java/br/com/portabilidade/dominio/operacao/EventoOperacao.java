package br.com.portabilidade.dominio.operacao;

import java.time.Instant;
import java.util.Optional;

/** Fato da história da operação. Depois de registrado, não muda. */
public final class EventoOperacao {

    private static final TipoFalha SEM_FALHA = null;
    private static final StatusOperacao SEM_STATUS_ANTERIOR = null;
    private static final String SEM_DETALHE = null;

    private final Instant ocorridoEm;
    private final TipoEvento tipo;
    private final TipoFalha tipoFalha;
    private final StatusOperacao statusAnterior;
    private final StatusOperacao statusNovo;
    private final String detalhe;

    private EventoOperacao(Instant ocorridoEm, TipoEvento tipo, StatusOperacao statusInicial) {
        this(ocorridoEm, tipo, SEM_FALHA, SEM_STATUS_ANTERIOR, statusInicial, SEM_DETALHE);
    }

    private EventoOperacao(Instant ocorridoEm, TipoEvento tipo, TipoFalha tipoFalha,
            StatusOperacao statusAnterior, StatusOperacao statusNovo, String detalhe) {
        this.ocorridoEm = ocorridoEm;
        this.tipo = tipo;
        this.tipoFalha = tipoFalha;
        this.statusAnterior = statusAnterior;
        this.statusNovo = statusNovo;
        this.detalhe = detalhe;
    }

    /** Primeiro evento: antes dele a operação não existia, por isso não há status anterior. */
    public static EventoOperacao operacaoSolicitada(Instant ocorridoEm) {
        return new EventoOperacao(ocorridoEm, TipoEvento.OPERACAO_SOLICITADA, StatusOperacao.PENDENTE);
    }

    /** Refaz o evento gravado. O que não se aplica ao tipo do evento vem nulo. */
    public static EventoOperacao reconstruir(Instant ocorridoEm, TipoEvento tipo, TipoFalha tipoFalha,
            StatusOperacao statusAnterior, StatusOperacao statusNovo, String detalhe) {
        return new EventoOperacao(ocorridoEm, tipo, tipoFalha, statusAnterior, statusNovo, detalhe);
    }

    public Instant ocorridoEm() {
        return ocorridoEm;
    }

    public TipoEvento tipo() {
        return tipo;
    }

    public Optional<TipoFalha> tipoFalha() {
        return Optional.ofNullable(tipoFalha);
    }

    public Optional<StatusOperacao> statusAnterior() {
        return Optional.ofNullable(statusAnterior);
    }

    public Optional<StatusOperacao> statusNovo() {
        return Optional.ofNullable(statusNovo);
    }

    public Optional<String> detalhe() {
        return Optional.ofNullable(detalhe);
    }
}
