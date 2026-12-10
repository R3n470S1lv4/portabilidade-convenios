package br.com.centralsimulada.autorizacao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.centralsimulada.ClienteDaCentral.Resposta;
import br.com.centralsimulada.TesteDeApi;
import java.net.http.HttpRequest;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AutorizacaoApiTest extends TesteDeApi {

    @Test
    void autorizacaoRepetidaDevolveOMesmoId() {
        Resposta primeira = autorizar("BENEF-REPETIDO", "CONV-A");
        Resposta segunda = autorizar("BENEF-REPETIDO", "CONV-A");

        assertThat(primeira.codigo()).isEqualTo(201);
        assertThat(segunda.codigo()).isEqualTo(200);
        assertThat(id(primeira)).isNotBlank().isEqualTo(id(segunda));
    }

    @Test
    void paresDiferentesTemIdsDiferentes() {
        Resposta base = autorizar("BENEF-PARES", "CONV-A");
        Resposta outroConvenio = autorizar("BENEF-PARES", "CONV-B");
        Resposta outroBeneficiario = autorizar("BENEF-PARES-2", "CONV-A");

        assertThat(List.of(base, outroConvenio, outroBeneficiario)).allMatch(r -> r.codigo() == 201);
        assertThat(List.of(id(base), id(outroConvenio), id(outroBeneficiario))).doesNotHaveDuplicates();
    }

    @Test
    void autorizacoesSimultaneasCriamUmaSo() {
        List<Resposta> respostas = Stream.generate(() -> central.postAssincrono(
                        "/autorizacoes", corpo("BENEF-PARALELO", "CONV-A")))
                .limit(20).toList().stream().map(CompletableFuture::join).toList();

        assertThat(respostas).extracting(AutorizacaoApiTest::id).containsOnly(id(respostas.get(0)));
        assertThat(respostas).filteredOn(r -> r.codigo() == 201).hasSize(1);
        assertThat(respostas).filteredOn(r -> r.codigo() == 200).hasSize(19);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"beneficiarioId\":\"B\"}", "{\"beneficiarioId\":\" \",\"convenioId\":\"C\"}", "{"})
    void recusaCorpoInvalido(String corpo) {
        assertThat(central.post("/autorizacoes", corpo).codigo()).isEqualTo(400);
    }

    @Test
    void semAssinaturaNadaERegistrado() {
        String corpo = corpo("BENEF-SEM-ASSINATURA", "CONV-A");
        HttpRequest adulterada = central.assinada("POST", "/autorizacoes", corpo)
                .setHeader("X-Assinatura", "0".repeat(64)).build();

        assertThat(central.enviar(adulterada).join().codigo()).isEqualTo(401);
        assertThat(autorizar("BENEF-SEM-ASSINATURA", "CONV-A").codigo()).isEqualTo(201);
    }

    @Test
    void convenioForaRespondeSempre503() {
        for (int chamada = 1; chamada <= 3; chamada++) {
            assertThat(autorizar("BENEF-CONFIRMA", "CONV-FORA").codigo()).isEqualTo(503);
        }
    }

    private Resposta autorizar(String beneficiario, String convenio) {
        return central.post("/autorizacoes", corpo(beneficiario, convenio));
    }

    private static String id(Resposta resposta) {
        return resposta.json().get("autorizacaoId").asString();
    }

    private static String corpo(String beneficiario, String convenio) {
        return "{\"beneficiarioId\":\"%s\",\"convenioId\":\"%s\"}".formatted(beneficiario, convenio);
    }
}
