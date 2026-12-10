package br.com.portabilidade.infra.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.FalhaCentralException;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class AutorizacaoApiTest extends TesteDaApi {

    private static final String AUTORIZACAO = """
            {"autorizacaoId": "AUT-1", "beneficiarioId": "BENEF-001", "convenioId": "CONV-A",
             "registradaEm": "2030-01-10T02:30:00Z"}
            """;

    @Test
    void autorizacaoNovaDevolve201EFicaGravada() {
        centralAutoriza("BENEF-001", "CONV-A");

        MvcTestResult resposta = registrarAutorizacao("BENEF-001", "CONV-A");

        assertThat(resposta).hasStatus(201).bodyJson().isStrictlyEqualTo(AUTORIZACAO);
        assertThat(banco.contarAutorizacoes()).isEqualTo(1);
    }

    @Test
    void autorizacaoRepetidaDevolve200ComAMesmaSemChamarACentralDeNovo() {
        centralAutoriza("BENEF-001", "CONV-A");
        registrarAutorizacao("BENEF-001", "CONV-A");

        MvcTestResult resposta = registrarAutorizacao("BENEF-001", "CONV-A");

        assertThat(resposta).hasStatus(200).bodyJson().isStrictlyEqualTo(AUTORIZACAO);
        assertThat(banco.contarAutorizacoes()).isEqualTo(1);
        verify(central, times(1)).autorizar("BENEF-001", "CONV-A");
    }

    // A Central só responde quando as duas chamadas chegaram: ambas passaram pela consulta local sem achar nada.
    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void autorizacoesSimultaneasGravamUmaSo(CapturedOutput saida) {
        CyclicBarrier asDuasChegaram = new CyclicBarrier(2);
        when(central.autorizar("BENEF-001", "CONV-A")).thenAnswer(chamada -> {
            asDuasChegaram.await(10, TimeUnit.SECONDS);
            return "AUT-1";
        });

        List<MvcTestResult> respostas = executarDuasVezesAoMesmoTempo();

        assertThat(respostas).extracting(resposta -> resposta.getResponse().getStatus())
                .containsExactlyInAnyOrder(201, 200);
        assertThat(respostas).allSatisfy(resposta ->
                assertThat(resposta).bodyJson().isStrictlyEqualTo(AUTORIZACAO));
        assertThat(banco.contarAutorizacoes()).isEqualTo(1);
        // Ao recusar a segunda gravação, o banco repete os valores na mensagem de erro.
        assertThat(saida).doesNotContain("BENEF-001", "CONV-A", "AUT-1");
    }

    @Test
    void espacosDasPontasSaoRemovidos() {
        centralAutoriza("BENEF-001", "CONV-A");

        MvcTestResult resposta = registrarAutorizacao("  BENEF-001 ", " CONV-A  ");

        assertThat(resposta).hasStatus(201).bodyJson().isStrictlyEqualTo(AUTORIZACAO);
    }

    @Test
    void identificadorDeCinquentaCaracteresEhAceito() {
        String noLimite = "B".repeat(50);
        centralAutoriza(noLimite, "CONV-A");

        assertThat(registrarAutorizacao(noLimite, "CONV-A")).hasStatus(201);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "A/B", "..", "A B", "ação", "A\\nB",
        "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB"})
    void identificadorInvalidoDevolve400SemChamarACentral(String invalido) {
        MvcTestResult semBeneficiario = registrarAutorizacao(invalido, "CONV-A");
        MvcTestResult semConvenio = registrarAutorizacao("BENEF-001", invalido);

        assertThat(semBeneficiario).hasStatus(400).bodyJson()
                .extractingPath("$.campos[*].campo").isEqualTo(List.of("beneficiarioId"));
        assertThat(semConvenio).hasStatus(400).bodyJson()
                .extractingPath("$.campos[*].campo").isEqualTo(List.of("convenioId"));
        verifyNoInteractions(central);
        assertThat(banco.contarAutorizacoes()).isZero();
    }

    @Test
    void camposAusentesSaoTodosInformados() {
        MvcTestResult resposta = registrarAutorizacao("{}");

        assertThat(resposta).hasStatus(400).bodyJson()
                .extractingPath("$.campos[*].campo").isEqualTo(List.of("beneficiarioId", "convenioId"));
    }

    @ParameterizedTest
    @EnumSource(TipoFalha.class)
    void falhaDaCentralNaoGravaNada(TipoFalha tipo) {
        when(central.autorizar(any(), any())).thenThrow(new FalhaCentralException(tipo, "falha de teste"));

        assertThat(registrarAutorizacao("BENEF-001", "CONV-A")).hasStatus5xxServerError();
        assertThat(banco.contarAutorizacoes()).isZero();
    }

    @Test
    void depoisDeUmaFalhaUmaNovaTentativaFunciona() {
        when(central.autorizar("BENEF-001", "CONV-A"))
                .thenThrow(new FalhaCentralException(TipoFalha.TIMEOUT, "falha de teste"))
                .thenReturn("AUT-1");
        registrarAutorizacao("BENEF-001", "CONV-A");

        assertThat(registrarAutorizacao("BENEF-001", "CONV-A")).hasStatus(201);
    }

    @Test
    void registrarAutorizacaoNaoConsultaAAgenda() {
        centralAutoriza("BENEF-001", "CONV-A");

        registrarAutorizacao("BENEF-001", "CONV-A");

        verify(central, never()).consultarAgenda(any());
    }

    private void centralAutoriza(String beneficiarioId, String convenioId) {
        when(central.autorizar(beneficiarioId, convenioId)).thenReturn("AUT-1");
    }

    private List<MvcTestResult> executarDuasVezesAoMesmoTempo() {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            CompletableFuture<MvcTestResult> primeira =
                    CompletableFuture.supplyAsync(() -> registrarAutorizacao("BENEF-001", "CONV-A"), executor);
            CompletableFuture<MvcTestResult> segunda =
                    CompletableFuture.supplyAsync(() -> registrarAutorizacao("BENEF-001", "CONV-A"), executor);
            return List.of(primeira.join(), segunda.join());
        } finally {
            executor.shutdownNow();
        }
    }
}
