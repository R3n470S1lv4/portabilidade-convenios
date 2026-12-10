package br.com.portabilidade.infra.persistencia;

import br.com.portabilidade.aplicacao.porta.OperacaoComEventos;
import br.com.portabilidade.aplicacao.porta.Operacoes;
import br.com.portabilidade.aplicacao.porta.RegistroDuplicadoException;
import br.com.portabilidade.aplicacao.porta.ResumoDaOperacao;
import br.com.portabilidade.dominio.operacao.EventoOperacao;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
class OperacoesJpa implements Operacoes {

    private final OperacaoRepository operacoes;
    private final EventoOperacaoRepository eventos;
    private final GravadorDeOperacaoNova gravador;

    OperacoesJpa(OperacaoRepository operacoes, EventoOperacaoRepository eventos, GravadorDeOperacaoNova gravador) {
        this.operacoes = operacoes;
        this.eventos = eventos;
        this.gravador = gravador;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumoDaOperacao> listarResumos() {
        return operacoes.listarResumos();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OperacaoComEventos> buscarPeloId(UUID id) {
        return operacoes.findById(id)
                .map(OperacaoEntity::paraDominio)
                .map(this::juntarEventos);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OperacaoComEventos> buscarPelaChave(UUID chaveIdempotencia) {
        return operacoes.findByChaveIdempotencia(chaveIdempotencia)
                .map(OperacaoEntity::paraDominio)
                .map(this::juntarEventos);
    }

    // NEVER: a transação é só a do gravador, e já terminou quando a violação é tratada aqui.
    @Override
    @Transactional(propagation = Propagation.NEVER)
    public void registrar(OperacaoPortabilidade nova) {
        try {
            gravador.gravar(nova);
        } catch (DataIntegrityViolationException e) {
            if (violaUnicidade(e)) {
                throw new RegistroDuplicadoException(e);
            }
            throw e;
        }
    }

    private OperacaoComEventos juntarEventos(OperacaoPortabilidade operacao) {
        List<EventoOperacao> historico = eventos.findByOperacaoIdOrderByOcorridoEmAscIdAsc(operacao.id()).stream()
                .map(EventoOperacaoEntity::paraDominio)
                .toList();
        return new OperacaoComEventos(operacao, historico);
    }

    private static boolean violaUnicidade(DataIntegrityViolationException e) {
        return e.getCause() instanceof ConstraintViolationException violacao
                && violacao.getKind() == ConstraintKind.UNIQUE;
    }
}
