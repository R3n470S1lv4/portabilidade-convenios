package br.com.portabilidade.infra.central;

import static br.com.portabilidade.dominio.operacao.TipoFalha.RESPOSTA_INESPERADA;

import br.com.portabilidade.aplicacao.porta.CentralConvenios;
import br.com.portabilidade.aplicacao.porta.FalhaCentralException;
import br.com.portabilidade.aplicacao.porta.PedidoPortabilidade;
import br.com.portabilidade.aplicacao.porta.ResultadoConsulta;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro;
import br.com.portabilidade.dominio.agenda.Parcela;
import br.com.portabilidade.dominio.agenda.ParcelaInvalidaException;
import br.com.portabilidade.dominio.operacao.MotivoRejeicao;
import br.com.portabilidade.infra.central.MensagensCentral.AutorizacaoRecebida;
import br.com.portabilidade.infra.central.MensagensCentral.ParcelaRecebida;
import br.com.portabilidade.infra.central.MensagensCentral.PedidoAutorizacao;
import br.com.portabilidade.infra.central.MensagensCentral.PedidoRegistro;
import br.com.portabilidade.infra.central.MensagensCentral.ProtocoloRecebido;
import br.com.portabilidade.infra.central.MensagensCentral.RecusaRecebida;
import br.com.portabilidade.infra.central.MensagensCentral.SituacaoRecebida;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Traduz as operações da porta para o contrato HTTP da Central. */
class CentralConveniosHttp implements CentralConvenios {

    private static final String AUTORIZACOES = "/autorizacoes";
    private static final String AGENDA = "/beneficiarios/{beneficiarioId}/agenda";
    private static final String OPERACOES = "/operacoes-portabilidade";
    private static final String OPERACAO = "/operacoes-portabilidade/{protocolo}";

    private static final int OK = 200;
    private static final int CRIADO = 201;
    private static final int ACEITO = 202;
    private static final int SEM_CONTEUDO = 204;
    private static final int RECUSADO = 422;

    // Os tamanhos das colunas que guardam os identificadores.
    private static final int TAMANHO_MAXIMO_DO_AUTORIZACAO_ID = 255;
    private static final int TAMANHO_MAXIMO_DO_PROTOCOLO = 255;

    private final ClienteCentral cliente;
    private final URI url;
    private final JsonMapper json;

    CentralConveniosHttp(ClienteCentral cliente, URI url, JsonMapper json) {
        this.cliente = cliente;
        this.url = url;
        this.json = json;
    }

    @Override
    public String autorizar(String beneficiarioId, String convenioId) {
        byte[] corpo = json.writeValueAsBytes(new PedidoAutorizacao(beneficiarioId, convenioId));
        RespostaCentral resposta = cliente.enviar(RequisicaoCentral.envio(montarEndereco(AUTORIZACOES), corpo));

        return switch (resposta.codigo()) {
            case OK, CRIADO -> lerAutorizacaoId(resposta);
            default -> throw codigoInesperado(resposta);
        };
    }

    @Override
    public List<Parcela> consultarAgenda(String beneficiarioId) {
        RespostaCentral resposta = cliente.enviar(RequisicaoCentral.consulta(montarEndereco(AGENDA, beneficiarioId)));

        return switch (resposta.codigo()) {
            case OK -> lerParcelas(resposta);
            default -> throw codigoInesperado(resposta);
        };
    }

    @Override
    public ResultadoRegistro registrar(PedidoPortabilidade pedido) {
        byte[] corpo = json.writeValueAsBytes(PedidoRegistro.de(pedido));
        RequisicaoCentral requisicao =
                RequisicaoCentral.envioIdempotente(montarEndereco(OPERACOES), pedido.chaveIdempotencia(), corpo);
        try {
            return interpretarRegistro(cliente.enviar(requisicao));
        } catch (FalhaCentralException e) {
            return new ResultadoRegistro.Falha(e.tipo(), e.detalhe());
        }
    }

    @Override
    public ResultadoConsulta consultar(String protocolo) {
        RequisicaoCentral requisicao = RequisicaoCentral.consulta(montarEndereco(OPERACAO, protocolo));
        try {
            return interpretarConsulta(cliente.enviar(requisicao));
        } catch (FalhaCentralException e) {
            return new ResultadoConsulta.Falha(e.tipo(), e.detalhe());
        }
    }

    private ResultadoRegistro interpretarRegistro(RespostaCentral resposta) {
        return switch (resposta.codigo()) {
            case ACEITO -> new ResultadoRegistro.Aceito(lerProtocolo(resposta));
            case RECUSADO -> new ResultadoRegistro.Recusado(lerMotivoDaRecusa(resposta));
            default -> throw codigoInesperado(resposta);
        };
    }

    private ResultadoConsulta interpretarConsulta(RespostaCentral resposta) {
        return switch (resposta.codigo()) {
            case OK -> lerSituacao(resposta);
            case SEM_CONTEUDO -> pendente(resposta);
            default -> throw codigoInesperado(resposta);
        };
    }

