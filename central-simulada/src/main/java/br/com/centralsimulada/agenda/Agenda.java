package br.com.centralsimulada.agenda;

import br.com.centralsimulada.falha.CentralIndisponivelException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;

/** Parcelas fictícias por beneficiário, com datas relativas ao dia em que a Central sobe. */
@Component
public class Agenda {

    private static final String BENEFICIARIO_PADRAO = "BENEF-001";
    private static final String BENEFICIARIO_SEM_PARCELAS = "BENEF-SEM-PARCELAS";
    private static final String BENEFICIARIO_COM_AGENDA_FORA = "BENEF-AGENDA-FORA";
    private static final List<String> BENEFICIARIOS_DOS_CENARIOS = List.of("BENEF-CONFIRMA", "BENEF-REJEITA",
            "BENEF-REJEITA-JA", "BENEF-TIMEOUT", "BENEF-INSTAVEL", "BENEF-INDISPONIVEL", "BENEF-LENTO");
    private static final int PARCELAS_POR_CENARIO = 6;
    private static final String CONVENIO_A = "CONV-A";
    private static final String CONVENIO_B = "CONV-B";
    private static final BigDecimal VALOR_A = new BigDecimal("350.00");
    private static final BigDecimal VALOR_B = new BigDecimal("189.90");
    private static final int DIA_DESCONTO = 5;

    private final Map<String, List<Parcela>> parcelasPorBeneficiario;

    public Agenda(Clock relogio) {
        LocalDate hoje = LocalDate.now(relogio);
        Map<String, List<Parcela>> parcelas = new HashMap<>();
        parcelas.put(BENEFICIARIO_PADRAO, parcelasDoPadrao(hoje));
        parcelas.put(BENEFICIARIO_SEM_PARCELAS, List.of());
        for (String beneficiario : BENEFICIARIOS_DOS_CENARIOS) {
            parcelas.put(beneficiario, parcelasDoCenario(beneficiario, hoje));
        }
        this.parcelasPorBeneficiario = Map.copyOf(parcelas);
    }

    public List<Parcela> doBeneficiario(String beneficiarioId) {
        if (beneficiarioId.equals(BENEFICIARIO_COM_AGENDA_FORA)) {
            throw new CentralIndisponivelException();
        }
        return parcelasPorBeneficiario.getOrDefault(beneficiarioId, List.of());
    }

    private static List<Parcela> parcelasDoPadrao(LocalDate hoje) {
        return List.of(
                parcela(BENEFICIARIO_PADRAO, 1, CONVENIO_A, VALOR_A, noMes(hoje, 1), StatusParcela.ABERTA),
                parcela(BENEFICIARIO_PADRAO, 2, CONVENIO_A, VALOR_A, noMes(hoje, 2), StatusParcela.ABERTA),
                parcela(BENEFICIARIO_PADRAO, 3, CONVENIO_A, VALOR_A, noMes(hoje, 3), StatusParcela.ABERTA),
                parcela(BENEFICIARIO_PADRAO, 4, CONVENIO_A, VALOR_A, noMes(hoje, 4), StatusParcela.ABERTA),
                parcela(BENEFICIARIO_PADRAO, 5, CONVENIO_B, VALOR_B, noMes(hoje, 1), StatusParcela.ABERTA),
                parcela(BENEFICIARIO_PADRAO, 6, CONVENIO_B, VALOR_B, noMes(hoje, 2), StatusParcela.ABERTA),
                parcela(BENEFICIARIO_PADRAO, 7, CONVENIO_B, VALOR_B, noMes(hoje, 3), StatusParcela.ABERTA),
                parcela(BENEFICIARIO_PADRAO, 8, CONVENIO_A, VALOR_A, noMes(hoje, -2), StatusParcela.LIQUIDADA),
                parcela(BENEFICIARIO_PADRAO, 9, CONVENIO_A, VALOR_A, noMes(hoje, -1), StatusParcela.ABERTA));
    }

    /** Uma parcela aberta por mês, a partir do mês que vem. */
    private static List<Parcela> parcelasDoCenario(String beneficiario, LocalDate hoje) {
        return IntStream.rangeClosed(1, PARCELAS_POR_CENARIO)
                .mapToObj(numero -> parcela(beneficiario, numero, CONVENIO_A, VALOR_A, noMes(hoje, numero),
                        StatusParcela.ABERTA))
                .toList();
    }

    private static Parcela parcela(String beneficiario, int numero, String convenio, BigDecimal valor, LocalDate data,
            StatusParcela status) {
        return new Parcela("%s-P%02d".formatted(beneficiario, numero), convenio, valor, data, status);
    }

    private static LocalDate noMes(LocalDate hoje, int meses) {
        return hoje.plusMonths(meses).withDayOfMonth(DIA_DESCONTO);
    }
}
