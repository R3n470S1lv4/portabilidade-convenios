package br.com.centralsimulada.agenda;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Parcelas fictícias por beneficiário, com datas relativas ao dia em que a Central sobe. */
@Component
public class Agenda {

    private static final String BENEFICIARIO = "BENEF-001";
    private static final String CONVENIO_A = "CONV-A";
    private static final String CONVENIO_B = "CONV-B";
    private static final BigDecimal VALOR_A = new BigDecimal("350.00");
    private static final BigDecimal VALOR_B = new BigDecimal("189.90");
    private static final int DIA_DESCONTO = 5;

    private final Map<String, List<Parcela>> parcelasPorBeneficiario;

    public Agenda(Clock relogio) {
        this.parcelasPorBeneficiario = Map.of(BENEFICIARIO, parcelasIniciais(LocalDate.now(relogio)));
    }

    public List<Parcela> doBeneficiario(String beneficiarioId) {
        return parcelasPorBeneficiario.getOrDefault(beneficiarioId, List.of());
    }

    private static List<Parcela> parcelasIniciais(LocalDate hoje) {
        return List.of(
                parcela(1, CONVENIO_A, VALOR_A, noMes(hoje, 1), StatusParcela.ABERTA),
                parcela(2, CONVENIO_A, VALOR_A, noMes(hoje, 2), StatusParcela.ABERTA),
                parcela(3, CONVENIO_A, VALOR_A, noMes(hoje, 3), StatusParcela.ABERTA),
                parcela(4, CONVENIO_A, VALOR_A, noMes(hoje, 4), StatusParcela.ABERTA),
                parcela(5, CONVENIO_B, VALOR_B, noMes(hoje, 1), StatusParcela.ABERTA),
                parcela(6, CONVENIO_B, VALOR_B, noMes(hoje, 2), StatusParcela.ABERTA),
                parcela(7, CONVENIO_B, VALOR_B, noMes(hoje, 3), StatusParcela.ABERTA),
                parcela(8, CONVENIO_A, VALOR_A, noMes(hoje, -2), StatusParcela.LIQUIDADA),
                parcela(9, CONVENIO_A, VALOR_A, noMes(hoje, -1), StatusParcela.ABERTA));
    }

    private static Parcela parcela(int numero, String convenio, BigDecimal valor, LocalDate data,
            StatusParcela status) {
        return new Parcela("%s-P%02d".formatted(BENEFICIARIO, numero), convenio, valor, data, status);
    }

    private static LocalDate noMes(LocalDate hoje, int meses) {
        return hoje.plusMonths(meses).withDayOfMonth(DIA_DESCONTO);
    }
}
