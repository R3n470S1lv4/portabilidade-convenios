package br.com.centralsimulada.operacao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.centralsimulada.ClienteDaCentral.Resposta;
import br.com.centralsimulada.SorteioDeTeste;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Todos os testes rodam com o pior sorteio possível: os cenários previsíveis devem ignorá-lo (CA-07.3). */
class CenariosPrevisiveisApiTest extends TesteDeCenario {

    private static final Duration SEIS_MINUTOS = Duration.ofMinutes(6);

    private final String chave = novaChave();

    @BeforeEach
    void azarNoSorteio() {
        sorteio.fixar(SorteioDeTeste.SEMPRE_FALHA);
    }

    @Test
    void confirmaAposOAtraso() {
        String protocolo = registrarNova("BENEF-CONFIRMA");

        assertPendente(protocolo);
        relogio.avancar(ATRASO_DA_DECISAO);
        assertConfirmada(protocolo);
        assertThat(espera.esperas()).isEmpty();
    }

    @Test
    void rejeitaAposOAtraso() {
        String protocolo = registrarNova("BENEF-REJEITA");

        assertPendente(protocolo);
        relogio.avancar(ATRASO_DA_DECISAO);
        assertRejeitadaPorMargem(protocolo);
        assertThat(espera.esperas()).isEmpty();
    }

    @Test
    void recusaNoRegistroComMotivo() {
        for (int chamada = 1; chamada <= 3; chamada++) {
            Resposta registro = registrar(chave, "BENEF-REJEITA-JA");

            assertThat(registro.codigo()).isEqualTo(422);
            assertThat(registro.corpo()).isEqualTo("{\"motivo\":\"Margem consignável insuficiente\"}");
        }
    }

    @Test
    void timeoutAtrasaAsDuasPrimeirasRespostasEMantemOProtocolo() {
        List<Resposta> registros = List.of(
                registrar(chave, "BENEF-TIMEOUT"),
                registrar(chave, "BENEF-TIMEOUT"),
                registrar(chave, "BENEF-TIMEOUT"));

        assertThat(espera.esperas()).containsExactly(ATRASO_DA_RESPOSTA, ATRASO_DA_RESPOSTA);
        assertThat(registros).extracting(Resposta::codigo).containsOnly(202);
        assertThat(registros).extracting(TesteDeCenario::protocolo).containsOnly(protocolo(registros.get(0)));
    }

    // O tempo da decisão passa durante a espera: só estará confirmada se o registro veio antes.
    @Test
    void timeoutRegistraOPedidoAntesDeEsperar() {
        espera.aoEsperar(() -> relogio.avancar(ATRASO_DA_DECISAO));

        Resposta registro = registrar(chave, "BENEF-TIMEOUT");

        assertConfirmada(protocolo(registro));
    }

    @ParameterizedTest
    @CsvSource({"BENEF-INSTAVEL, 2", "BENEF-INDISPONIVEL, 5"})
    void ficaIndisponivelNasPrimeirasChamadasEDepoisConfirma(String beneficiario, int chamadasComFalha) {
        for (int chamada = 1; chamada <= chamadasComFalha; chamada++) {
            assertIndisponivel(registrar(chave, beneficiario));
        }
        Resposta registro = registrar(chave, beneficiario);

        assertThat(registro.codigo()).isEqualTo(202);
        assertThat(espera.esperas()).isEmpty();
        relogio.avancar(ATRASO_DA_DECISAO);
        assertConfirmada(protocolo(registro));
    }

    // Se a chamada indisponível tivesse registrado, a mesma chave com outro conteúdo daria 409.
    @Test
    void indisponivelNaoRegistraOPedido() {
        assertIndisponivel(registrarParcela(chave, "BENEF-INSTAVEL", "P01"));
        assertIndisponivel(registrarParcela(chave, "BENEF-INSTAVEL", "P01"));

        assertThat(registrarParcela(chave, "BENEF-INSTAVEL", "P02").codigo()).isEqualTo(202);
    }

    @Test
    void lentoFicaPendentePorSeisMinutosEDepoisConfirma() {
        String protocolo = registrarNova("BENEF-LENTO");

        relogio.avancar(SEIS_MINUTOS.minusMillis(1));
        assertPendente(protocolo);
        relogio.avancar(Duration.ofMillis(1));
        assertConfirmada(protocolo);
    }

    @Test
    void cadaNovaChaveRepeteOCenario() {
        registrar(chave, "BENEF-INSTAVEL");
        registrar(chave, "BENEF-INSTAVEL");
        registrar(chave, "BENEF-INSTAVEL");

        assertIndisponivel(registrar(novaChave(), "BENEF-INSTAVEL"));
    }

    @Test
    void cenarioPrevisivelNuncaSofreFalhaNaConsulta() {
        List<Resposta> consultas = new ArrayList<>();
        for (String beneficiario : List.of("BENEF-CONFIRMA", "BENEF-REJEITA", "BENEF-LENTO")) {
            consultas.add(consultar(registrarNova(beneficiario)));
        }

        assertThat(consultas).extracting(Resposta::codigo).containsOnly(200);
        assertThat(espera.esperas()).isEmpty();
    }

    @Test
    void beneficiarioForaDaTabelaSempreConfirma() {
        String protocolo = registrarNova("BENEF-QUALQUER");

        relogio.avancar(ATRASO_DA_DECISAO);
        assertConfirmada(protocolo);
        assertThat(espera.esperas()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"BENEF-REJEITA-JA", "BENEF-INDISPONIVEL"})
    void chaveReutilizadaConflitaAntesDeAplicarOCenario(String outroBeneficiario) {
        assertThat(registrar(chave, "BENEF-CONFIRMA").codigo()).isEqualTo(202);

        assertThat(registrar(chave, outroBeneficiario).codigo()).isEqualTo(409);
    }

    // Se o conflito contasse, o reenvio seria a terceira chamada, que já não atrasa.
    @Test
    void chamadaEmConflitoNaoAvancaOContador() {
        registrarParcela(chave, "BENEF-TIMEOUT", "P01");

        assertThat(registrarParcela(chave, "BENEF-TIMEOUT", "P02").codigo()).isEqualTo(409);

        registrarParcela(chave, "BENEF-TIMEOUT", "P01");
        assertThat(espera.esperas()).containsExactly(ATRASO_DA_RESPOSTA, ATRASO_DA_RESPOSTA);
    }
}
