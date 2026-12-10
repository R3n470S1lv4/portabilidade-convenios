package br.com.centralsimulada.operacao;

import br.com.centralsimulada.config.SimuladorProperties;
import br.com.centralsimulada.falha.CentralIndisponivelException;
import br.com.centralsimulada.falha.Espera;
import java.time.Clock;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Component;

/** Atende os registros e as consultas de acordo com o cenário do beneficiário. */
@Component
class Atendimento {

    private final ConcurrentMap<String, Integer> chamadasPorChave = new ConcurrentHashMap<>();
    private final Cenarios cenarios;
    private final Operacoes operacoes;
    private final SimuladorProperties simulador;
    private final Espera espera;
    private final Clock relogio;

    Atendimento(Cenarios cenarios, Operacoes operacoes, SimuladorProperties simulador, Espera espera, Clock relogio) {
        this.cenarios = cenarios;
        this.operacoes = operacoes;
        this.simulador = simulador;
        this.espera = espera;
        this.relogio = relogio;
    }

    Operacao registrar(String chaveIdempotencia, PedidoPortabilidade pedido) {
        // Antes do cenário: conflito de chave responde 409 mesmo onde o cenário daria 422 ou 503.
        operacoes.exigirChaveSemConflito(chaveIdempotencia, pedido);

        Cenario cenario = cenarios.doBeneficiario(pedido.beneficiarioId());
        CondicaoDaChamada condicao = cenario.aoRegistrar(contarChamada(chaveIdempotencia));

        exigirDisponibilidade(condicao);
        exigirPedidoAceito(cenario);
        Operacao operacao = operacoes.registrar(chaveIdempotencia, pedido);
        atrasarResposta(condicao);
        return operacao;
    }

    /** Mesmo resultado de {@link Operacao#consultar}, sujeito às falhas do cenário. */
    Optional<SituacaoOperacao> consultar(Operacao operacao) {
        Cenario cenario = cenarios.doBeneficiario(operacao.beneficiarioId());
        CondicaoDaChamada condicao = cenario.aoConsultar();

        exigirDisponibilidade(condicao);
        Optional<SituacaoOperacao> situacao = operacao.consultar(relogio.instant());
        atrasarResposta(condicao);
        return situacao;
    }

    /** Devolve o número desta chamada; a primeira de cada chave é 1. */
    private int contarChamada(String chaveIdempotencia) {
        return chamadasPorChave.merge(chaveIdempotencia, 1, Integer::sum);
    }

    private static void exigirDisponibilidade(CondicaoDaChamada condicao) {
        if (condicao == CondicaoDaChamada.INDISPONIVEL) {
            throw new CentralIndisponivelException();
        }
    }

    private static void exigirPedidoAceito(Cenario cenario) {
        cenario.motivoDaRecusa().ifPresent(motivo -> {
            throw new OperacaoRecusadaException(motivo);
        });
    }

    private void atrasarResposta(CondicaoDaChamada condicao) {
        if (condicao == CondicaoDaChamada.ATRASADA) {
            espera.aguardar(simulador.atrasoResposta());
        }
    }
}
