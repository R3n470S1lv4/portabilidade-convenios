package br.com.portabilidade.dominio.autorizacao;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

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
        boolean naoFoiPreenchido = valor == null || valor.isBlank();
        if (naoFoiPreenchido) {
            throw new IllegalArgumentException(nomeDoCampo + " é obrigatório");
        }
    }

    private static void validarRegistradaEm(Instant registradaEm) {
        if (registradaEm == null) {
            throw new IllegalArgumentException("registradaEm é obrigatória");
        }
    }
}
