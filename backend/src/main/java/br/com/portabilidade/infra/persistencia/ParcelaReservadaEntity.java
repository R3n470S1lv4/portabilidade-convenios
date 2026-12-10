package br.com.portabilidade.infra.persistencia;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "parcela_reservada")
class ParcelaReservadaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String beneficiarioId;
    private String parcelaId;
    private UUID operacaoId;

    protected ParcelaReservadaEntity() {
        // Exigido pelo JPA.
    }

    private ParcelaReservadaEntity(String beneficiarioId, String parcelaId, UUID operacaoId) {
        this.beneficiarioId = beneficiarioId;
        this.parcelaId = parcelaId;
        this.operacaoId = operacaoId;
    }

    static ParcelaReservadaEntity de(String beneficiarioId, String parcelaId, UUID operacaoId) {
        return new ParcelaReservadaEntity(beneficiarioId, parcelaId, operacaoId);
    }
}
