package br.com.portabilidade.dominio.operacao;

import org.apache.commons.lang3.StringUtils;

public record ContaRecebimento(String banco, String agencia, String conta) {

    private static final String MASCARA = "****";
    private static final int CARACTERES_VISIVEIS = 2;

    public ContaRecebimento {
        validarCampoObrigatorio("banco", banco);
        validarCampoObrigatorio("agencia", agencia);
        validarCampoObrigatorio("conta", conta);
    }

    private static void validarCampoObrigatorio(String nomeDoCampo, String valor) {
        if (StringUtils.isBlank(valor)) {
            throw new ContaRecebimentoInvalidaException(nomeDoCampo + " é obrigatório");
        }
    }

    /** Só os dois últimos caracteres, ou nenhum se isso revelasse a conta inteira. */
    public String contaMascarada() {
        if (conta.length() <= CARACTERES_VISIVEIS) {
            return MASCARA;
        }
        return MASCARA + StringUtils.right(conta, CARACTERES_VISIVEIS);
    }

    /** Protegido: o gerado pelo record exibiria a conta em logs e exceções. */
    @Override
    public String toString() {
        return "ContaRecebimento[***]";
    }
}
