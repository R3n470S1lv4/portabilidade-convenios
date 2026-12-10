package br.com.portabilidade.infra.persistencia;

import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface ParcelaReservadaRepository extends JpaRepository<ParcelaReservadaEntity, Long> {

    @Query("select p.parcelaId from ParcelaReservadaEntity p where p.beneficiarioId = :beneficiarioId")
    Set<String> buscarParcelaIds(String beneficiarioId);

    @Modifying
    @Query("delete from ParcelaReservadaEntity p where p.operacaoId = :operacaoId")
    void excluirDaOperacao(UUID operacaoId);
}
