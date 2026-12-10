package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.autorizacao.Autorizacao;
import java.util.Optional;
import java.util.Set;

public interface Autorizacoes {

    Optional<Autorizacao> buscar(String beneficiarioId, String convenioId);

    Set<String> buscarConveniosAutorizados(String beneficiarioId);

    /**
     * Grava a autorização, ou devolve a existente se o par já foi gravado. Não chame dentro de uma transação: a
     * colisão a inutilizaria, e a leitura da existente falharia.
     */
    ResultadoAutorizacao registrar(Autorizacao autorizacao);
}
