package br.com.portabilidade.infra.web;

import br.com.portabilidade.aplicacao.ConsultarAgenda;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AgendaController {

    private final ConsultarAgenda consultarAgenda;

    AgendaController(ConsultarAgenda consultarAgenda) {
        this.consultarAgenda = consultarAgenda;
    }

    @GetMapping("/api/beneficiarios/{beneficiarioId}/agenda")
    AgendaResponse consultar(@PathVariable @Identificador String beneficiarioId) {
        return AgendaResponse.de(beneficiarioId, consultarAgenda.consultar(beneficiarioId));
    }
}
