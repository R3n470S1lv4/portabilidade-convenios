package br.com.centralsimulada.operacao;

import br.com.centralsimulada.assinatura.FiltroAssinatura;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/operacoes-portabilidade")
class OperacaoController {

    private static final String SEGUNDOS_ATE_NOVA_CONSULTA = "2";

    private final Operacoes operacoes;
    private final Atendimento atendimento;

    OperacaoController(Operacoes operacoes, Atendimento atendimento) {
        this.operacoes = operacoes;
        this.atendimento = atendimento;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    Registro registrar(@RequestHeader(FiltroAssinatura.IDEMPOTENCIA) @NotBlank String chave,
            @Valid @RequestBody PedidoPortabilidade pedido) {
        return new Registro(atendimento.registrar(chave, pedido).protocolo());
    }

    @GetMapping("/{protocolo}")
    ResponseEntity<SituacaoResposta> consultar(@PathVariable String protocolo) {
        return operacoes.comProtocolo(protocolo)
                .map(this::situacaoAtual)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @ExceptionHandler(ChaveReutilizadaException.class)
    ResponseEntity<Void> chaveReutilizada() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    @ExceptionHandler(OperacaoRecusadaException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    Recusa operacaoRecusada(OperacaoRecusadaException recusa) {
        return new Recusa(recusa.motivo());
    }

    private ResponseEntity<SituacaoResposta> situacaoAtual(Operacao operacao) {
        return atendimento.consultar(operacao)
                .map(SituacaoResposta::de)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent()
                        .header(HttpHeaders.RETRY_AFTER, SEGUNDOS_ATE_NOVA_CONSULTA).build());
    }

    record Registro(String protocolo) {
    }

    record Recusa(String motivo) {
    }
}
