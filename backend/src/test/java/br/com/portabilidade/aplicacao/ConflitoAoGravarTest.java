package br.com.portabilidade.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.FilaDeOperacoes;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Recusado;
import br.com.portabilidade.dominio.operacao.MotivoRejeicao;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.StatusOperacao;
import br.com.portabilidade.dominio.operacao.TipoEvento;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;

/** A operação muda depois de recarregada e antes de gravada: só o @Version percebe. */
@ExtendWith(OutputCaptureExtension.class)
class ConflitoAoGravarTest extends TesteDoProcessamento {

    @MockitoSpyBean
    private FilaDeOperacoes filaObservada;

    @Test
    void resultadoEhDescartadoInteiro(CapturedOutput saida) {
        OperacaoPortabilidade operacao = criarOperacao(CHAVE, "P01");
        when(central.registrar(any())).thenAnswer(chamada -> {
            outroGravaLogoAposARecarga(operacao.id());
            return new Recusado(MotivoRejeicao.naoInformado());
        });

        processarProntas();

        assertThat(saida).contains("descartado").contains(operacao.id().toString());
        assertThat(lerOperacao().situacao().status()).isEqualTo(StatusOperacao.PENDENTE);
        assertThat(lerTiposDosEventos()).containsExactly(TipoEvento.OPERACAO_SOLICITADA);
        assertThat(banco.contarReservas()).isEqualTo(1);
    }

    private void outroGravaLogoAposARecarga(UUID operacaoId) {
        // Abaixo do proxy de transação, que recusaria a chamada feita aqui só para configurar o teste.
        FilaDeOperacoes semTransacao = AopTestUtils.getUltimateTargetObject(filaObservada);
        doAnswer(chamada -> {
            Object recarregada = chamada.callRealMethod();
            gravarEmOutraTransacao(operacaoId);
            return recarregada;
        }).when(semTransacao).buscarNaVersao(any());
    }

    // Em outra thread, porque a transação do código testado pertence a esta.
    private void gravarEmOutraTransacao(UUID operacaoId) {
        CompletableFuture.runAsync(() -> banco.incrementarVersao(operacaoId))
                .orTimeout(10, TimeUnit.SECONDS)
                .join();
    }
}
