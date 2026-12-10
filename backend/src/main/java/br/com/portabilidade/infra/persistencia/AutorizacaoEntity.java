package br.com.portabilidade.infra.persistencia;

import br.com.portabilidade.dominio.autorizacao.Autorizacao;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "autorizacao")
class AutorizacaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String autorizacaoId;
    private String beneficiarioId;
    private String convenioId;
    private Instant registradaEm;

    protected AutorizacaoEntity() {
        // Exigido pelo JPA.
    }

    private AutorizacaoEntity(Autorizacao autorizacao) {
        this.autorizacaoId = autorizacao.autorizacaoId();
        this.beneficiarioId = autorizacao.beneficiarioId();
        this.convenioId = autorizacao.convenioId();
        this.registradaEm = autorizacao.registradaEm();
    }

    static AutorizacaoEntity de(Autorizacao autorizacao) {
        return new AutorizacaoEntity(autorizacao);
    }

    Autorizacao paraDominio() {
        return new Autorizacao(autorizacaoId, beneficiarioId, convenioId, registradaEm);
    }
}
