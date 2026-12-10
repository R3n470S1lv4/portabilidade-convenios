package br.com.portabilidade.aplicacao;

import br.com.portabilidade.dominio.agenda.MotivoInelegibilidade;

/** Por que uma parcela pedida não pode entrar na operação. */
public enum MotivoRecusa {
    /** Fora da agenda ou de convênio não autorizado. A resposta não distingue, para não revelar a parcela. */
    NAO_ENCONTRADA,
    STATUS_NAO_ABERTA,
    DATA_NAO_FUTURA,
    EM_OPERACAO;

    static MotivoRecusa de(MotivoInelegibilidade motivo) {
        return switch (motivo) {
            case STATUS_NAO_ABERTA -> STATUS_NAO_ABERTA;
            case DATA_NAO_FUTURA -> DATA_NAO_FUTURA;
            case EM_OPERACAO -> EM_OPERACAO;
        };
    }
}
