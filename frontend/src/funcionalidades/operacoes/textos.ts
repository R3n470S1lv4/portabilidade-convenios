import type {
  SituacaoAcompanhamento, SituacaoDaConta, Status, TipoDeEvento, TipoDeFalha,
} from '../../api/operacoes';

export const STATUS: Readonly<Record<Status, string>> = {
  PENDENTE: 'Pendente',
  CONFIRMADA: 'Confirmada',
  REJEITADA: 'Rejeitada',
};

export const SITUACAO_DA_CONTA: Readonly<Record<SituacaoDaConta, string>> = {
  SOLICITADA: 'Solicitada',
  VIGENTE: 'Vigente',
  NAO_APLICADA: 'Não aplicada',
};

/** Só as situações que pedem a atenção do operador. */
export const ALERTA_DO_ACOMPANHAMENTO: Readonly<Partial<Record<SituacaoAcompanhamento, string>>> = {
  FALHA_INTEGRACAO: 'Com falha de integração',
  EM_ANALISE_PROLONGADA: 'Em análise na Central',
};

/** Só as situações em que o acompanhamento parou e o operador pode tentar de novo. */
export const AVISO_DO_ACOMPANHAMENTO: Readonly<Partial<Record<SituacaoAcompanhamento, readonly string[]>>> = {
  FALHA_INTEGRACAO: [
    'Não conseguimos obter a resposta da Central de Convênios. Sua solicitação está salva, mas ainda não sabemos se foi aceita.',
    'Você pode tentar novamente agora ou voltar mais tarde. Não é preciso criar outra solicitação.',
  ],
  EM_ANALISE_PROLONGADA: [
    'A Central ainda está analisando sua solicitação. Você pode verificar novamente agora ou mais tarde.',
  ],
};

export const EVENTO: Readonly<Record<TipoDeEvento, string>> = {
  OPERACAO_SOLICITADA: 'Operação solicitada',
  PROTOCOLO_RECEBIDO: 'Protocolo recebido',
  FALHA_INTEGRACAO: 'Falha de integração',
  TENTATIVAS_ESGOTADAS: 'Tentativas automáticas esgotadas',
  ACOMPANHAMENTO_PAUSADO: 'Acompanhamento automático pausado',
  NOVA_TENTATIVA: 'Nova tentativa',
  CONFIRMADA: 'Operação confirmada',
  REJEITADA: 'Operação rejeitada',
  CONTA_ATUALIZADA: 'Conta de recebimento atualizada',
};

export const TIPO_DA_FALHA: Readonly<Record<TipoDeFalha, string>> = {
  INDISPONIBILIDADE: 'Central indisponível',
  TIMEOUT: 'Tempo de resposta esgotado',
  RESPOSTA_INESPERADA: 'Resposta inesperada da Central',
  RECUSA_TECNICA: 'Recusa técnica da Central',
};

export function descreverMudancaDeStatus(anterior: Status | null, novo: Status): string {
  return anterior === null ? STATUS[novo] : `de ${STATUS[anterior]} para ${STATUS[novo]}`;
}
