package br.com.centralsimulada.operacao;

import br.com.centralsimulada.config.SimuladorProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Component;

@Component
public class Operacoes {

    private final ConcurrentMap<String, Operacao> porChave = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Operacao> porProtocolo = new ConcurrentHashMap<>();
    private final Cenarios cenarios;
    private final SimuladorProperties simulador;
    private final Clock relogio;

    Operacoes(Cenarios cenarios, SimuladorProperties simulador, Clock relogio) {
        this.cenarios = cenarios;
        this.simulador = simulador;
        this.relogio = relogio;
    }

    /** Repetir a chave com o mesmo pedido devolve a operação já registrada. */
    public Operacao registrar(String chaveIdempotencia, PedidoPortabilidade pedido) {
        // computeIfAbsent é atômico: registros simultâneos com a mesma chave criam uma só operação.
        Operacao operacao = porChave.computeIfAbsent(chaveIdempotencia, chave -> criar(pedido));
        exigirMesmoConteudo(operacao, pedido);
        return operacao;
    }

    /** Falha se a chave já registrou outro pedido; chave ainda não usada é aceita. */
    void exigirChaveSemConflito(String chaveIdempotencia, PedidoPortabilidade pedido) {
        Optional<Operacao> registrada = Optional.ofNullable(porChave.get(chaveIdempotencia));
        registrada.ifPresent(operacao -> exigirMesmoConteudo(operacao, pedido));
    }

    public Optional<Operacao> comProtocolo(String protocolo) {
        return Optional.ofNullable(porProtocolo.get(protocolo));
    }

    private static void exigirMesmoConteudo(Operacao operacao, PedidoPortabilidade pedido) {
        if (!operacao.temConteudo(pedido)) {
            throw new ChaveReutilizadaException();
        }
    }

    private Operacao criar(PedidoPortabilidade pedido) {
        Cenario cenario = cenarios.doBeneficiario(pedido.beneficiarioId());
        Duration atraso = cenario.atrasoDaDecisao(simulador.atrasoDecisao());
        Instant decididaEm = relogio.instant().plus(atraso);
        Operacao operacao = new Operacao(UUID.randomUUID().toString(), pedido, cenario.decidir(), decididaEm);
        porProtocolo.put(operacao.protocolo(), operacao);
        return operacao;
    }
}
