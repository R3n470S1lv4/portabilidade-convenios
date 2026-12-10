package br.com.portabilidade.dominio.operacao;

/** Por que uma chamada à Central não teve resposta aproveitável. */
public enum TipoFalha {
    INDISPONIBILIDADE,
    TIMEOUT,
    RESPOSTA_INESPERADA,
    RECUSA_TECNICA
}
