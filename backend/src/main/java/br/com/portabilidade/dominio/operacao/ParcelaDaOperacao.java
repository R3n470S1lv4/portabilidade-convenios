package br.com.portabilidade.dominio.operacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.apache.commons.lang3.StringUtils;

/** Retrato da parcela no momento da solicitação, copiado da agenda. */
public record ParcelaDaOperacao(String parcelaId, String convenioId, BigDecimal valor, LocalDate dataDesconto) {

    public ParcelaDaOperacao {
        validarCampoObrigatorio("parcelaId", parcelaId);
        validarCampoObrigatorio("convenioId", convenioId);
        validarValor(valor);
        validarDataDesconto(dataDesconto);
    }

    private static void validarCampoObrigatorio(String nomeDoCampo, String valorDoCampo) {
        if (StringUtils.isBlank(valorDoCampo)) {
            throw new IllegalArgumentException(nomeDoCampo + " é obrigatório");
        }
    }

    private static void validarValor(BigDecimal valor) {
        boolean positivo = valor != null && valor.signum() > 0;
        if (!positivo) {
            throw new IllegalArgumentException("valor deve ser maior que zero");
        }
    }

    private static void validarDataDesconto(LocalDate dataDesconto) {
        if (dataDesconto == null) {
            throw new IllegalArgumentException("dataDesconto é obrigatória");
        }
    }
}
