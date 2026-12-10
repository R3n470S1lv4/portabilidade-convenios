package br.com.portabilidade.infra.persistencia;

import br.com.portabilidade.aplicacao.porta.VersaoDaOperacao;
import br.com.portabilidade.dominio.operacao.StatusOperacao;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface OperacaoRepository extends JpaRepository<OperacaoEntity, UUID> {

    Optional<OperacaoEntity> findByChaveIdempotencia(UUID chaveIdempotencia);

    @Query("""
            select new br.com.portabilidade.aplicacao.porta.VersaoDaOperacao(o.id, o.versao)
            from OperacaoEntity o
            where o.status = :pendente and o.proximaExecucaoEm <= :agora
            order by o.proximaExecucaoEm
            """)
    List<VersaoDaOperacao> buscarProntas(StatusOperacao pendente, Instant agora, Limit limite);

    // O incremento é manual porque a atualização em massa não aciona o @Version.
    @Modifying(clearAutomatically = true)
    @Query("""
            update OperacaoEntity o
            set o.proximaExecucaoEm = :ate, o.versao = o.versao + 1
            where o.id = :id and o.versao = :versao and o.status = :pendente and o.proximaExecucaoEm <= :agora
            """)
    int tomar(UUID id, long versao, StatusOperacao pendente, Instant agora, Instant ate);
}
