package br.com.portabilidade.dominio.operacao;

import java.time.Instant;
import java.util.Optional;

/** Fato da história da operação. Depois de registrado, não muda. */
public final class EventoOperacao {

    private static final TipoFalha SEM_FALHA = null;
    private static final StatusOperacao SEM_STATUS_ANTERIOR = null;
    private static final StatusOperacao SEM_STATUS_NOVO = null;
    private static final String SEM_DETALHE = null;
    private static final String MOTIVO_NAO_INFORMADO = "Motivo não informado";

    private final Instant ocorridoEm;
    private final TipoEvento tipo;
    private final TipoFalha tipoFalha;
    private final StatusOperacao statusAnterior;
    private final StatusOperacao statusNovo;
    private final String detalhe;

    private EventoOperacao(Instant ocorridoEm, TipoEvento tipo, StatusOperacao statusInicial) {
        this(ocorridoEm, tipo, SEM_FALHA, SEM_STATUS_ANTERIOR, statusInicial, SEM_DETALHE);
    }

    private EventoOperacao(Instant ocorridoEm, TipoEvento tipo, StatusOperacao statusAnterior,
            StatusOperacao statusNovo, String detalhe) {
        this(ocorridoEm, tipo, SEM_FALHA, statusAnterior, statusNovo, detalhe);
    }

    private EventoOperacao(Instant ocorridoEm, TipoEvento tipo, String detalhe) {
        this(ocorridoEm, tipo, SEM_FALHA, detalhe);
    }

    private EventoOperacao(Instant ocorridoEm, TipoEvento tipo, TipoFalha tipoFalha, String detalhe) {
        this(ocorridoEm, tipo, tipoFalha, SEM_STATUS_ANTERIOR, SEM_STATUS_NOVO, detalhe);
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

    static EventoOperacao protocoloRecebido(Instant ocorridoEm, String protocolo) {
        return new EventoOperacao(ocorridoEm, TipoEvento.PROTOCOLO_RECEBIDO, protocolo);
    }

    static EventoOperacao falhaDeIntegracao(Instant ocorridoEm, TipoFalha tipoFalha, String detalhe) {
        return new EventoOperacao(ocorridoEm, TipoEvento.FALHA_INTEGRACAO, tipoFalha, detalhe);
    }

    static EventoOperacao tentativasEsgotadas(Instant ocorridoEm) {
        return new EventoOperacao(ocorridoEm, TipoEvento.TENTATIVAS_ESGOTADAS, SEM_DETALHE);
    }

    static EventoOperacao acompanhamentoPausado(Instant ocorridoEm) {
        return new EventoOperacao(ocorridoEm, TipoEvento.ACOMPANHAMENTO_PAUSADO, SEM_DETALHE);
    }

    static EventoOperacao novaTentativa(Instant ocorridoEm) {
        return new EventoOperacao(ocorridoEm, TipoEvento.NOVA_TENTATIVA, SEM_DETALHE);
    }

    static EventoOperacao confirmada(Instant ocorridoEm) {
        return new EventoOperacao(ocorridoEm, TipoEvento.CONFIRMADA, StatusOperacao.PENDENTE,
                StatusOperacao.CONFIRMADA, SEM_DETALHE);
    }

    static EventoOperacao contaAtualizada(Instant ocorridoEm) {
        return new EventoOperacao(ocorridoEm, TipoEvento.CONTA_ATUALIZADA, SEM_DETALHE);
    }

    static EventoOperacao rejeitada(Instant ocorridoEm, MotivoRejeicao motivo) {
        String detalhe = motivo.texto().orElse(MOTIVO_NAO_INFORMADO);
        return new EventoOperacao(ocorridoEm, TipoEvento.REJEITADA, StatusOperacao.PENDENTE,
                StatusOperacao.REJEITADA, detalhe);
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
