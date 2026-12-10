package br.com.portabilidade.infra.web;

import br.com.portabilidade.aplicacao.CriarOperacao;
import br.com.portabilidade.aplicacao.ResultadoCriacao;
import br.com.portabilidade.aplicacao.ResultadoCriacao.Nova;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
class OperacaoController {

    private final CriarOperacao criarOperacao;

    OperacaoController(CriarOperacao criarOperacao) {
        this.criarOperacao = criarOperacao;
    }

    // O cabeçalho é obrigatório, mas quem recusa a ausência é a validação, para apontar o campo como nos demais erros.
    @PostMapping("/api/operacoes")
    ResponseEntity<OperacaoResponse> criar(
            @RequestHeader(name = "Idempotency-Key", required = false) @TextoUuid String chaveIdempotencia,
            @Valid @RequestBody OperacaoRequest pedido) {
        ResultadoCriacao resultado = criarOperacao.criar(pedido.paraPedido(UUID.fromString(chaveIdempotencia)));
        OperacaoResponse corpo = OperacaoResponse.de(resultado.operacao());
        if (resultado instanceof Nova) {
            return ResponseEntity.created(URI.create("/api/operacoes/" + corpo.id())).body(corpo);
        }
        return ResponseEntity.ok(corpo);
    }
}
