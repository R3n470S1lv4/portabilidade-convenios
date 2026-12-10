package br.com.portabilidade.infra.persistencia;

import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/** Estende o Repository mais simples para não oferecer exclusão: um evento só pode ser incluído e lido. */
interface EventoOperacaoRepository extends Repository<EventoOperacaoEntity, Long> {

    EventoOperacaoEntity save(EventoOperacaoEntity evento);

    List<EventoOperacaoEntity> findByOperacaoIdOrderById(UUID operacaoId);
}
