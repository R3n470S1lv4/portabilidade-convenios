package br.com.portabilidade.aplicacao;

import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/** Identifica o conteúdo de um pedido, para saber se a mesma chave voltou com outro conteúdo. */
final class ImpressaoDoConteudo {

    private ImpressaoDoConteudo() {
    }

    static String calcular(PedidoDeOperacao pedido) {
        byte[] conteudo = montarFormaCanonica(pedido).getBytes(StandardCharsets.UTF_8);
        return HexFormat.of().formatHex(criarSha256().digest(conteudo));
    }

    // Cada valor vai precedido do seu tamanho: sem isso, "1" e "23" se confundiriam com "12" e "3".
    private static String montarFormaCanonica(PedidoDeOperacao pedido) {
        StringBuilder formaCanonica = new StringBuilder();
        for (String valor : listarValores(pedido)) {
            formaCanonica.append(valor.length()).append(':').append(valor);
        }
        return formaCanonica.toString();
    }

    // As parcelas ficam por último porque são as únicas em quantidade variável.
    private static List<String> listarValores(PedidoDeOperacao pedido) {
        ContaRecebimento conta = pedido.contaRecebimento();
        List<String> valores = new ArrayList<>();
        valores.add(pedido.beneficiarioId());
        valores.add(conta.banco());
        valores.add(conta.agencia());
        valores.add(conta.conta());
        valores.addAll(pedido.parcelaIds().stream().sorted().toList());
        return valores;
    }

    private static MessageDigest criarSha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("todo Java deve oferecer SHA-256", e);
        }
    }
}
