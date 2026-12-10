package br.com.portabilidade.infra.persistencia;

import br.com.portabilidade.aplicacao.porta.Autorizacoes;
import br.com.portabilidade.aplicacao.porta.ResultadoAutorizacao;
import br.com.portabilidade.aplicacao.porta.ResultadoAutorizacao.JaExistente;
import br.com.portabilidade.aplicacao.porta.ResultadoAutorizacao.Nova;
import br.com.portabilidade.dominio.autorizacao.Autorizacao;
import java.util.Optional;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
class AutorizacoesJpa implements Autorizacoes {

    private final AutorizacaoRepository repositorio;

    AutorizacoesJpa(AutorizacaoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<Autorizacao> buscar(String beneficiarioId, String convenioId) {
        return repositorio.findByBeneficiarioIdAndConvenioId(beneficiarioId, convenioId)
                .map(AutorizacaoEntity::paraDominio);
    }

    @Override
    public Set<String> buscarConveniosAutorizados(String beneficiarioId) {
        return Set.copyOf(repositorio.buscarConvenioIds(beneficiarioId));
    }

    // Sem @Transactional: a colisão inutiliza a transação, então a leitura precisa de outra.
    @Override
    public ResultadoAutorizacao registrar(Autorizacao autorizacao) {
        try {
            return gravar(autorizacao);
        } catch (DataIntegrityViolationException e) {
            return buscar(autorizacao.beneficiarioId(), autorizacao.convenioId())
                    .map(JaExistente::new)
                    .orElseThrow(() -> e);
        }
    }

    private Nova gravar(Autorizacao autorizacao) {
        AutorizacaoEntity gravada = repositorio.saveAndFlush(AutorizacaoEntity.de(autorizacao));
        return new Nova(gravada.paraDominio());
    }
}
