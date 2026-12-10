package br.com.centralsimulada.operacao;

import br.com.centralsimulada.config.SimuladorProperties;
import java.util.random.RandomGenerator;

/** Falha ocasionalmente, por sorteio. */
class ModoPadrao implements Cenario {

    private final SimuladorProperties.Falhas falhas;
    private final RandomGenerator sorteio;

    ModoPadrao(SimuladorProperties.Falhas falhas, RandomGenerator sorteio) {
        this.falhas = falhas;
        this.sorteio = sorteio;
    }

    @Override
    public CondicaoDaChamada aoRegistrar(int numeroDaChamada) {
        return sortearCondicao();
    }

    @Override
    public CondicaoDaChamada aoConsultar() {
        return sortearCondicao();
    }

    @Override
    public SituacaoOperacao decidir() {
        boolean sorteouRejeicao = sorteio.nextDouble() < falhas.rejeicao();
        if (sorteouRejeicao) {
            return SituacaoOperacao.rejeitada(Cenarios.MOTIVO_REJEICAO);
        }
        return SituacaoOperacao.confirmada();
    }

    /** Um só número decide entre as duas falhas, para que cada uma ocorra exatamente na proporção configurada. */
    private CondicaoDaChamada sortearCondicao() {
        double sorteado = sorteio.nextDouble();
        double limiteDaIndisponibilidade = falhas.indisponibilidade();
        double limiteDoAtraso = limiteDaIndisponibilidade + falhas.atraso();

        if (sorteado < limiteDaIndisponibilidade) {
            return CondicaoDaChamada.INDISPONIVEL;
        }
        if (sorteado < limiteDoAtraso) {
            return CondicaoDaChamada.ATRASADA;
        }
        return CondicaoDaChamada.NORMAL;
    }
}
