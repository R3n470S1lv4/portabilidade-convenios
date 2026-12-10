package br.com.portabilidade.infra.persistencia;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface OperacaoRepository extends JpaRepository<OperacaoEntity, UUID> {

    Optional<OperacaoEntity> findByChaveIdempotencia(UUID chaveIdempotencia);
}
