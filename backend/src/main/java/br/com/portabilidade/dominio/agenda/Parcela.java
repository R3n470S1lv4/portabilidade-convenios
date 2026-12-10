package br.com.portabilidade.dominio.agenda;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Parcela da agenda. O status é texto porque pertence à Central, que pode criar outros. */
public record Parcela(String parcelaId, String convenioId, BigDecimal valor, LocalDate dataDesconto, String status) {

    private static final String ABERTA = "ABERTA";
    private static final int CASAS_DECIMAIS = 2;
    private static final int MAXIMO_DE_DIGITOS_INTEIROS = 13;
    // Folga para zeros à direita, como em 150.500.
    private static final int ESCALA_MAXIMA = 20;

    public Parcela {
        validarCampoObrigatorio("parcelaId", parcelaId);
        validarCampoObrigatorio("convenioId", convenioId);
        validarCampoObrigatorio("status", status);
        validarDataDesconto(dataDesconto);
        validarGrandezaDoValor(valor);
        validarValorPermitidoNoStatus(valor, status);
        valor = converterParaDuasCasas(valor);
    }

    public boolean estaAberta() {
        return status.equals(ABERTA);
    }

    public boolean temDescontoDepoisDe(LocalDate data) {
        return dataDesconto.isAfter(data);
    }

    private static void validarCampoObrigatorio(String nomeDoCampo, String valorDoCampo) {
        boolean naoFoiPreenchido = valorDoCampo == null || valorDoCampo.isBlank();
        if (naoFoiPreenchido) {
            throw new IllegalArgumentException(nomeDoCampo + " é obrigatório");
        }
    }

    private static void validarDataDesconto(LocalDate dataDesconto) {
        if (dataDesconto == null) {
            throw new IllegalArgumentException("dataDesconto é obrigatória");
        }
    }

    // Antes da conversão: com um expoente enorme, como 1e50000000, o setScale levaria dezenas de segundos.
    private static void validarGrandezaDoValor(BigDecimal valor) {
        if (valor == null) {
            throw new IllegalArgumentException("valor é obrigatório");
        }
        // Em long, porque com expoentes extremos a subtração não cabe em int.
        long digitosInteiros = (long) valor.precision() - valor.scale();
        boolean grandezaExcessiva = digitosInteiros > MAXIMO_DE_DIGITOS_INTEIROS || valor.scale() > ESCALA_MAXIMA;
        if (grandezaExcessiva) {
            throw new IllegalArgumentException("valor tem dígitos demais");
        }
    }

    private static void validarValorPermitidoNoStatus(BigDecimal valor, String status) {
        boolean negativo = valor.signum() < 0;
        if (negativo) {
            throw new IllegalArgumentException("valor não pode ser negativo");
        }
        boolean abertaSemValor = status.equals(ABERTA) && valor.signum() == 0;
        if (abertaSemValor) {
            throw new IllegalArgumentException("parcela aberta deve ter valor maior que zero");
        }
    }

    // Arredondar mudaria o valor da dívida: com mais casas, o valor é recusado.
    private static BigDecimal converterParaDuasCasas(BigDecimal valor) {
        try {
            return valor.setScale(CASAS_DECIMAIS, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("valor deve ter no máximo " + CASAS_DECIMAIS + " casas decimais", e);
        }
    }
}
