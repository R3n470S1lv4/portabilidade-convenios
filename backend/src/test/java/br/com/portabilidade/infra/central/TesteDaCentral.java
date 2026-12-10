package br.com.portabilidade.infra.central;

import br.com.portabilidade.aplicacao.porta.PedidoPortabilidade;
import br.com.portabilidade.aplicacao.porta.ResultadoConsulta;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro;
import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;

/** Base dos testes do cliente: uma Central de teste por método e um pedido de exemplo. */
abstract class TesteDaCentral {

    static final UUID CHAVE = UUID.fromString("22222222-2222-4222-8222-222222222222");
    static final PedidoPortabilidade PEDIDO = new PedidoPortabilidade(CHAVE, "BENEF-001",
            List.of("P01", "P02"), "CREDORA-X", new ContaRecebimento("001", "0042", "98765-4"));

    final CentralDeTeste central = new CentralDeTeste();

    @AfterEach
    void encerrar() {
        central.close();
    }

    String autorizar(RespostaDeTeste resposta) {
        central.responder(resposta);
        return central.cliente().autorizar("BENEF-001", "CONV-A");
    }

    ResultadoRegistro registrar(RespostaDeTeste resposta) {
        central.responder(resposta);
        return central.cliente().registrar(PEDIDO);
    }

    ResultadoConsulta consultar(RespostaDeTeste resposta) {
        central.responder(resposta);
        return central.cliente().consultar("PROT-1");
    }
}
