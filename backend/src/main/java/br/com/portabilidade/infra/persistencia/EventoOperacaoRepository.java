package br.com.portabilidade.infra.persistencia;

import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/** Estende o Repository mais simples para não oferecer exclusão: um evento só pode ser incluído e lido. */
interface EventoOperacaoRepository extends Repository<EventoOperacaoEntity, Long> {

    EventoOperacaoEntity save(EventoOperacaoEntity evento);

    /** Em ordem cronológica; no mesmo instante, na ordem de gravação. */
    List<EventoOperacaoEntity> findByOperacaoIdOrderByOcorridoEmAscIdAsc(UUID operacaoId);
}
