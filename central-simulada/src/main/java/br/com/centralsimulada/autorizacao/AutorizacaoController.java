package br.com.centralsimulada.autorizacao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AutorizacaoController {

    private final Autorizacoes autorizacoes;

    AutorizacaoController(Autorizacoes autorizacoes) {
        this.autorizacoes = autorizacoes;
    }

    @PostMapping("/autorizacoes")
    ResponseEntity<Resposta> autorizar(@Valid @RequestBody Pedido pedido) {
        Autorizacao autorizacao = autorizacoes.autorizar(pedido.beneficiarioId(), pedido.convenioId());
        Resposta resposta = new Resposta(autorizacao.id());
        if (autorizacao instanceof Autorizacao.Nova) {
            return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
        }
        return ResponseEntity.ok(resposta);
    }

    record Pedido(@NotBlank String beneficiarioId, @NotBlank String convenioId) {
    }

    record Resposta(String autorizacaoId) {
    }
}
