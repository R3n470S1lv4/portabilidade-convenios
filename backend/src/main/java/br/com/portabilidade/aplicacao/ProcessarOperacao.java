package br.com.portabilidade.aplicacao;

import br.com.portabilidade.aplicacao.porta.CentralConvenios;
import br.com.portabilidade.aplicacao.porta.PedidoPortabilidade;
import br.com.portabilidade.aplicacao.porta.ResultadoDaChamada;
import br.com.portabilidade.aplicacao.porta.VersaoDaOperacao;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.ParcelaDaOperacao;
import br.com.portabilidade.dominio.operacao.SolicitacaoPortabilidade;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

/** Faz a próxima chamada à Central de uma operação. Sem @Transactional: não prende o banco enquanto ela responde. */
@Service
public class ProcessarOperacao {

    private static final Logger LOG = LoggerFactory.getLogger(ProcessarOperacao.class);

    private final TransacoesDoProcessamento transacoes;
    private final CentralConvenios central;

    ProcessarOperacao(TransacoesDoProcessamento transacoes, CentralConvenios central) {
        this.transacoes = transacoes;
        this.central = central;
    }

    /** Não faz nada se a operação já não estiver na versão dada: outro já cuida dela. */
    public void processar(VersaoDaOperacao pronta) {
        transacoes.tomar(pronta).ifPresent(this::acompanhar);
    }

    private void acompanhar(VersaoDaOperacao tomada) {
        Optional<OperacaoPortabilidade> operacao = transacoes.buscarNaVersao(tomada);
        Optional<ResultadoDaChamada> resultado = operacao.map(this::chamarCentral);
        resultado.ifPresent(recebido -> registrarOuDescartar(recebido, tomada));
    }

    private ResultadoDaChamada chamarCentral(OperacaoPortabilidade operacao) {
        Optional<String> protocolo = operacao.situacao().protocolo();
        if (protocolo.isPresent()) {
            return central.consultar(protocolo.get());
        }
        return central.registrar(montarPedido(operacao.solicitacao()));
    }

    // Só fora da transação se sabe do conflito, que pode aparecer ao terminá-la.
    private void registrarOuDescartar(ResultadoDaChamada resultado, VersaoDaOperacao tomada) {
        try {
            boolean registrado = transacoes.registrarSeNaoMudou(resultado, tomada);
            if (!registrado) {
                registrarDescarteNoLog(tomada);
            }
        } catch (OptimisticLockingFailureException e) {
            registrarDescarteNoLog(tomada);
        }
    }

    private static void registrarDescarteNoLog(VersaoDaOperacao tomada) {
        LOG.info("Resultado da Central descartado: a operação {} mudou durante a chamada", tomada.id());
    }

    private static PedidoPortabilidade montarPedido(SolicitacaoPortabilidade solicitacao) {
        List<String> parcelaIds = solicitacao.parcelas().stream().map(ParcelaDaOperacao::parcelaId).toList();
        return new PedidoPortabilidade(solicitacao.chaveIdempotencia(), solicitacao.beneficiarioId(), parcelaIds,
                solicitacao.credorCessionario(), solicitacao.contaRecebimento());
    }
}
