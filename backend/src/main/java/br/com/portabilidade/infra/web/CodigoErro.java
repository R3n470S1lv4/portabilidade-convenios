package br.com.portabilidade.infra.web;

import br.com.portabilidade.dominio.operacao.TipoFalha;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

/** Erros do contrato da API. Os textos são fixos para nenhum detalhe técnico chegar à resposta. */
enum CodigoErro {

    VALIDACAO(HttpStatus.BAD_REQUEST, "Dados inválidos",
            "Confira os dados enviados e tente novamente."),
    /** Uso incorreto da API, como 404, 405 e 415. O status é o de cada caso; 400 é só o padrão. */
    REQUISICAO_INVALIDA(HttpStatus.BAD_REQUEST, "Requisição inválida",
            "A API não atende a esta requisição."),
    SEM_AUTORIZACAO(HttpStatus.FORBIDDEN, "Autorização necessária",
            "O beneficiário ainda não autorizou nenhum convênio. Registre a autorização para consultar a agenda."),
    OPERACAO_NAO_ENCONTRADA(HttpStatus.NOT_FOUND, "Operação não encontrada",
            "Não há operação com este identificador."),
    CHAVE_IDEMPOTENCIA_CONFLITO(HttpStatus.CONFLICT, "Pedido em conflito",
            "Esta chave de idempotência já foi usada com outros dados. Use uma chave nova."),
    OPERACAO_FINALIZADA(HttpStatus.CONFLICT, "Operação finalizada",
            "A Central de Convênios já decidiu esta operação. Não há o que tentar de novo."),
    PARCELA_INELEGIVEL(HttpStatus.UNPROCESSABLE_CONTENT, "Parcela não disponível",
            "Uma ou mais parcelas não podem ser portadas. Nenhuma operação foi criada."),
    CENTRAL_RESPOSTA_INESPERADA(HttpStatus.BAD_GATEWAY, "Resposta inesperada da Central",
            "A Central de Convênios não respondeu como esperado. Tente novamente mais tarde."),
    CENTRAL_INDISPONIVEL(HttpStatus.SERVICE_UNAVAILABLE, "Central indisponível",
            "A Central de Convênios está indisponível. Tente novamente em instantes."),
    CENTRAL_TIMEOUT(HttpStatus.GATEWAY_TIMEOUT, "A Central demorou a responder",
            "A Central de Convênios não respondeu a tempo. Tente novamente em instantes."),
    ERRO_INTERNO(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno",
            "Não foi possível concluir a solicitação. Tente novamente mais tarde.");

    private final HttpStatus status;
    private final String titulo;
    private final String detalhe;

    CodigoErro(HttpStatus status, String titulo, String detalhe) {
        this.status = status;
        this.titulo = titulo;
        this.detalhe = detalhe;
    }

    static CodigoErro de(TipoFalha falhaDaCentral) {
        return switch (falhaDaCentral) {
            case INDISPONIBILIDADE -> CENTRAL_INDISPONIVEL;
            case TIMEOUT -> CENTRAL_TIMEOUT;
            case RESPOSTA_INESPERADA, RECUSA_TECNICA -> CENTRAL_RESPOSTA_INESPERADA;
        };
    }

    ProblemDetail criarProblema() {
        return criarProblemaComStatus(status);
    }

    ProblemDetail criarProblemaComStatus(HttpStatusCode status) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo);
        problema.setProperty("codigo", name());
        return problema;
    }
}
