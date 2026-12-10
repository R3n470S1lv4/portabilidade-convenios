package br.com.centralsimulada.agenda;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Parcela(String parcelaId, String convenioId, BigDecimal valor, LocalDate dataDesconto,
        StatusParcela status) {
}
