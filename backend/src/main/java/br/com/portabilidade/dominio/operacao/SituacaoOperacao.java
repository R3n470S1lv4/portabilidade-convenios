package br.com.portabilidade.dominio.operacao;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;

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

    SituacaoOperacao comProtocolo(String protocoloRecebido) {
        validarProtocoloPreenchido(protocoloRecebido);
        return new SituacaoOperacao(status, protocoloRecebido, motivoRejeicao, contaVigenteDesde);
    }

    /** A conta nova passa a valer no instante da confirmação. */
    SituacaoOperacao confirmadaEm(Instant agora) {
        validarProtocoloRecebido();
        return new SituacaoOperacao(StatusOperacao.CONFIRMADA, protocolo, SEM_MOTIVO_DE_REJEICAO, agora);
    }

    /** Sem protocolo, é a recusa já no registro. */
    SituacaoOperacao rejeitadaPor(MotivoRejeicao motivo) {
        String textoDoMotivo = motivo.texto().orElse(SEM_MOTIVO_DE_REJEICAO);
        return new SituacaoOperacao(StatusOperacao.REJEITADA, protocolo, textoDoMotivo, SEM_CONTA_VIGENTE);
    }

    boolean foiDecidida() {
        return status != StatusOperacao.PENDENTE;
    }

    boolean temProtocolo() {
        return Objects.nonNull(protocolo);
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

    private void validarProtocoloRecebido() {
        if (!temProtocolo()) {
            throw new OperacaoSemProtocoloException("a operação só pode ser confirmada depois de ter protocolo");
        }
    }

    private static void validarProtocoloPreenchido(String protocolo) {
        if (StringUtils.isBlank(protocolo)) {
            throw new SituacaoOperacaoInvalidaException("protocolo é obrigatório");
        }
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
