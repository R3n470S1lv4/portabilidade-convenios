package br.com.centralsimulada.operacao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record PedidoPortabilidade(
        @NotBlank String beneficiarioId,
        @NotEmpty List<@NotBlank String> parcelas,
        @NotBlank String credorCessionario,
        @NotNull @Valid ContaRecebimento contaRecebimento) {

    public record ContaRecebimento(@NotBlank String banco, @NotBlank String agencia, @NotBlank String conta) {
    }
}
