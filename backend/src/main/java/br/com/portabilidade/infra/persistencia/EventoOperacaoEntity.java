package br.com.portabilidade.infra.persistencia;

import br.com.portabilidade.dominio.operacao.EventoOperacao;
import br.com.portabilidade.dominio.operacao.StatusOperacao;
import br.com.portabilidade.dominio.operacao.TipoEvento;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
@Table(name = "evento_operacao")
class EventoOperacaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private UUID operacaoId;

    private Instant ocorridoEm;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private TipoEvento tipo;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private TipoFalha tipoFalha;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private StatusOperacao statusAnterior;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private StatusOperacao statusNovo;

    private String detalhe;

    protected EventoOperacaoEntity() {
        // Exigido pelo JPA.
    }

    private EventoOperacaoEntity(UUID operacaoId, EventoOperacao evento) {
        this.operacaoId = operacaoId;
        this.ocorridoEm = evento.ocorridoEm();
        this.tipo = evento.tipo();
        this.tipoFalha = evento.tipoFalha().orElse(null);
        this.statusAnterior = evento.statusAnterior().orElse(null);
        this.statusNovo = evento.statusNovo().orElse(null);
        this.detalhe = evento.detalhe().orElse(null);
    }

    static EventoOperacaoEntity de(UUID operacaoId, EventoOperacao evento) {
        return new EventoOperacaoEntity(operacaoId, evento);
    }

    EventoOperacao paraDominio() {
        return EventoOperacao.reconstruir(ocorridoEm, tipo, tipoFalha, statusAnterior, statusNovo, detalhe);
    }
}
