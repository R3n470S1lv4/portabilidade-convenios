package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;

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
        if (Objects.isNull(chaveIdempotencia)) {
            throw new PedidoPortabilidadeInvalidoException("chaveIdempotencia é obrigatória");
        }
    }

    private static void validarParcelas(List<String> parcelas) {
        if (ObjectUtils.isEmpty(parcelas)) {
            throw new PedidoPortabilidadeInvalidoException("ao menos uma parcela é obrigatória");
        }
        for (String parcelaId : parcelas) {
            validarCampoObrigatorio("parcelaId", parcelaId);
        }
    }

    private static void validarContaRecebimento(ContaRecebimento contaRecebimento) {
        if (Objects.isNull(contaRecebimento)) {
            throw new PedidoPortabilidadeInvalidoException("contaRecebimento é obrigatória");
        }
    }

    private static void validarCampoObrigatorio(String nomeDoCampo, String valor) {
        if (StringUtils.isBlank(valor)) {
            throw new PedidoPortabilidadeInvalidoException(nomeDoCampo + " é obrigatório");
        }
    }

    /** Protegido: o gerado pelo record exibiria a chave e a conta em logs e exceções. */
    @Override
    public String toString() {
        return "PedidoPortabilidade[beneficiarioId=" + beneficiarioId + ", parcelas=" + parcelas + "]";
    }
}
