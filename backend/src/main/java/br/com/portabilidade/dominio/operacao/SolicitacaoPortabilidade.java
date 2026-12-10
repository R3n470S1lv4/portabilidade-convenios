package br.com.portabilidade.dominio.operacao;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;

/** O que foi pedido. Nunca muda depois que a operação nasce. */
public record SolicitacaoPortabilidade(UUID chaveIdempotencia, String impressaoConteudo, String beneficiarioId,
        String credorCessionario, List<ParcelaDaOperacao> parcelas, ContaRecebimento contaRecebimento) {

    private static final Comparator<ParcelaDaOperacao> POR_DATA_E_ID =
            Comparator.comparing(ParcelaDaOperacao::dataDesconto).thenComparing(ParcelaDaOperacao::parcelaId);

    public SolicitacaoPortabilidade {
        validarChaveIdempotencia(chaveIdempotencia);
        validarCampoObrigatorio("impressaoConteudo", impressaoConteudo);
        validarCampoObrigatorio("beneficiarioId", beneficiarioId);
        validarCampoObrigatorio("credorCessionario", credorCessionario);
        validarParcelas(parcelas);
        validarContaRecebimento(contaRecebimento);
        // O banco não guarda a ordem: sem isto, a resposta da criação difere da leitura posterior.
        parcelas = parcelas.stream().sorted(POR_DATA_E_ID).toList();
    }

    private static void validarChaveIdempotencia(UUID chaveIdempotencia) {
        if (Objects.isNull(chaveIdempotencia)) {
            throw new SolicitacaoPortabilidadeInvalidaException("chaveIdempotencia é obrigatória");
        }
    }

    private static void validarCampoObrigatorio(String nomeDoCampo, String valor) {
        if (StringUtils.isBlank(valor)) {
            throw new SolicitacaoPortabilidadeInvalidaException(nomeDoCampo + " é obrigatório");
        }
    }

    private static void validarParcelas(List<ParcelaDaOperacao> parcelas) {
        if (ObjectUtils.isEmpty(parcelas)) {
            throw new SolicitacaoPortabilidadeInvalidaException("ao menos uma parcela é obrigatória");
        }
        long idsDistintos = parcelas.stream().map(ParcelaDaOperacao::parcelaId).distinct().count();
        boolean temRepetida = idsDistintos < parcelas.size();
        if (temRepetida) {
            throw new SolicitacaoPortabilidadeInvalidaException("a mesma parcela não pode aparecer duas vezes");
        }
    }

    private static void validarContaRecebimento(ContaRecebimento contaRecebimento) {
        if (Objects.isNull(contaRecebimento)) {
            throw new SolicitacaoPortabilidadeInvalidaException("contaRecebimento é obrigatória");
        }
    }

    /** Protegido: o gerado pelo record exibiria a chave e a impressão da conta em logs e exceções. */
    @Override
    public String toString() {
        return "SolicitacaoPortabilidade[beneficiarioId=" + beneficiarioId + "]";
    }
}
