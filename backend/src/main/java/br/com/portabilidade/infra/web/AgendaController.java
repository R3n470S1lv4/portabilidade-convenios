package br.com.portabilidade.infra.web;

import br.com.portabilidade.aplicacao.ConsultarAgenda;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AgendaController {

    private static final boolean TROCAR_VAZIO_POR_NULO = false;

    private final ConsultarAgenda consultarAgenda;

    AgendaController(ConsultarAgenda consultarAgenda) {
        this.consultarAgenda = consultarAgenda;
    }

    @InitBinder
    void removerEspacosDasPontas(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(TROCAR_VAZIO_POR_NULO));
    }

    @GetMapping("/api/beneficiarios/{beneficiarioId}/agenda")
    AgendaResponse consultar(@PathVariable @Identificador String beneficiarioId) {
        return AgendaResponse.de(beneficiarioId, consultarAgenda.consultar(beneficiarioId));
    }
}
