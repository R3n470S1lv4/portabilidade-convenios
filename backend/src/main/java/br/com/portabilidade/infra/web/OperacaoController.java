package br.com.portabilidade.infra.web;

import br.com.portabilidade.aplicacao.ConsultarOperacoes;
import br.com.portabilidade.aplicacao.CriarOperacao;
import br.com.portabilidade.aplicacao.OperacaoNaoEncontradaException;
import br.com.portabilidade.aplicacao.ResultadoCriacao;
import br.com.portabilidade.aplicacao.ResultadoCriacao.Nova;
import br.com.portabilidade.aplicacao.TentarOperacaoNovamente;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class OperacaoController {

    private final CriarOperacao criarOperacao;
    private final ConsultarOperacoes consultarOperacoes;
    private final TentarOperacaoNovamente tentarOperacaoNovamente;

    OperacaoController(CriarOperacao criarOperacao, ConsultarOperacoes consultarOperacoes,
            TentarOperacaoNovamente tentarOperacaoNovamente) {
        this.criarOperacao = criarOperacao;
        this.consultarOperacoes = consultarOperacoes;
        this.tentarOperacaoNovamente = tentarOperacaoNovamente;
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

    @GetMapping("/api/operacoes")
    PainelResponse listar() {
        return PainelResponse.de(consultarOperacoes.listar());
    }

    @GetMapping("/api/operacoes/{id}")
    OperacaoResponse consultar(@PathVariable String id) {
        return OperacaoResponse.de(consultarOperacoes.obter(converterParaUuid(id)));
    }

    // Sem login, exigir JSON impede que outro site dispare a ação por um formulário.
    @PostMapping(path = "/api/operacoes/{id}/tentativas", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    OperacaoResponse tentarNovamente(@PathVariable String id) {
        return OperacaoResponse.de(tentarOperacaoNovamente.marcarNovaTentativa(converterParaUuid(id)));
    }

    // Para quem chama, um id malformado é apenas o de uma operação que não existe.
    private static UUID converterParaUuid(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            throw new OperacaoNaoEncontradaException();
        }
    }
}
