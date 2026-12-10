package br.com.portabilidade.infra.web;

import br.com.portabilidade.aplicacao.ChaveIdempotenciaConflitoException;
import br.com.portabilidade.aplicacao.OperacaoNaoEncontradaException;
import br.com.portabilidade.aplicacao.ParcelasInelegiveisException;
import br.com.portabilidade.aplicacao.SemAutorizacaoException;
import br.com.portabilidade.aplicacao.porta.FalhaCentralException;
import br.com.portabilidade.dominio.operacao.OperacaoFinalizadaException;
import br.com.portabilidade.infra.log.LogDeErros;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestHeader;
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
    ProblemDetail responderOperacaoInexistente(OperacaoNaoEncontradaException e) {
        return CodigoErro.OPERACAO_NAO_ENCONTRADA.criarProblema();
    }

    @ExceptionHandler
    ProblemDetail responderConflitoDeChave(ChaveIdempotenciaConflitoException e) {
        return CodigoErro.CHAVE_IDEMPOTENCIA_CONFLITO.criarProblema();
    }

    @ExceptionHandler
    ProblemDetail responderOperacaoFinalizada(OperacaoFinalizadaException e) {
        return CodigoErro.OPERACAO_FINALIZADA.criarProblema();
    }

    @ExceptionHandler
    ProblemDetail responderParcelasInelegiveis(ParcelasInelegiveisException e) {
        ProblemDetail problema = CodigoErro.PARCELA_INELEGIVEL.criarProblema();
        problema.setProperty("parcelas", e.recusadas());
        return problema;
    }

    @ExceptionHandler
    ProblemDetail responderErroInesperado(Exception erro) {
        LogDeErros.registrarSemAMensagem(LOG, "Erro inesperado", erro);
        return CodigoErro.ERRO_INTERNO.criarProblema();
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders cabecalhos, HttpStatusCode status, WebRequest requisicao) {
        List<CampoInvalido> campos = listarCamposInvalidos(e.getFieldErrors());
        return responder(e, criarProblemaDeValidacao(campos), cabecalhos, status, requisicao);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException e,
            HttpHeaders cabecalhos, HttpStatusCode status, WebRequest requisicao) {
        List<CampoInvalido> campos = new ArrayList<>();
        for (ParameterValidationResult parametro : e.getParameterValidationResults()) {
            campos.addAll(listarCamposInvalidos(parametro));
        }
        return responder(e, criarProblemaDeValidacao(campos), cabecalhos, status, requisicao);
    }

    private static List<CampoInvalido> listarCamposInvalidos(ParameterValidationResult parametro) {
        // No corpo da requisição, os erros são dos campos dele.
        if (parametro instanceof ParameterErrors errosDoCorpo) {
            return listarCamposInvalidos(errosDoCorpo.getFieldErrors());
        }
        String nomeDoParametro = obterNomeNaRequisicao(parametro.getMethodParameter());
        List<CampoInvalido> campos = new ArrayList<>();
        for (MessageSourceResolvable erro : parametro.getResolvableErrors()) {
            campos.add(new CampoInvalido(nomeDoParametro, erro.getDefaultMessage()));
        }
        return campos;
    }

    private static List<CampoInvalido> listarCamposInvalidos(List<FieldError> erros) {
        List<CampoInvalido> campos = new ArrayList<>();
        for (FieldError erro : erros) {
            campos.add(new CampoInvalido(erro.getField(), erro.getDefaultMessage()));
        }
        return campos;
    }

    private static String obterNomeNaRequisicao(MethodParameter parametro) {
        RequestHeader cabecalho = parametro.getParameterAnnotation(RequestHeader.class);
        if (Objects.nonNull(cabecalho)) {
            return cabecalho.name();
        }
        return parametro.getParameterName();
    }

    /** Recebe as demais exceções do Spring MVC, como corpo ilegível ou caminho inexistente. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object corpoDoSpring,
            HttpHeaders cabecalhos, HttpStatusCode status, WebRequest requisicao) {
        if (status.is5xxServerError()) {
            LogDeErros.registrarSemAMensagem(LOG, "Erro inesperado", e);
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
        return CodigoErro.REQUISICAO_INVALIDA.criarProblemaComStatus(status);
    }

    private static ProblemDetail criarProblemaDeValidacao(List<CampoInvalido> campos) {
        // O Bean Validation não garante a ordem dos erros.
        List<CampoInvalido> emOrdem = campos.stream().sorted(Comparator.comparing(CampoInvalido::campo)).toList();
        ProblemDetail problema = CodigoErro.VALIDACAO.criarProblema();
        problema.setProperty("campos", emOrdem);
        return problema;
    }
}
