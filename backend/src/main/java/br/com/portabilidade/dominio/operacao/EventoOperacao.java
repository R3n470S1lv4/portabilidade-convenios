package br.com.portabilidade.dominio.operacao;

import java.time.Instant;
import java.util.Optional;

/** Fato da história da operação. Depois de registrado, não muda. */
public final class EventoOperacao {

    private final Instant ocorridoEm;
    private final TipoEvento tipo;
    private final TipoFalha tipoFalha;
    private final StatusOperacao statusAnterior;
    private final StatusOperacao statusNovo;
    private final String detalhe;

    private EventoOperacao(Instant ocorridoEm, TipoEvento tipo, StatusOperacao statusInicial) {
        this.ocorridoEm = ocorridoEm;
        this.tipo = tipo;
        this.tipoFalha = null;
        this.statusAnterior = null;
        this.statusNovo = statusInicial;
        this.detalhe = null;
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
