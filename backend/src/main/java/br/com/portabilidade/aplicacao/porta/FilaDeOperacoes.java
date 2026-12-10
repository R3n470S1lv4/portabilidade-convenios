package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Operações à espera de uma chamada à Central, inclusive as que o operador pediu para tentar de novo. Fora
 * buscarProntas, só pode ser usada dentro de uma transação.
 */
public interface FilaDeOperacoes {

    /** Pendentes cuja próxima execução já chegou, da mais atrasada à mais recente. */
    List<VersaoDaOperacao> buscarProntas(Instant agora, int quantidadeMaxima);

    /**
     * Tira a operação da lista de prontas até o instante dado. Devolve a versão que ela passa a ter, ou vazio se outro
     * já a tomou ou alterou.
     */
    Optional<VersaoDaOperacao> tomar(VersaoDaOperacao pronta, Instant agora, Instant ate);

    /** Devolve vazio se a operação não existe. */
    Optional<OperacaoLida> buscar(UUID id);

    /** Devolve vazio se a operação já não está nessa versão. */
    Optional<OperacaoPortabilidade> buscarNaVersao(VersaoDaOperacao versao);

    /**
     * Grava o estado e os eventos novos da operação, se ela ainda estiver na versão em que foi lida. Depois disso ela
     * deve ser descartada: outra gravação repetiria os eventos.
     *
     * @throws org.springframework.dao.OptimisticLockingFailureException se outro a alterou depois da leitura
     */
    void atualizar(OperacaoPortabilidade operacao, long versaoLida);

    /** Devolve as parcelas da operação, que podem então ser pedidas em outra. */
    void liberarParcelas(OperacaoPortabilidade operacao);
}
