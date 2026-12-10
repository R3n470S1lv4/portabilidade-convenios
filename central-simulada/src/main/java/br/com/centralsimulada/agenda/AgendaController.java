package br.com.centralsimulada.agenda;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AgendaController {

    private final Agenda agenda;

    AgendaController(Agenda agenda) {
        this.agenda = agenda;
    }

    @GetMapping("/beneficiarios/{beneficiarioId}/agenda")
    List<Parcela> consultar(@PathVariable String beneficiarioId) {
        return agenda.doBeneficiario(beneficiarioId);
    }
}
