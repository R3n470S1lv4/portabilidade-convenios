package br.com.portabilidade.infra.web;

import br.com.portabilidade.aplicacao.PedidoDeOperacao;
import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.validator.constraints.UniqueElements;

record OperacaoRequest(
        @Identificador String beneficiarioId,
        @NotEmpty(message = "deve ter ao menos uma parcela")
        @UniqueElements(message = "não pode repetir parcelas")
        List<@Identificador String> parcelaIds,
        @NotNull(message = "é obrigatória") @Valid ContaRequest contaRecebimento) {

    OperacaoRequest {
        beneficiarioId = EspacosDasPontas.remover(beneficiarioId);
        parcelaIds = removerEspacosDasPontas(parcelaIds);
    }

    PedidoDeOperacao paraPedido(UUID chaveIdempotencia) {
        return new PedidoDeOperacao(chaveIdempotencia, beneficiarioId, parcelaIds, contaRecebimento.paraDominio());
    }

    /** Lista ausente continua nula, para a validação recusá-la. */
    private static List<String> removerEspacosDasPontas(List<String> textos) {
        if (Objects.isNull(textos)) {
            return null;
        }
        return textos.stream().map(EspacosDasPontas::remover).toList();
    }

    record ContaRequest(@DadoBancario String banco, @DadoBancario String agencia, @DadoBancario String conta) {

        ContaRecebimento paraDominio() {
            return new ContaRecebimento(banco, agencia, conta);
        }

        /** Protegido: o gerado pelo record exibiria a conta em logs e exceções. */
        @Override
        public String toString() {
            return "ContaRequest[***]";
        }
    }
}
