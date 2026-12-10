package br.com.portabilidade.aplicacao;

import br.com.portabilidade.aplicacao.porta.FilaDeOperacoes;
import br.com.portabilidade.aplicacao.porta.ResultadoDaChamada;
import br.com.portabilidade.aplicacao.porta.VersaoDaOperacao;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.PoliticaAcompanhamento;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** As transações curtas do processamento. É um bean à parte porque a transação só abre em chamadas entre beans. */
@Component
class TransacoesDoProcessamento {

    private final FilaDeOperacoes fila;
    private final PoliticaAcompanhamento politica;
    private final Clock relogio;
    private final Duration duracaoDaTomada;

    TransacoesDoProcessamento(FilaDeOperacoes fila, PoliticaAcompanhamento politica, Clock relogio,
            @Value("${portabilidade.processador.duracao-da-tomada}") Duration duracaoDaTomada) {
        this.fila = fila;
        this.politica = politica;
        this.relogio = relogio;
        this.duracaoDaTomada = duracaoDaTomada;
    }

    /** Se o processo cair depois disto, a operação volta a ficar pronta ao fim da tomada. */
    @Transactional
    Optional<VersaoDaOperacao> tomar(VersaoDaOperacao pronta) {
        Instant agora = relogio.instant();
        return fila.tomar(pronta, agora, agora.plus(duracaoDaTomada));
    }

    // Separada da tomada: se a leitura falhar, a tomada vale e evita uma nova tentativa a cada rodada.
    @Transactional(readOnly = true)
    Optional<OperacaoPortabilidade> buscarNaVersao(VersaoDaOperacao versao) {
        return fila.buscarNaVersao(versao);
    }

    /** Devolve falso, sem gravar nada, se a operação já não está na versão da tomada. */
    @Transactional
    boolean registrarSeNaoMudou(ResultadoDaChamada resultado, VersaoDaOperacao tomada) {
        Optional<OperacaoPortabilidade> recarregada = fila.buscarNaVersao(tomada);
        if (recarregada.isEmpty()) {
            return false;
        }
        registrar(resultado, recarregada.get(), tomada.versao());
        return true;
    }

    private void registrar(ResultadoDaChamada resultado, OperacaoPortabilidade operacao, long versaoLida) {
        resultado.aplicarEm(operacao, politica, relogio.instant());
        fila.atualizar(operacao, versaoLida);
        if (operacao.foiRejeitada()) {
            fila.liberarParcelas(operacao);
        }
    }
}
