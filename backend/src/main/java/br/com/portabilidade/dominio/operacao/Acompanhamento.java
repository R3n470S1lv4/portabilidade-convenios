package br.com.portabilidade.dominio.operacao;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Como a aplicação está acompanhando a operação junto à Central. */
public final class Acompanhamento {

    private static final int NENHUMA_FALHA = 0;
    private static final int NENHUMA_CONSULTA = 0;
    private static final Instant SEM_TENTATIVA = null;

    private final SituacaoAcompanhamento situacao;
    private final int falhasConsecutivas;
    private final int consultasPendentes;
    private final Instant desde;
    private final Instant proximaExecucaoEm;
    private final Instant ultimaTentativaEm;

    private Acompanhamento(SituacaoAcompanhamento situacao, Instant desde, Instant proximaExecucaoEm) {
        this(situacao, NENHUMA_FALHA, NENHUMA_CONSULTA, desde, proximaExecucaoEm, SEM_TENTATIVA);
    }

    private Acompanhamento(SituacaoAcompanhamento situacao, int falhasConsecutivas, int consultasPendentes,
            Instant desde, Instant proximaExecucaoEm, Instant ultimaTentativaEm) {
        this.situacao = situacao;
        this.falhasConsecutivas = falhasConsecutivas;
        this.consultasPendentes = consultasPendentes;
        this.desde = desde;
        this.proximaExecucaoEm = proximaExecucaoEm;
        this.ultimaTentativaEm = ultimaTentativaEm;
    }

    /** Acompanhamento automático, ainda sem nenhuma tentativa e pronto para a primeira. */
    public static Acompanhamento automaticoAPartirDe(Instant agora) {
        return new Acompanhamento(SituacaoAcompanhamento.AUTOMATICO, agora, agora);
    }

    /** Refaz o acompanhamento gravado. Sem próxima execução ou sem tentativa anterior, a data vem nula. */
    public static Acompanhamento reconstruir(SituacaoAcompanhamento situacao, int falhasConsecutivas,
            int consultasPendentes, Instant desde, Instant proximaExecucaoEm, Instant ultimaTentativaEm) {
        validarCampoObrigatorio("situacao", situacao);
        validarCampoObrigatorio("desde", desde);
        return new Acompanhamento(situacao, falhasConsecutivas, consultasPendentes, desde, proximaExecucaoEm,
                ultimaTentativaEm);
    }

    private static void validarCampoObrigatorio(String nomeDoCampo, Object valor) {
        if (Objects.isNull(valor)) {
            throw new AcompanhamentoInvalidoException(nomeDoCampo + " é obrigatório");
        }
    }

    public SituacaoAcompanhamento situacao() {
        return situacao;
    }

    public int falhasConsecutivas() {
        return falhasConsecutivas;
    }

    public int consultasPendentes() {
        return consultasPendentes;
    }

    public Instant desde() {
        return desde;
    }

    public Optional<Instant> proximaExecucaoEm() {
        return Optional.ofNullable(proximaExecucaoEm);
    }

    public Optional<Instant> ultimaTentativaEm() {
        return Optional.ofNullable(ultimaTentativaEm);
    }
}
