package br.com.portabilidade.dominio.autorizacao;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;

/** Opt-in do beneficiário para consultar as suas parcelas em um convênio. */
public record Autorizacao(String autorizacaoId, String beneficiarioId, String convenioId, Instant registradaEm) {

    public Autorizacao {
        validarCampoObrigatorio("autorizacaoId", autorizacaoId);
        validarCampoObrigatorio("beneficiarioId", beneficiarioId);
        validarCampoObrigatorio("convenioId", convenioId);
        validarRegistradaEm(registradaEm);
        // O banco guarda microssegundos: sem o corte, a resposta do registro difere da leitura posterior.
        registradaEm = registradaEm.truncatedTo(ChronoUnit.MICROS);
    }

    private static void validarCampoObrigatorio(String nomeDoCampo, String valor) {
        if (StringUtils.isBlank(valor)) {
            throw new AutorizacaoInvalidaException(nomeDoCampo + " é obrigatório");
        }
    }

    private static void validarRegistradaEm(Instant registradaEm) {
        if (Objects.isNull(registradaEm)) {
            throw new AutorizacaoInvalidaException("registradaEm é obrigatória");
        }
    }
}
