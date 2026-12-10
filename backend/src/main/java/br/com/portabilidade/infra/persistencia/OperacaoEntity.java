package br.com.portabilidade.infra.persistencia;

import br.com.portabilidade.aplicacao.porta.OperacaoLida;
import br.com.portabilidade.dominio.operacao.Acompanhamento;
import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.ParcelaDaOperacao;
import br.com.portabilidade.dominio.operacao.SituacaoAcompanhamento;
import br.com.portabilidade.dominio.operacao.SituacaoOperacao;
import br.com.portabilidade.dominio.operacao.SolicitacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.StatusOperacao;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// Sem toString(): exibiria a conta.
@Entity
@Table(name = "operacao")
class OperacaoEntity {

    @Id
    private UUID id;

    // Nula até gravar: é assim que o Spring Data sabe que a operação, de id já atribuído, é nova.
    @Version
    private Long versao;

    private UUID chaveIdempotencia;
    private String impressaoConteudo;
    private String beneficiarioId;
    private String credorCessionario;

    @ElementCollection
    @CollectionTable(name = "operacao_parcela", joinColumns = @JoinColumn(name = "operacao_id"))
    private List<ParcelaDaOperacaoEmbeddable> parcelas;

    private String banco;
    private String agencia;
    private String conta;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private StatusOperacao status;

    private String protocolo;
    private String motivoRejeicao;
    private Instant contaVigenteDesde;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private SituacaoAcompanhamento situacaoAcompanhamento;

    private int falhasConsecutivas;
    private int consultasPendentes;
    private Instant acompanhamentoDesde;
    private Instant proximaExecucaoEm;
    private Instant ultimaTentativaEm;

    private Instant criadaEm;

    protected OperacaoEntity() {
        // Exigido pelo JPA.
    }

    private OperacaoEntity(OperacaoPortabilidade operacao) {
        this.id = operacao.id();
        this.criadaEm = operacao.criadaEm();
        copiar(operacao.solicitacao());
        copiar(operacao.situacao());
        copiar(operacao.acompanhamento());
    }

    static OperacaoEntity nova(OperacaoPortabilidade operacao) {
        return new OperacaoEntity(operacao);
    }

    /** Copia o que muda ao longo do acompanhamento. O que foi pedido não muda. */
    void atualizarCom(OperacaoPortabilidade operacao) {
        copiar(operacao.situacao());
        copiar(operacao.acompanhamento());
    }

    boolean estaNaVersao(long esperada) {
        return versao == esperada;
    }

    OperacaoLida paraOperacaoLida() {
        return new OperacaoLida(paraDominio(), versao);
    }

    OperacaoPortabilidade paraDominio() {
        List<ParcelaDaOperacao> parcelasDoDominio =
                parcelas.stream().map(ParcelaDaOperacaoEmbeddable::paraDominio).toList();
        SolicitacaoPortabilidade solicitacao = new SolicitacaoPortabilidade(chaveIdempotencia, impressaoConteudo,
                beneficiarioId, credorCessionario, parcelasDoDominio, new ContaRecebimento(banco, agencia, conta));
        SituacaoOperacao situacao =
                SituacaoOperacao.reconstruir(status, protocolo, motivoRejeicao, contaVigenteDesde);
        Acompanhamento acompanhamento = Acompanhamento.reconstruir(situacaoAcompanhamento, falhasConsecutivas,
                consultasPendentes, acompanhamentoDesde, proximaExecucaoEm, ultimaTentativaEm);
        return OperacaoPortabilidade.reconstruir(id, solicitacao, criadaEm, situacao, acompanhamento);
    }

    private void copiar(SolicitacaoPortabilidade solicitacao) {
        this.chaveIdempotencia = solicitacao.chaveIdempotencia();
        this.impressaoConteudo = solicitacao.impressaoConteudo();
        this.beneficiarioId = solicitacao.beneficiarioId();
        this.credorCessionario = solicitacao.credorCessionario();
        this.parcelas = solicitacao.parcelas().stream().map(ParcelaDaOperacaoEmbeddable::de).toList();
        this.banco = solicitacao.contaRecebimento().banco();
        this.agencia = solicitacao.contaRecebimento().agencia();
        this.conta = solicitacao.contaRecebimento().conta();
    }

    private void copiar(SituacaoOperacao situacao) {
        this.status = situacao.status();
        this.protocolo = situacao.protocolo().orElse(null);
        this.motivoRejeicao = situacao.motivoRejeicao().orElse(null);
        this.contaVigenteDesde = situacao.contaVigenteDesde().orElse(null);
    }

    private void copiar(Acompanhamento acompanhamento) {
        this.situacaoAcompanhamento = acompanhamento.situacao();
        this.falhasConsecutivas = acompanhamento.falhasConsecutivas();
        this.consultasPendentes = acompanhamento.consultasPendentes();
        this.acompanhamentoDesde = acompanhamento.desde();
        this.proximaExecucaoEm = acompanhamento.proximaExecucaoEm().orElse(null);
        this.ultimaTentativaEm = acompanhamento.ultimaTentativaEm().orElse(null);
    }
}
