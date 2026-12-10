package br.com.portabilidade.infra.persistencia;

import br.com.portabilidade.dominio.operacao.ParcelaDaOperacao;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.time.LocalDate;

@Embeddable
class ParcelaDaOperacaoEmbeddable {

    private String parcelaId;
    private String convenioId;
    private BigDecimal valor;
    private LocalDate dataDesconto;

    protected ParcelaDaOperacaoEmbeddable() {
        // Exigido pelo JPA.
    }

    private ParcelaDaOperacaoEmbeddable(ParcelaDaOperacao parcela) {
        this.parcelaId = parcela.parcelaId();
        this.convenioId = parcela.convenioId();
        this.valor = parcela.valor();
        this.dataDesconto = parcela.dataDesconto();
    }

    static ParcelaDaOperacaoEmbeddable de(ParcelaDaOperacao parcela) {
        return new ParcelaDaOperacaoEmbeddable(parcela);
    }

    ParcelaDaOperacao paraDominio() {
        return new ParcelaDaOperacao(parcelaId, convenioId, valor, dataDesconto);
    }
}
