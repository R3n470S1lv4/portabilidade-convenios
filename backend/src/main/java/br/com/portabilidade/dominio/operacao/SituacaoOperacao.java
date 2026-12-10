package br.com.portabilidade.dominio.operacao;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Status da operação, com o que a Central informou até agora. */
public final class SituacaoOperacao {

    private static final String SEM_PROTOCOLO = null;
    private static final String SEM_MOTIVO_DE_REJEICAO = null;
    private static final Instant SEM_CONTA_VIGENTE = null;

    private final StatusOperacao status;
    private final String protocolo;
    private final String motivoRejeicao;
    private final Instant contaVigenteDesde;

    private SituacaoOperacao(StatusOperacao status) {
        this(status, SEM_PROTOCOLO, SEM_MOTIVO_DE_REJEICAO, SEM_CONTA_VIGENTE);
    }

    private SituacaoOperacao(StatusOperacao status, String protocolo, String motivoRejeicao,
            Instant contaVigenteDesde) {
        this.status = status;
        this.protocolo = protocolo;
        this.motivoRejeicao = motivoRejeicao;
        this.contaVigenteDesde = contaVigenteDesde;
    }

    /** Operação recém-criada, que a Central ainda não conhece. */
    public static SituacaoOperacao pendenteSemProtocolo() {
        return new SituacaoOperacao(StatusOperacao.PENDENTE);
    }

    /** Refaz a situação gravada. O dado ainda não informado pela Central vem nulo. */
    public static SituacaoOperacao reconstruir(StatusOperacao status, String protocolo, String motivoRejeicao,
            Instant contaVigenteDesde) {
        validarStatus(status);
        validarMotivoSoNaRejeicao(status, motivoRejeicao);
        validarContaVigenteSoNaConfirmacao(status, contaVigenteDesde);
        return new SituacaoOperacao(status, protocolo, motivoRejeicao, contaVigenteDesde);
    }

    public StatusOperacao status() {
        return status;
    }

    public Optional<String> protocolo() {
        return Optional.ofNullable(protocolo);
    }

    public Optional<String> motivoRejeicao() {
        return Optional.ofNullable(motivoRejeicao);
    }

    public Optional<Instant> contaVigenteDesde() {
        return Optional.ofNullable(contaVigenteDesde);
    }

    private static void validarStatus(StatusOperacao status) {
        if (Objects.isNull(status)) {
            throw new SituacaoOperacaoInvalidaException("status é obrigatório");
        }
    }

    private static void validarMotivoSoNaRejeicao(StatusOperacao status, String motivoRejeicao) {
        if (Objects.nonNull(motivoRejeicao) && status != StatusOperacao.REJEITADA) {
            throw new SituacaoOperacaoInvalidaException("só a operação rejeitada tem motivo de rejeição");
        }
    }

    private static void validarContaVigenteSoNaConfirmacao(StatusOperacao status, Instant contaVigenteDesde) {
        if (Objects.nonNull(contaVigenteDesde) && status != StatusOperacao.CONFIRMADA) {
            throw new SituacaoOperacaoInvalidaException("só a operação confirmada tem conta vigente");
        }
    }
}