    private String lerAutorizacaoId(RespostaCentral resposta) {
        AutorizacaoRecebida recebida = ler(resposta, AutorizacaoRecebida.class);
        String autorizacaoId = obterCampoObrigatorio("autorizacaoId", recebida.autorizacaoId());
        if (autorizacaoId.length() > TAMANHO_MAXIMO_DO_AUTORIZACAO_ID) {
            throw inesperada("autorizacaoId longo demais");
        }
        return autorizacaoId;
    }

    private List<Parcela> lerParcelas(RespostaCentral resposta) {
        List<Parcela> parcelas = new ArrayList<>();
        for (ParcelaRecebida recebida : ler(resposta, ParcelaRecebida[].class)) {
            parcelas.add(converter(recebida));
        }
        return List.copyOf(parcelas);
    }

    private static Parcela converter(ParcelaRecebida recebida) {
        if (Objects.isNull(recebida)) {
            throw inesperada("parcela inválida");
        }
        try {
            return recebida.paraDominio();
        } catch (ParcelaInvalidaException e) {
            throw inesperada("parcela inválida");
        }
    }

    private String lerProtocolo(RespostaCentral resposta) {
        ProtocoloRecebido recebido = ler(resposta, ProtocoloRecebido.class);
        String protocolo = obterCampoObrigatorio("protocolo", recebido.protocolo());
        if (mudariaOCaminho(protocolo)) {
            throw inesperada("protocolo inválido");
        }
        if (protocolo.length() > TAMANHO_MAXIMO_DO_PROTOCOLO) {
            throw inesperada("protocolo longo demais");
        }
        return protocolo;
    }

    private MotivoRejeicao lerMotivoDaRecusa(RespostaCentral resposta) {
        if (!resposta.temCorpo()) {
            return MotivoRejeicao.naoInformado();
        }
        return motivo(ler(resposta, RecusaRecebida.class).motivo());
    }

    private ResultadoConsulta lerSituacao(RespostaCentral resposta) {
        SituacaoRecebida situacao = ler(resposta, SituacaoRecebida.class);
        String status = obterCampoObrigatorio("status", situacao.status());

        return switch (status) {
            case "PENDENTE" -> ResultadoConsulta.Pendente.semEspera();
            case "CONFIRMADA" -> new ResultadoConsulta.Confirmada();
            case "REJEITADA" -> new ResultadoConsulta.Rejeitada(motivo(situacao.motivoRejeicao()));
            default -> throw inesperada("status desconhecido");
        };
    }

    private static ResultadoConsulta pendente(RespostaCentral resposta) {
        return resposta.espera()
                .map(ResultadoConsulta.Pendente::comEspera)
                .orElseGet(ResultadoConsulta.Pendente::semEspera);
    }

    private static MotivoRejeicao motivo(String textoRecebido) {
        return Objects.isNull(textoRecebido) ? MotivoRejeicao.naoInformado() : MotivoRejeicao.informado(textoRecebido);
    }

    private <T> T ler(RespostaCentral resposta, Class<T> tipo) {
        T conteudo = converterJson(resposta.corpo(), tipo);
        // O JSON "null" é válido para o Jackson, mas não traz conteúdo.
        if (Objects.isNull(conteudo)) {
            throw inesperada("corpo ilegível");
        }
        return conteudo;
    }

    // A causa não segue adiante: a mensagem do Jackson pode trazer trechos do corpo.
    private <T> T converterJson(byte[] corpo, Class<T> tipo) {
        try {
            return json.readValue(corpo, tipo);
        } catch (JacksonException e) {
            throw inesperada("corpo ilegível");
        }
    }

    private static String obterCampoObrigatorio(String nomeDoCampo, String valor) {
        if (StringUtils.isBlank(valor)) {
            throw inesperada(nomeDoCampo + " ausente");
        }
        return valor;
    }

    private static FalhaCentralException codigoInesperado(RespostaCentral resposta) {
        return inesperada("HTTP " + resposta.codigo());
    }

    private static FalhaCentralException inesperada(String detalhe) {
        return new FalhaCentralException(RESPOSTA_INESPERADA, detalhe);
    }

    /** Os identificadores são codificados para não alterarem o caminho chamado. */
    private URI montarEndereco(String caminho, String... identificadores) {
        for (String identificador : identificadores) {
            validarIdentificadorNoCaminho(identificador);
        }
        return UriComponentsBuilder.fromUri(url).path(caminho).encode()
                .buildAndExpand((Object[]) identificadores)
                .toUri();
    }

    private static void validarIdentificadorNoCaminho(String identificador) {
        if (mudariaOCaminho(identificador)) {
            throw new IdentificadorInvalidoException("identificador não pode ser . ou ..");
        }
    }

    // Em um endereço, "." e ".." sobem ou repetem o nível, e a codificação não os altera.
    private static boolean mudariaOCaminho(String identificador) {
        return ".".equals(identificador) || "..".equals(identificador);
    }
}
