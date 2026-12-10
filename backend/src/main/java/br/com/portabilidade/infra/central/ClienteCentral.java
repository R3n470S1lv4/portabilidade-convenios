package br.com.portabilidade.infra.central;

import static br.com.portabilidade.dominio.operacao.TipoFalha.INDISPONIBILIDADE;
import static br.com.portabilidade.dominio.operacao.TipoFalha.RECUSA_TECNICA;
import static br.com.portabilidade.dominio.operacao.TipoFalha.RESPOSTA_INESPERADA;
import static br.com.portabilidade.dominio.operacao.TipoFalha.TIMEOUT;

import br.com.portabilidade.aplicacao.porta.FalhaCentralException;
import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Set;
import org.apache.commons.lang3.ClassUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/** Envia requisições assinadas e só devolve respostas autênticas; o resto vira falha classificada. */
class ClienteCentral {

    private static final Logger LOG = LoggerFactory.getLogger(ClienteCentral.class);

    static final int LIMITE_DO_CORPO = 1024 * 1024;

    private static final int EXCESSO_DE_CHAMADAS = 429;
    private static final int PRIMEIRO_ERRO_DO_SERVIDOR = 500;
    private static final Set<Integer> RECUSAS_TECNICAS = Set.of(400, 401, 403, 404, 409);

    private final RestClient http;
    private final AssinaturaHttp assinatura;
    private final Duration timeoutResposta;

    ClienteCentral(RestClient http, AssinaturaHttp assinatura, Duration timeoutResposta) {
        this.http = http;
        this.assinatura = assinatura;
        this.timeoutResposta = timeoutResposta;
    }

    /** @throws FalhaCentralException se não houver resposta autêntica */
    RespostaCentral enviar(RequisicaoCentral requisicao) {
        HttpHeaders cabecalhos = assinatura.cabecalhosPara(requisicao);
        String correlacao = cabecalhos.getFirst(AssinaturaHttp.CORRELACAO);
        long inicio = System.nanoTime();
        try {
            return preparar(requisicao, cabecalhos)
                    .exchange((enviada, resposta) -> receber(resposta, correlacao));
        } catch (ResourceAccessException e) {
            Duration duracao = Duration.ofNanos(System.nanoTime() - inicio);
            if (tempoEsgotado(e, duracao)) {
                throw new FalhaCentralException(TIMEOUT, "tempo esgotado");
            }
            registrarOrigemNoLog(e);
            throw new FalhaCentralException(INDISPONIBILIDADE, "erro de rede");
        }
    }

    private RestClient.RequestHeadersSpec<?> preparar(RequisicaoCentral requisicao, HttpHeaders cabecalhos) {
        RestClient.RequestBodySpec chamada = http.method(requisicao.metodo())
                .uri(requisicao.endereco())
                .accept(MediaType.APPLICATION_JSON)
                .headers(destino -> destino.addAll(cabecalhos));
        if (requisicao.temCorpo()) {
            chamada.contentType(MediaType.APPLICATION_JSON).body(requisicao.corpo());
        }
        return chamada;
    }

    private RespostaCentral receber(ClientHttpResponse resposta, String correlacao) throws IOException {
        int codigo = resposta.getStatusCode().value();
        recusarCodigoDeErro(codigo);

        byte[] corpo = lerCorpo(resposta);
        HttpHeaders cabecalhos = resposta.getHeaders();
        boolean autentica = assinatura.respostaAutentica(codigo, cabecalhos, corpo, correlacao);
        if (!autentica) {
            throw new FalhaCentralException(RESPOSTA_INESPERADA, "assinatura ausente ou inválida");
        }
        return new RespostaCentral(codigo, AssinaturaHttp.retryAfter(cabecalhos), corpo);
    }

    // Antes da assinatura, porque estes erros podem vir sem ela e nenhum deles decide a operação.
    private static void recusarCodigoDeErro(int codigo) {
        boolean erroTemporario = codigo == EXCESSO_DE_CHAMADAS || codigo >= PRIMEIRO_ERRO_DO_SERVIDOR;
        if (erroTemporario) {
            throw new FalhaCentralException(INDISPONIBILIDADE, "HTTP " + codigo);
        }
        if (RECUSAS_TECNICAS.contains(codigo)) {
            throw new FalhaCentralException(RECUSA_TECNICA, "HTTP " + codigo);
        }
    }

    /** Lê no máximo um byte além do limite, o bastante para saber que ele foi ultrapassado. */
    private static byte[] lerCorpo(ClientHttpResponse resposta) throws IOException {
        byte[] corpo = resposta.getBody().readNBytes(LIMITE_DO_CORPO + 1);
        if (corpo.length > LIMITE_DO_CORPO) {
            throw new FalhaCentralException(RESPOSTA_INESPERADA, "resposta grande demais");
        }
        return corpo;
    }

    // Só o nome da classe, e só no log: a mensagem traz o endereço completo chamado, e o detalhe da falha
    // aparece para o operador.
    private static void registrarOrigemNoLog(ResourceAccessException erro) {
        LOG.warn("Erro de rede ao chamar a Central: {}", nomeDaClasseDeOrigem(erro));
    }

    private static String nomeDaClasseDeOrigem(ResourceAccessException erro) {
        Throwable origem = erro.getCause();
        return ClassUtils.getSimpleName(origem, "origem desconhecida");
    }

    // Se o prazo acaba durante a leitura do corpo, o Spring só fecha a conexão e o erro parece de rede.
    // A duração distingue os dois casos, porque nenhuma chamada passa do prazo.
    private boolean tempoEsgotado(ResourceAccessException erro, Duration duracao) {
        boolean usouTodoOPrazo = duracao.compareTo(timeoutResposta) >= 0;
        return usouTodoOPrazo || erro.contains(HttpTimeoutException.class);
    }
}
