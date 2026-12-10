package br.com.portabilidade.infra.central;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RequisicaoCentralTest {

    @Test
    void toStringMostraSoMetodoECaminho() {
        URI endereco = URI.create("http://127.0.0.1:8081/operacoes-portabilidade");
        byte[] corpo = {1};

        RequisicaoCentral requisicao = RequisicaoCentral.envioIdempotente(endereco, UUID.randomUUID(), corpo);

        assertThat(requisicao).hasToString("RequisicaoCentral[POST /operacoes-portabilidade]");
    }
}
