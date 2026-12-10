package br.com.portabilidade.dominio.operacao;

/** Em que ponto está o acompanhamento da operação junto à Central. */
public enum SituacaoAcompanhamento {
    AUTOMATICO,
    NOVA_TENTATIVA,
    FALHA_INTEGRACAO,
    EM_ANALISE_PROLONGADA,
    ENCERRADO
}
