package br.com.portabilidade.dominio.operacao;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Troca da conta de recebimento de um conjunto de parcelas, acompanhada até a decisão da Central. */
public final class OperacaoPortabilidade {

    private final UUID id;
    private final SolicitacaoPortabilidade solicitacao;
    private final Instant criadaEm;
    private SituacaoOperacao situacao;
    private Acompanhamento acompanhamento;
    private final List<EventoOperacao> eventosNovos;

    private OperacaoPortabilidade(UUID id, SolicitacaoPortabilidade solicitacao, Instant criadaEm,
            SituacaoOperacao situacao, Acompanhamento acompanhamento, List<EventoOperacao> eventosNovos) {
        this.id = id;
        this.solicitacao = solicitacao;
        this.criadaEm = criadaEm;
        this.situacao = situacao;
        this.acompanhamento = acompanhamento;
        this.eventosNovos = new ArrayList<>(eventosNovos);
    }

    /** Nasce pendente, com o primeiro evento e pronta para o primeiro envio à Central. */
    public static OperacaoPortabilidade solicitar(SolicitacaoPortabilidade solicitacao, Instant agora) {
        Instant criadaEm = limitarPrecisao(agora);
        return new OperacaoPortabilidade(UUID.randomUUID(), solicitacao, criadaEm,
                SituacaoOperacao.pendenteSemProtocolo(), Acompanhamento.automaticoAPartirDe(criadaEm),
                List.of(EventoOperacao.operacaoSolicitada(criadaEm)));
    }

    /** Refaz a operação gravada, sem gerar eventos. */
    public static OperacaoPortabilidade reconstruir(UUID id, SolicitacaoPortabilidade solicitacao, Instant criadaEm,
            SituacaoOperacao situacao, Acompanhamento acompanhamento) {
        return new OperacaoPortabilidade(id, solicitacao, criadaEm, situacao, acompanhamento, List.of());
    }

    /** A Central registrou a operação. Só o primeiro protocolo vale. */
    public void registrarProtocolo(String protocolo, PoliticaAcompanhamento politica, Instant agora) {
        boolean protocoloJaNaoVale = situacao.foiDecidida() || situacao.temProtocolo();
        if (protocoloJaNaoVale) {
            return;
        }
        Instant recebidoEm = limitarPrecisao(agora);
        situacao = situacao.comProtocolo(protocolo);
        acompanhamento = acompanhamento.aposProtocolo(politica, recebidoEm);
        eventosNovos.add(EventoOperacao.protocoloRecebido(recebidoEm, protocolo));
    }

    /** A Central ainda não decidiu. Ela pode pedir uma espera antes da próxima consulta; zero se não pediu. */
    public void registrarAindaPendente(Duration esperaPedida, PoliticaAcompanhamento politica, Instant agora) {
        if (situacao.foiDecidida()) {
            return;
        }
        Instant respondidaEm = limitarPrecisao(agora);
        Acompanhamento anterior = acompanhamento;
        acompanhamento = anterior.aposConsultaPendente(esperaPedida, politica, respondidaEm);
        if (acompanhamento.parouDepoisDe(anterior)) {
            eventosNovos.add(EventoOperacao.acompanhamentoPausado(respondidaEm));
        }
    }

    /** A chamada à Central falhou. Nunca muda o status: só a Central decide a operação. */
    public void registrarFalha(TipoFalha tipo, String detalhe, PoliticaAcompanhamento politica, Instant agora) {
        if (situacao.foiDecidida()) {
            return;
        }
        Instant ocorridaEm = limitarPrecisao(agora);
        Acompanhamento anterior = acompanhamento;
        acompanhamento = anterior.aposFalha(tipo, politica, ocorridaEm);
        eventosNovos.add(EventoOperacao.falhaDeIntegracao(ocorridaEm, tipo, detalhe));
        boolean esgotouTentativas = acompanhamento.parouDepoisDe(anterior)
                && politica.atingiuLimiteDeFalhas(acompanhamento.falhasConsecutivas());
        if (esgotouTentativas) {
            eventosNovos.add(EventoOperacao.tentativasEsgotadas(ocorridaEm));
        }
    }

    /** A Central confirmou: a conta nova passa a valer. */
    public void confirmar(Instant agora) {
        if (situacao.foiDecidida()) {
            return;
        }
        Instant confirmadaEm = limitarPrecisao(agora);
        situacao = situacao.confirmadaEm(confirmadaEm);
        acompanhamento = acompanhamento.encerradoEm(confirmadaEm);
        eventosNovos.add(EventoOperacao.confirmada(confirmadaEm));
        eventosNovos.add(EventoOperacao.contaAtualizada(confirmadaEm));
    }

    /** A Central recusou, no registro ou depois dele. */
    public void rejeitar(MotivoRejeicao motivo, Instant agora) {
        if (situacao.foiDecidida()) {
            return;
        }
        Instant rejeitadaEm = limitarPrecisao(agora);
        situacao = situacao.rejeitadaPor(motivo);
        acompanhamento = acompanhamento.encerradoEm(rejeitadaEm);
        eventosNovos.add(EventoOperacao.rejeitada(rejeitadaEm, motivo));
    }

    /** Pedido do operador. Não faz nada se o acompanhamento já está em andamento. */
    public void tentarNovamente(Instant agora) {
        validarOperacaoNaoDecidida();
        if (!acompanhamento.estaParado()) {
            return;
        }
        Instant pedidaEm = limitarPrecisao(agora);
        acompanhamento = acompanhamento.emNovaTentativa(pedidaEm);
        eventosNovos.add(EventoOperacao.novaTentativa(pedidaEm));
    }

    private void validarOperacaoNaoDecidida() {
        if (situacao.foiDecidida()) {
            throw new OperacaoFinalizadaException("a Central já decidiu a operação");
        }
    }

    // O banco guarda microssegundos: sem o corte, o que se responde agora difere da leitura posterior.
    private static Instant limitarPrecisao(Instant instante) {
        return instante.truncatedTo(ChronoUnit.MICROS);
    }

    public BigDecimal valorTotal() {
        return solicitacao.parcelas().stream()
                .map(ParcelaDaOperacao::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean foiRejeitada() {
        return situacao.status() == StatusOperacao.REJEITADA;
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

    /** Eventos produzidos desde que o objeto foi criado ou lido do banco, que ainda precisam ser gravados. */
    public List<EventoOperacao> eventosNovos() {
        return List.copyOf(eventosNovos);
    }
}
