package br.com.centralsimulada.operacao;

import static br.com.centralsimulada.SorteioDeTeste.NUNCA_FALHA;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.centralsimulada.ClienteDaCentral.Resposta;
import br.com.centralsimulada.SorteioDeTeste;
import org.junit.jupiter.api.Test;

/** Cada chamada faz um sorteio; o primeiro registro faz outro, para a decisão. */
class ModoPadraoApiTest extends TesteDeCenario {

    private static final String BENEFICIARIO = "BENEF-001";
    private static final double INDISPONIVEL = 0.099;
    private static final double ATRASADA = 0.199;
    private static final double NORMAL = 0.2;
    private static final double REJEITA = 0.199;
    private static final double CONFIRMA = 0.2;

    private final String chave = novaChave();

    @Test
    void registroPodeFicarIndisponivelSemRegistrar() {
        sorteio.proximos(INDISPONIVEL);

        assertIndisponivel(registrarParcela(chave, BENEFICIARIO, "P01"));
        assertThat(registrarParcela(chave, BENEFICIARIO, "P02").codigo()).isEqualTo(202);
    }

    @Test
    void registroPodeAtrasarDepoisDeRegistrar() {
        sorteio.proximos(ATRASADA, CONFIRMA);

        Resposta atrasada = registrar(chave, BENEFICIARIO);
        assertThat(atrasada.codigo()).isEqualTo(202);
        assertThat(espera.esperas()).containsExactly(ATRASO_DA_RESPOSTA);

        Resposta reenvio = registrar(chave, BENEFICIARIO);
        assertThat(protocolo(reenvio)).isEqualTo(protocolo(atrasada));
    }

    @Test
    void consultaPodeFicarIndisponivelSemConsumirOAvisoDePendencia() {
        String protocolo = registrarNova(BENEFICIARIO);

        sorteio.proximos(INDISPONIVEL);
        assertIndisponivel(consultar(protocolo));
        assertThat(consultar(protocolo).codigo()).isEqualTo(200);
    }

    @Test
    void consultaPodeAtrasar() {
        String protocolo = registrarNova(BENEFICIARIO);

        sorteio.proximos(ATRASADA);
        assertThat(consultar(protocolo).codigo()).isEqualTo(200);
        assertThat(espera.esperas()).containsExactly(ATRASO_DA_RESPOSTA);
    }

    @Test
    void decisaoPodeSerRejeicaoENaoMudaComNovosSorteios() {
        sorteio.proximos(NORMAL, REJEITA);
        String protocolo = protocolo(registrar(chave, BENEFICIARIO));
        registrar(chave, BENEFICIARIO);

        relogio.avancar(ATRASO_DA_DECISAO);
        assertRejeitadaPorMargem(protocolo);
        assertRejeitadaPorMargem(protocolo);
    }

    @Test
    void decisaoConfirmadaNaoMudaComNovosSorteios() {
        sorteio.proximos(NORMAL, CONFIRMA);
        String protocolo = protocolo(registrar(chave, BENEFICIARIO));

        sorteio.proximos(NORMAL, REJEITA);
        registrar(chave, BENEFICIARIO);
        sorteio.reiniciar();

        relogio.avancar(ATRASO_DA_DECISAO);
        assertConfirmada(protocolo);
    }

    @Test
    void semAzarNoSorteioNadaFalha() {
        sorteio.fixar(NUNCA_FALHA);
        String protocolo = registrarNova(BENEFICIARIO);

        relogio.avancar(ATRASO_DA_DECISAO);
        assertConfirmada(protocolo);
        assertThat(espera.esperas()).isEmpty();
    }

    @Test
    void agendaEAutorizacaoNuncaFalham() {
        sorteio.fixar(SorteioDeTeste.SEMPRE_FALHA);

        Resposta agenda = central.get("/beneficiarios/BENEF-001/agenda");
        Resposta autorizacao = central.post("/autorizacoes",
                "{\"beneficiarioId\":\"BENEF-001\",\"convenioId\":\"CONV-A\"}");

        assertThat(agenda.codigo()).isEqualTo(200);
        // 200 se outro teste já autorizou o mesmo par.
        assertThat(autorizacao.codigo()).isIn(200, 201);
        assertThat(espera.esperas()).isEmpty();
    }
}
