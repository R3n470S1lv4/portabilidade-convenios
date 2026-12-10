package br.com.portabilidade.dominio.operacao;

import org.apache.commons.lang3.StringUtils;

public record ContaRecebimento(String banco, String agencia, String conta) {

    public ContaRecebimento {
        validarCampoObrigatorio("banco", banco);
        validarCampoObrigatorio("agencia", agencia);
        validarCampoObrigatorio("conta", conta);
    }

    private static void validarCampoObrigatorio(String nomeDoCampo, String valor) {
        if (StringUtils.isBlank(valor)) {
            throw new IllegalArgumentException(nomeDoCampo + " é obrigatório");
        }
    }

    /** Protegido: o gerado pelo record exibiria a conta em logs e exceções. */
    @Override
    public String toString() {
        return "ContaRecebimento[***]";
    }
}
