package br.com.portabilidade.infra.persistencia;

import br.com.portabilidade.aplicacao.porta.FilaDeOperacoes;
import br.com.portabilidade.aplicacao.porta.OperacaoLida;
import br.com.portabilidade.aplicacao.porta.VersaoDaOperacao;
import br.com.portabilidade.dominio.operacao.EventoOperacao;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.StatusOperacao;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// MANDATORY: quem usa a fila decide onde a transação começa e termina, e o estado e os eventos entram juntos.
@Component
@Transactional(propagation = Propagation.MANDATORY)
class FilaDeOperacoesJpa implements FilaDeOperacoes {

    private final OperacaoRepository operacoes;
    private final ParcelaReservadaRepository reservas;
    private final EventoOperacaoRepository eventos;

    FilaDeOperacoesJpa(OperacaoRepository operacoes, ParcelaReservadaRepository reservas,
            EventoOperacaoRepository eventos) {
        this.operacoes = operacoes;
        this.reservas = reservas;
        this.eventos = eventos;
    }

    @Override
    @Transactional(readOnly = true)
    public List<VersaoDaOperacao> buscarProntas(Instant agora, int quantidadeMaxima) {
        return operacoes.buscarProntas(StatusOperacao.PENDENTE, agora, Limit.of(quantidadeMaxima));
    }

    @Override
    public Optional<VersaoDaOperacao> tomar(VersaoDaOperacao pronta, Instant agora, Instant ate) {
        int alteradas = operacoes.tomar(pronta.id(), pronta.versao(), StatusOperacao.PENDENTE, agora, ate);
        boolean outroJaATomou = alteradas == 0;
        if (outroJaATomou) {
            return Optional.empty();
        }
        return Optional.of(pronta.seguinte());
    }

    @Override
    public Optional<OperacaoLida> buscar(UUID id) {
        return operacoes.findById(id).map(OperacaoEntity::paraOperacaoLida);
    }

    @Override
    public Optional<OperacaoPortabilidade> buscarNaVersao(VersaoDaOperacao versao) {
        return operacoes.findById(versao.id())
                .filter(entidade -> entidade.estaNaVersao(versao.versao()))
                .map(OperacaoEntity::paraDominio);
    }

    @Override
    public void atualizar(OperacaoPortabilidade operacao, long versaoLida) {
        OperacaoEntity entidade = operacoes.findById(operacao.id()).orElseThrow();
        validarVersao(entidade, versaoLida);
        entidade.atualizarCom(operacao);
        // O flush acusa o conflito de versão antes de os eventos, que são incluídos na hora, chegarem ao banco.
        operacoes.flush();
        for (EventoOperacao evento : operacao.eventosNovos()) {
            eventos.save(EventoOperacaoEntity.de(operacao.id(), evento));
        }
    }

    // O @Version só compara com a versão carregada aqui: não percebe que o agregado pode ter sido lido antes dela.
    private static void validarVersao(OperacaoEntity entidade, long versaoLida) {
        if (!entidade.estaNaVersao(versaoLida)) {
            throw new OptimisticLockingFailureException("a operação mudou depois de lida");
        }
    }

    @Override
    public void liberarParcelas(OperacaoPortabilidade operacao) {
        reservas.excluirDaOperacao(operacao.id());
    }
}
