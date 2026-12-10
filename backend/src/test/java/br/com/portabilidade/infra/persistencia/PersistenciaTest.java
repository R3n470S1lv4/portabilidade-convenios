package br.com.portabilidade.infra.persistencia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import br.com.portabilidade.aplicacao.porta.Autorizacoes;
import br.com.portabilidade.aplicacao.porta.ParcelasReservadas;
import br.com.portabilidade.aplicacao.porta.ResultadoAutorizacao.JaExistente;
import br.com.portabilidade.aplicacao.porta.ResultadoAutorizacao.Nova;
import br.com.portabilidade.config.ChaveDeTeste;
import br.com.portabilidade.dominio.autorizacao.Autorizacao;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;

/** Sem transação por teste, porque ela esconderia o efeito da colisão. */
@SpringBootTest
@ContextConfiguration(initializers = ChaveDeTeste.class)
class PersistenciaTest {

    private static final Instant AGORA = Instant.parse("2030-01-10T15:00:00.123456Z");

    @Autowired
    private Autorizacoes autorizacoes;

    @Autowired
    private ParcelasReservadas parcelasReservadas;

    private BancoDeTeste banco;

    @BeforeEach
    void limparBanco(@Autowired JdbcTemplate jdbc) {
        banco = new BancoDeTeste(jdbc);
        banco.limpar();
    }

    @Test
    void autorizacaoGravadaEhDevolvidaIgual() {
        Autorizacao autorizacao = autorizacao("AUT-1", "CONV-A");

        assertThat(autorizacoes.registrar(autorizacao)).isEqualTo(new Nova(autorizacao));
        assertThat(autorizacoes.buscar("BENEF-001", "CONV-A")).contains(autorizacao);
    }

    @Test
    void autorizacaoNaoGravadaNaoEhEncontrada() {
        autorizacoes.registrar(autorizacao("AUT-1", "CONV-A"));

        assertThat(autorizacoes.buscar("BENEF-001", "CONV-B")).isEmpty();
        assertThat(autorizacoes.buscar("BENEF-002", "CONV-A")).isEmpty();
    }

    @Test
    void quemPerdeACorridaRecebeAAutorizacaoExistente() {
        Autorizacao vencedora = autorizacao("AUT-1", "CONV-A");
        Autorizacao perdedora = autorizacao("AUT-2", "CONV-A");
        autorizacoes.registrar(vencedora);

        assertThat(autorizacoes.registrar(perdedora)).isEqualTo(new JaExistente(vencedora));
        assertThat(banco.contarAutorizacoes()).isEqualTo(1);
    }

    @Test
    void outraViolacaoDoBancoNaoEhConfundidaComCorrida() {
        Autorizacao comIdLongoDemais = autorizacao("A".repeat(256), "CONV-A");

        assertThatExceptionOfType(DataIntegrityViolationException.class)
                .isThrownBy(() -> autorizacoes.registrar(comIdLongoDemais));
    }

    @Test
    void conveniosAutorizadosSaoSoOsDoBeneficiario() {
        banco.autorizar("BENEF-001", "CONV-A");
        banco.autorizar("BENEF-001", "CONV-B");
        banco.autorizar("BENEF-002", "CONV-C");

        assertThat(autorizacoes.buscarConveniosAutorizados("BENEF-001")).containsExactlyInAnyOrder("CONV-A", "CONV-B");
        assertThat(autorizacoes.buscarConveniosAutorizados("BENEF-003")).isEmpty();
    }

    @Test
    void parcelasReservadasSaoSoAsDoBeneficiario() {
        banco.reservar("BENEF-001", "P01");
        banco.reservar("BENEF-001", "P02");
        banco.reservar("BENEF-002", "P03");

        assertThat(parcelasReservadas.buscarIdsPorBeneficiario("BENEF-001")).containsExactlyInAnyOrder("P01", "P02");
        assertThat(parcelasReservadas.buscarIdsPorBeneficiario("BENEF-003")).isEmpty();
    }

    private static Autorizacao autorizacao(String autorizacaoId, String convenioId) {
        return new Autorizacao(autorizacaoId, "BENEF-001", convenioId, AGORA);
    }
}
