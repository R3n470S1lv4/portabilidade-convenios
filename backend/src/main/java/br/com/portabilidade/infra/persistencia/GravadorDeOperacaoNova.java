package br.com.portabilidade.infra.persistencia;

import br.com.portabilidade.dominio.operacao.EventoOperacao;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.ParcelaDaOperacao;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transação que grava a operação nova. É um bean à parte porque a transação só abre em chamadas entre beans. As
 * exceções do banco saem daqui sem tratamento: depois delas a transação está perdida.
 */
@Component
class GravadorDeOperacaoNova {

    private final OperacaoRepository operacoes;
    private final ParcelaReservadaRepository reservas;
    private final EventoOperacaoRepository eventos;

    GravadorDeOperacaoNova(OperacaoRepository operacoes, ParcelaReservadaRepository reservas,
            EventoOperacaoRepository eventos) {
        this.operacoes = operacoes;
        this.reservas = reservas;
        this.eventos = eventos;
    }

    @Transactional
    void gravar(OperacaoPortabilidade nova) {
        // O flush garante que a operação chegue ao banco antes das reservas, que são incluídas na hora.
        operacoes.saveAndFlush(OperacaoEntity.nova(nova));
        reservarParcelas(nova);
        gravarEventos(nova);
    }

    // Sempre na mesma ordem: duas gravações com parcelas em comum esperam uma pela outra, sem deadlock.
    private void reservarParcelas(OperacaoPortabilidade nova) {
        String beneficiarioId = nova.solicitacao().beneficiarioId();
        List<String> parcelaIdsEmOrdem =
                nova.solicitacao().parcelas().stream().map(ParcelaDaOperacao::parcelaId).sorted().toList();
        for (String parcelaId : parcelaIdsEmOrdem) {
            reservas.saveAndFlush(ParcelaReservadaEntity.de(beneficiarioId, parcelaId, nova.id()));
        }
    }

    private void gravarEventos(OperacaoPortabilidade nova) {
        for (EventoOperacao evento : nova.eventosNovos()) {
            eventos.save(EventoOperacaoEntity.de(nova.id(), evento));
        }
    }
}
