package br.com.portabilidade.dominio.operacao;

public record ContaRecebimento(String banco, String agencia, String conta) {

    public ContaRecebimento {
        exigirTexto(banco, "banco");
        exigirTexto(agencia, "agencia");
        exigirTexto(conta, "conta");
    }

    private static void exigirTexto(String texto, String campo) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException(campo + " é obrigatório");
        }
    }

    /** Protegido: o gerado pelo record exibiria a conta em logs e exceções. */
    @Override
    public String toString() {
        return "ContaRecebimento[***]";
    }
}
