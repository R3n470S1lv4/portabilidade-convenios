package br.com.portabilidade.aplicacao;

import br.com.portabilidade.aplicacao.ResultadoCriacao.JaExistente;
import br.com.portabilidade.aplicacao.ResultadoCriacao.Nova;
import br.com.portabilidade.aplicacao.porta.OperacaoComEventos;
import br.com.portabilidade.aplicacao.porta.Operacoes;
import br.com.portabilidade.aplicacao.porta.ParcelasReservadas;
import br.com.portabilidade.aplicacao.porta.RegistroDuplicadoException;
import br.com.portabilidade.dominio.agenda.Parcela;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.ParcelaDaOperacao;
import br.com.portabilidade.dominio.operacao.SolicitacaoPortabilidade;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// Sem @Transactional: ver Operacoes.registrar. Também não prende uma conexão enquanto a Central responde.
@Service
public class CriarOperacao {

    private final Operacoes operacoes;
    private final ParcelasReservadas parcelasReservadas;
    private final SelecaoDeParcelas selecaoDeParcelas;
    private final Clock relogio;
    private final String credorCessionario;

    public CriarOperacao(Operacoes operacoes, ParcelasReservadas parcelasReservadas,
            SelecaoDeParcelas selecaoDeParcelas, Clock relogio,
            @Value("${portabilidade.credor-cessionario}") String credorCessionario) {
        this.operacoes = operacoes;
        this.parcelasReservadas = parcelasReservadas;
        this.selecaoDeParcelas = selecaoDeParcelas;
        this.relogio = relogio;
        this.credorCessionario = credorCessionario;
    }

    /**
     * Cria a operação, ou devolve a existente se o mesmo pedido já foi atendido.
     *
     * @throws ChaveIdempotenciaConflitoException se a chave já foi usada com outro conteúdo
     * @throws SemAutorizacaoException se o beneficiário não autorizou nenhum convênio
     * @throws ParcelasInelegiveisException se alguma parcela não puder ser portada
     * @throws br.com.portabilidade.aplicacao.porta.FalhaCentralException se a Central falhar
     */
    public ResultadoCriacao criar(PedidoDeOperacao pedido) {
        String impressaoConteudo = ImpressaoDoConteudo.calcular(pedido);
        Optional<ResultadoCriacao> existente = buscarExistente(pedido, impressaoConteudo);
        if (existente.isPresent()) {
            return existente.get();
        }
        try {
            return criarNova(pedido, impressaoConteudo);
        } catch (ParcelasInelegiveisException e) {
            // Quem reservou as parcelas pode ter sido este mesmo pedido, enviado duas vezes.
            return buscarExistente(pedido, impressaoConteudo).orElseThrow(() -> e);
        } catch (RegistroDuplicadoException e) {
            return buscarExistente(pedido, impressaoConteudo).orElseThrow(() -> explicarColisao(pedido, e));
        }
    }

    private Optional<ResultadoCriacao> buscarExistente(PedidoDeOperacao pedido, String impressaoConteudo) {
        Optional<OperacaoComEventos> existente = operacoes.buscarPelaChave(pedido.chaveIdempotencia());
        if (existente.isEmpty()) {
            return Optional.empty();
        }
        if (!existente.get().operacao().temOMesmoConteudo(impressaoConteudo)) {
            throw new ChaveIdempotenciaConflitoException();
        }
        return Optional.of(new JaExistente(existente.get()));
    }

    private ResultadoCriacao criarNova(PedidoDeOperacao pedido, String impressaoConteudo) {
        List<Parcela> parcelas = selecaoDeParcelas.obterElegiveis(pedido.beneficiarioId(), pedido.parcelaIds());
        SolicitacaoPortabilidade solicitacao = new SolicitacaoPortabilidade(pedido.chaveIdempotencia(),
                impressaoConteudo, pedido.beneficiarioId(), credorCessionario, copiarDaAgenda(parcelas),
                pedido.contaRecebimento());
        OperacaoPortabilidade nova = OperacaoPortabilidade.solicitar(solicitacao, relogio.instant());
        operacoes.registrar(nova);
        return new Nova(new OperacaoComEventos(nova, nova.eventosNovos()));
    }

    private static List<ParcelaDaOperacao> copiarDaAgenda(List<Parcela> parcelas) {
        return parcelas.stream()
                .map(parcela -> new ParcelaDaOperacao(parcela.parcelaId(), parcela.convenioId(), parcela.valor(),
                        parcela.dataDesconto()))
                .toList();
    }

    /** Devolve a recusa das parcelas que outra operação reservou ou, se não foi isso, a própria colisão. */
    private RuntimeException explicarColisao(PedidoDeOperacao pedido, RegistroDuplicadoException colisao) {
        Set<String> idsReservados = parcelasReservadas.buscarIdsPorBeneficiario(pedido.beneficiarioId());
        List<ParcelaRecusada> recusadas = pedido.parcelaIds().stream()
                .filter(idsReservados::contains)
                .map(parcelaId -> new ParcelaRecusada(parcelaId, MotivoRecusa.EM_OPERACAO))
                .toList();
        if (recusadas.isEmpty()) {
            return colisao;
        }
        return new ParcelasInelegiveisException(recusadas);
    }
}
