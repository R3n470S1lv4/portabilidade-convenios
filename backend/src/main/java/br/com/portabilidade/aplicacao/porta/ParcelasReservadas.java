package br.com.portabilidade.aplicacao.porta;

import java.util.Set;

/** Parcelas presas a uma operação de portabilidade. */
public interface ParcelasReservadas {

    Set<String> buscarIdsPorBeneficiario(String beneficiarioId);
}
