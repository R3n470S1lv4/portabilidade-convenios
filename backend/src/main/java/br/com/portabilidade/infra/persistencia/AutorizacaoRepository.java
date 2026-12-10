package br.com.portabilidade.infra.persistencia;

import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface AutorizacaoRepository extends JpaRepository<AutorizacaoEntity, Long> {

    Optional<AutorizacaoEntity> findByBeneficiarioIdAndConvenioId(String beneficiarioId, String convenioId);

    @Query("select a.convenioId from AutorizacaoEntity a where a.beneficiarioId = :beneficiarioId")
    Set<String> buscarConvenioIds(String beneficiarioId);
}
