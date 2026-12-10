package br.com.portabilidade.infra.web;

import br.com.portabilidade.aplicacao.SemAutorizacaoException;
import br.com.portabilidade.aplicacao.porta.FalhaCentralException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Traduz as exceções para os erros do contrato. O detalhe técnico fica só no log. */
@RestControllerAdvice
class TratadorDeErros extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(TratadorDeErros.class);

    @ExceptionHandler
    ProblemDetail responderFalhaDaCentral(FalhaCentralException falha) {
        LOG.warn(falha.getMessage());
        return CodigoErro.de(falha.tipo()).criarProblema();
    }

    @ExceptionHandler
    ProblemDetail responderFaltaDeAutorizacao(SemAutorizacaoException e) {
        return CodigoErro.SEM_AUTORIZACAO.criarProblema();
    }

    @ExceptionHandler
    ProblemDetail responderErroInesperado(Exception erro) {
        registrarNoLogSemAMensagem(erro);
        return CodigoErro.ERRO_INTERNO.criarProblema();
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders cabecalhos, HttpStatusCode status, WebRequest requisicao) {
        List<CampoInvalido> campos = new ArrayList<>();
        for (FieldError erro : e.getFieldErrors()) {
            campos.add(new CampoInvalido(erro.getField(), erro.getDefaultMessage()));
        }
        return responder(e, criarProblemaDeValidacao(campos), cabecalhos, status, requisicao);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException e,
            HttpHeaders cabecalhos, HttpStatusCode status, WebRequest requisicao) {
        List<CampoInvalido> campos = new ArrayList<>();
        for (ParameterValidationResult parametro : e.getParameterValidationResults()) {
            String nomeDoParametro = parametro.getMethodParameter().getParameterName();
            for (MessageSourceResolvable erro : parametro.getResolvableErrors()) {
                campos.add(new CampoInvalido(nomeDoParametro, erro.getDefaultMessage()));
            }
        }
        return responder(e, criarProblemaDeValidacao(campos), cabecalhos, status, requisicao);
    }

    /** Recebe as demais exceções do Spring MVC, como corpo ilegível ou caminho inexistente. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object corpoDoSpring,
            HttpHeaders cabecalhos, HttpStatusCode status, WebRequest requisicao) {
        if (status.is5xxServerError()) {
            registrarNoLogSemAMensagem(e);
        }
        return responder(e, criarProblemaPara(status), cabecalhos, status, requisicao);
    }

    private ResponseEntity<Object> responder(Exception e, ProblemDetail problema, HttpHeaders cabecalhos,
            HttpStatusCode status, WebRequest requisicao) {
        return super.handleExceptionInternal(e, problema, cabecalhos, status, requisicao);
    }

    private static ProblemDetail criarProblemaPara(HttpStatusCode status) {
        if (status.is5xxServerError()) {
            return CodigoErro.ERRO_INTERNO.criarProblema();
        }
        if (status.isSameCodeAs(HttpStatus.BAD_REQUEST)) {
            return criarProblemaDeValidacao(List.of());
        }
        return criarProblemaForaDoContrato(status);
    }

    private static ProblemDetail criarProblemaDeValidacao(List<CampoInvalido> campos) {
        // O Bean Validation não garante a ordem dos erros.
        List<CampoInvalido> emOrdem = campos.stream().sorted(Comparator.comparing(CampoInvalido::campo)).toList();
        ProblemDetail problema = CodigoErro.VALIDACAO.criarProblema();
        problema.setProperty("campos", emOrdem);
        return problema;
    }

    // Erros de uso da API, como 404 e 405: o contrato não lhes dá código.
    private static ProblemDetail criarProblemaForaDoContrato(HttpStatusCode status) {
        ProblemDetail problema =
                ProblemDetail.forStatusAndDetail(status, "A API não atende a esta requisição.");
        problema.setTitle("Requisição não atendida");
        return problema;
    }

    // A mensagem pode trazer dados do usuário, como o valor recusado pelo banco.
    private static void registrarNoLogSemAMensagem(Exception erro) {
        Throwable causa = NestedExceptionUtils.getMostSpecificCause(erro);
        Throwable semMensagem = new Throwable(causa.getClass().getName());
        semMensagem.setStackTrace(causa.getStackTrace());
        LOG.error("Erro inesperado: {}{}", erro.getClass().getName(), descreverErroSql(erro), semMensagem);
    }

    /** Devolve só os códigos do banco, ou vazio se a falha não veio dele. */
    private static String descreverErroSql(Throwable erro) {
        return buscarErroSql(erro)
                .map(sql -> " (SQLState " + sql.getSQLState() + ", código " + sql.getErrorCode() + ")")
                .orElse("");
    }

    private static Optional<SQLException> buscarErroSql(Throwable erro) {
        for (Throwable atual = erro; atual != null; atual = atual.getCause()) {
            if (atual instanceof SQLException erroSql) {
                return Optional.of(erroSql);
            }
        }
        return Optional.empty();
    }
}
