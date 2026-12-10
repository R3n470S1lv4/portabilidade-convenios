package br.com.centralsimulada.operacao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Objects;

public record PedidoPortabilidade(
        @NotBlank String beneficiarioId,
        @NotEmpty List<@NotBlank String> parcelas,
        @NotBlank String credorCessionario,
        @NotNull @Valid ContaRecebimento contaRecebimento) {

    public record ContaRecebimento(@NotBlank String banco, @NotBlank String agencia, @NotBlank String conta) {

        private static final int DIGITOS_VISIVEIS = 2;

        /** Mascarado: o gerado pelo record exibiria a conta completa em logs e exceções. */
        @Override
        public String toString() {
            return "ContaRecebimento[***" + finalDaConta() + "]";
        }

        private String finalDaConta() {
            if (Objects.isNull(conta)) {
                return "";
            }
            String digitos = conta.replaceAll("\\D", "");
            int inicioDoFinal = digitos.length() - DIGITOS_VISIVEIS;
            boolean contaCurta = inicioDoFinal <= 0;
            return contaCurta ? "" : digitos.substring(inicioDoFinal);
        }
    }
}
