package br.com.portabilidade.infra.web;

import br.com.portabilidade.aplicacao.RegistrarAutorizacao;
import br.com.portabilidade.aplicacao.porta.ResultadoAutorizacao;
import br.com.portabilidade.aplicacao.porta.ResultadoAutorizacao.Nova;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AutorizacaoController {

    private final RegistrarAutorizacao registrarAutorizacao;

    AutorizacaoController(RegistrarAutorizacao registrarAutorizacao) {
        this.registrarAutorizacao = registrarAutorizacao;
    }

    @PostMapping("/api/autorizacoes")
    ResponseEntity<AutorizacaoResponse> registrar(@Valid @RequestBody AutorizacaoRequest pedido) {
        ResultadoAutorizacao resultado =
                registrarAutorizacao.registrar(pedido.beneficiarioId(), pedido.convenioId());

        HttpStatus status = resultado instanceof Nova ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(AutorizacaoResponse.de(resultado.autorizacao()));
    }
}
