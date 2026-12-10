package br.com.portabilidade.infra.central;

import br.com.portabilidade.aplicacao.porta.PedidoPortabilidade;
import br.com.portabilidade.dominio.agenda.Parcela;
import br.com.portabilidade.dominio.agenda.ParcelaInvalidaException;
import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Corpos JSON do contrato da Central. Nos recebidos, qualquer campo pode faltar e vir nulo. */
final class MensagensCentral {

    private MensagensCentral() {
    }

    record PedidoAutorizacao(String beneficiarioId, String convenioId) {
    }

    record PedidoRegistro(String beneficiarioId, List<String> parcelas, String credorCessionario,
            Conta contaRecebimento) {

        static PedidoRegistro de(PedidoPortabilidade pedido) {
            return new PedidoRegistro(pedido.beneficiarioId(), pedido.parcelas(), pedido.credorCessionario(),
                    Conta.de(pedido.contaRecebimento()));
        }
    }

    record Conta(String banco, String agencia, String conta) {

        static Conta de(ContaRecebimento conta) {
            return new Conta(conta.banco(), conta.agencia(), conta.conta());
        }

        /** Protegido: o gerado pelo record exibiria a conta em logs e exceções. */
        @Override
        public String toString() {
            return "Conta[***]";
        }
    }

    record AutorizacaoRecebida(String autorizacaoId) {
    }

    record ParcelaRecebida(String parcelaId, String convenioId, BigDecimal valor, LocalDate dataDesconto,
            String status) {

        /** @throws ParcelaInvalidaException se a parcela for inválida */
        Parcela paraDominio() {
            return new Parcela(parcelaId, convenioId, valor, dataDesconto, status);
        }
    }

    record ProtocoloRecebido(String protocolo) {
    }

    record RecusaRecebida(String motivo) {
    }

    record SituacaoRecebida(String status, String motivoRejeicao) {
    }
}
