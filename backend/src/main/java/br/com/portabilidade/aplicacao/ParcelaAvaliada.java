package br.com.portabilidade.aplicacao;

import br.com.portabilidade.dominio.agenda.Elegibilidade;
import br.com.portabilidade.dominio.agenda.Parcela;

public record ParcelaAvaliada(Parcela parcela, Elegibilidade elegibilidade) {
}
