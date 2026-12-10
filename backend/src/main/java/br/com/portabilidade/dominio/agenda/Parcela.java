package br.com.portabilidade.dominio.agenda;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Parcela da agenda. O status é texto porque pertence à Central, que pode criar outros. */
public record Parcela(String parcelaId, String convenioId, BigDecimal valor, LocalDate dataDesconto, String status) {

    private static final int CASAS_DECIMAIS = 2;

    public Parcela {
        exigirTexto(parcelaId, "parcelaId");
        exigirTexto(convenioId, "convenioId");
        exigirTexto(status, "status");
        if (dataDesconto == null) {
            throw new IllegalArgumentException("dataDesconto é obrigatória");
        }
        valor = comDuasCasas(valor);
    }

    private static void exigirTexto(String texto, String campo) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException(campo + " é obrigatório");
        }
    }

    // Arredondar mudaria o valor da dívida: com mais casas, o valor é recusado.
    private static BigDecimal comDuasCasas(BigDecimal valor) {
        if (valor == null) {
            throw new IllegalArgumentException("valor é obrigatório");
        }
        try {
            return valor.setScale(CASAS_DECIMAIS, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("valor deve ter no máximo " + CASAS_DECIMAIS + " casas decimais", e);
        }
    }
}
