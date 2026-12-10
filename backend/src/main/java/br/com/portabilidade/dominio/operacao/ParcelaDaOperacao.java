package br.com.portabilidade.dominio.operacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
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
            throw new ParcelaDaOperacaoInvalidaException(nomeDoCampo + " é obrigatório");
        }
    }

    private static void validarValor(BigDecimal valor) {
        boolean positivo = Objects.nonNull(valor) && valor.signum() > 0;
        if (!positivo) {
            throw new ParcelaDaOperacaoInvalidaException("valor deve ser maior que zero");
        }
    }

    private static void validarDataDesconto(LocalDate dataDesconto) {
        if (Objects.isNull(dataDesconto)) {
            throw new ParcelaDaOperacaoInvalidaException("dataDesconto é obrigatória");
        }
    }
}
