package br.com.centralsimulada.operacao;

/** Em que condição a Central atende uma chamada. */
enum CondicaoDaChamada {
    NORMAL,
    /** Atende, mas demora a responder. */
    ATRASADA,
    /** Responde 503, sem atender. */
    INDISPONIVEL
}
