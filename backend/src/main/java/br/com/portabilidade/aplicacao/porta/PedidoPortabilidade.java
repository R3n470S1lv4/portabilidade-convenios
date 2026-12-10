package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import java.util.List;
import java.util.UUID;

public record PedidoPortabilidade(UUID chaveIdempotencia, String beneficiarioId, List<String> parcelas,
        String credorCessionario, ContaRecebimento contaRecebimento) {

    public PedidoPortabilidade {
        validarChaveIdempotencia(chaveIdempotencia);
        validarCampoObrigatorio("beneficiarioId", beneficiarioId);
        validarParcelas(parcelas);
        validarCampoObrigatorio("credorCessionario", credorCessionario);
        validarContaRecebimento(contaRecebimento);
        parcelas = List.copyOf(parcelas);
    }

    private static void validarChaveIdempotencia(UUID chaveIdempotencia) {
        if (chaveIdempotencia == null) {
            throw new IllegalArgumentException("chaveIdempotencia é obrigatória");
        }
    }

    private static void validarParcelas(List<String> parcelas) {
        boolean semParcelas = parcelas == null || parcelas.isEmpty();
        if (semParcelas) {
            throw new IllegalArgumentException("ao menos uma parcela é obrigatória");
        }
        for (String parcelaId : parcelas) {
            validarCampoObrigatorio("parcelaId", parcelaId);
        }
    }

    private static void validarContaRecebimento(ContaRecebimento contaRecebimento) {
        if (contaRecebimento == null) {
            throw new IllegalArgumentException("contaRecebimento é obrigatória");
        }
    }

    private static void validarCampoObrigatorio(String nomeDoCampo, String valor) {
        boolean naoFoiPreenchido = valor == null || valor.isBlank();
        if (naoFoiPreenchido) {
            throw new IllegalArgumentException(nomeDoCampo + " é obrigatório");
        }
    }

    /** Protegido: o gerado pelo record exibiria a chave e a conta em logs e exceções. */
    @Override
    public String toString() {
        return "PedidoPortabilidade[beneficiarioId=" + beneficiarioId + ", parcelas=" + parcelas + "]";
    }
}
