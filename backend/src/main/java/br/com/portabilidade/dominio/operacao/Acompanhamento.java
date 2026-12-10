package br.com.portabilidade.dominio.operacao;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Como a aplicação está acompanhando a operação junto à Central. */
public final class Acompanhamento {

    private static final int NENHUMA_FALHA = 0;
    private static final int NENHUMA_CONSULTA = 0;
    private static final Instant SEM_TENTATIVA = null;
    private static final Instant SEM_PROXIMA_EXECUCAO = null;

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

    /** A Central registrou a operação: começa a espera pela decisão. */
    Acompanhamento aposProtocolo(PoliticaAcompanhamento politica, Instant agora) {
        Instant primeiraConsultaEm = agora.plus(politica.esperaInicialDePendente());
        return new Acompanhamento(SituacaoAcompanhamento.AUTOMATICO, NENHUMA_FALHA, NENHUMA_CONSULTA, agora,
                primeiraConsultaEm, agora);
    }

    /**
     * A Central respondeu, sem decisão. A espera pedida por ela, até um máximo, substitui a da política; zero se não
     * pediu.
     */
    Acompanhamento aposConsultaPendente(Duration esperaPedida, PoliticaAcompanhamento politica, Instant agora) {
        if (estaParado()) {
            return comUltimaTentativaEm(agora);
        }
        if (estaEmNovaTentativa()) {
            return automaticoAPartirDe(agora).aposConsultaPendente(esperaPedida, politica, agora);
        }
        int consultas = consultasPendentes + 1;
        Duration duracao = Duration.between(desde, agora);
        if (politica.atingiuDuracaoMaxima(duracao)) {
            return new Acompanhamento(SituacaoAcompanhamento.EM_ANALISE_PROLONGADA, NENHUMA_FALHA, consultas, desde,
                    SEM_PROXIMA_EXECUCAO, agora);
        }
        Duration espera = calcularEspera(esperaPedida, consultas, politica);
        return new Acompanhamento(situacao, NENHUMA_FALHA, consultas, desde, agora.plus(espera), agora);
    }

    Acompanhamento aposFalha(TipoFalha tipo, PoliticaAcompanhamento politica, Instant agora) {
        if (estaParado()) {
            return comUltimaTentativaEm(agora);
        }
        int falhas = falhasConsecutivas + 1;
        boolean naoAdiantaRepetir = tipo == TipoFalha.RECUSA_TECNICA;
        boolean deveParar = estaEmNovaTentativa() || naoAdiantaRepetir || politica.atingiuLimiteDeFalhas(falhas);
        if (deveParar) {
            return new Acompanhamento(SituacaoAcompanhamento.FALHA_INTEGRACAO, falhas, consultasPendentes, desde,
                    SEM_PROXIMA_EXECUCAO, agora);
        }
        Instant proximaTentativaEm = agora.plus(politica.calcularEsperaAposFalha(falhas));
        return new Acompanhamento(situacao, falhas, consultasPendentes, desde, proximaTentativaEm, agora);
    }

    /** O operador pediu outra tentativa, que deve ser feita já. */
    Acompanhamento emNovaTentativa(Instant agora) {
        return new Acompanhamento(SituacaoAcompanhamento.NOVA_TENTATIVA, NENHUMA_FALHA, consultasPendentes, desde,
                agora, ultimaTentativaEm);
    }

    /** A Central decidiu: não há mais o que acompanhar. */
    Acompanhamento encerradoEm(Instant agora) {
        return new Acompanhamento(SituacaoAcompanhamento.ENCERRADO, falhasConsecutivas, consultasPendentes, desde,
                SEM_PROXIMA_EXECUCAO, agora);
    }

    /** Sem decisão da Central e sem próxima chamada: só volta a andar a pedido do operador. */
    boolean estaParado() {
        return situacao == SituacaoAcompanhamento.FALHA_INTEGRACAO
                || situacao == SituacaoAcompanhamento.EM_ANALISE_PROLONGADA;
    }

    boolean parouDepoisDe(Acompanhamento anterior) {
        return estaParado() && !anterior.estaParado();
    }

    private boolean estaEmNovaTentativa() {
        return situacao == SituacaoAcompanhamento.NOVA_TENTATIVA;
    }

    private Acompanhamento comUltimaTentativaEm(Instant agora) {
        return new Acompanhamento(situacao, falhasConsecutivas, consultasPendentes, desde, proximaExecucaoEm, agora);
    }

    private static Duration calcularEspera(Duration pedidaPelaCentral, int consultas,
            PoliticaAcompanhamento politica) {
        boolean foiPedida = pedidaPelaCentral.compareTo(Duration.ZERO) > 0;
        if (foiPedida) {
            return politica.limitarEsperaPedida(pedidaPelaCentral);
        }
        return politica.calcularEsperaAposPendente(consultas);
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
