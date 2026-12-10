package br.com.portabilidade.aplicacao;

import br.com.portabilidade.aplicacao.porta.OperacaoComEventos;
import br.com.portabilidade.aplicacao.porta.Operacoes;
import br.com.portabilidade.aplicacao.porta.ResumoDaOperacao;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultarOperacoes {

    private final Operacoes operacoes;

    public ConsultarOperacoes(Operacoes operacoes) {
        this.operacoes = operacoes;
    }

    /** Devolve todas, da mais recente à mais antiga. */
    @Transactional(readOnly = true)
    public List<ResumoDaOperacao> listar() {
        return operacoes.listarResumos();
    }

    /** @throws OperacaoNaoEncontradaException se ela não existir */
    @Transactional(readOnly = true)
    public OperacaoComEventos obter(UUID id) {
        return operacoes.buscarPeloId(id).orElseThrow(OperacaoNaoEncontradaException::new);
    }
}
