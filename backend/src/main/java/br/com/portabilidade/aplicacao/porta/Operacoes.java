package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface Operacoes {

    /** Devolve todas, da mais recente à mais antiga. */
    List<ResumoDaOperacao> listarResumos();

    Optional<OperacaoComEventos> buscarPeloId(UUID id);

    Optional<OperacaoComEventos> buscarPelaChave(UUID chaveIdempotencia);

    /**
     * Grava, tudo ou nada, a operação nova, a reserva das suas parcelas e os seus eventos. Chamada dentro de uma
     * transação é recusada: a colisão a inutilizaria.
     *
     * @throws RegistroDuplicadoException se a chave ou alguma das parcelas já estiver em outra operação
     */
    void registrar(OperacaoPortabilidade nova);
}
