package br.com.portabilidade.dominio.operacao;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/** Troca da conta de recebimento de um conjunto de parcelas, acompanhada até a decisão da Central. */
public final class OperacaoPortabilidade {

    private final UUID id;
    private final SolicitacaoPortabilidade solicitacao;
    private final Instant criadaEm;
    private final SituacaoOperacao situacao;
    private final Acompanhamento acompanhamento;
    private final List<EventoOperacao> eventosNovos;

    private OperacaoPortabilidade(UUID id, SolicitacaoPortabilidade solicitacao, Instant criadaEm,
            SituacaoOperacao situacao, Acompanhamento acompanhamento, List<EventoOperacao> eventosNovos) {
        this.id = id;
        this.solicitacao = solicitacao;
        this.criadaEm = criadaEm;
        this.situacao = situacao;
        this.acompanhamento = acompanhamento;
        this.eventosNovos = List.copyOf(eventosNovos);
    }

    /** Nasce pendente, com o primeiro evento e pronta para o primeiro envio à Central. */
    public static OperacaoPortabilidade solicitar(SolicitacaoPortabilidade solicitacao, Instant agora) {
        // O banco guarda microssegundos: sem o corte, a resposta da criação difere da leitura posterior.
        Instant criadaEm = agora.truncatedTo(ChronoUnit.MICROS);
        return new OperacaoPortabilidade(UUID.randomUUID(), solicitacao, criadaEm,
                SituacaoOperacao.pendenteSemProtocolo(), Acompanhamento.automaticoAPartirDe(criadaEm),
                List.of(EventoOperacao.operacaoSolicitada(criadaEm)));
    }

    /** Refaz a operação gravada, sem gerar eventos. */
    public static OperacaoPortabilidade reconstruir(UUID id, SolicitacaoPortabilidade solicitacao, Instant criadaEm,
            SituacaoOperacao situacao, Acompanhamento acompanhamento) {
        return new OperacaoPortabilidade(id, solicitacao, criadaEm, situacao, acompanhamento, List.of());
    }

    public BigDecimal valorTotal() {
        return solicitacao.parcelas().stream()
                .map(ParcelaDaOperacao::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean temOMesmoConteudo(String impressaoConteudo) {
        return solicitacao.impressaoConteudo().equals(impressaoConteudo);
    }

    public UUID id() {
        return id;
    }

    public SolicitacaoPortabilidade solicitacao() {
        return solicitacao;
    }

    public Instant criadaEm() {
        return criadaEm;
    }

    public SituacaoOperacao situacao() {
        return situacao;
    }

    public Acompanhamento acompanhamento() {
        return acompanhamento;
    }

    /** Eventos produzidos desde que o objeto foi criado, que ainda precisam ser gravados. */
    public List<EventoOperacao> eventosNovos() {
        return eventosNovos;
    }
}
