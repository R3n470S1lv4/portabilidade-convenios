package br.com.portabilidade.aplicacao;

import br.com.portabilidade.aplicacao.porta.Autorizacoes;
import br.com.portabilidade.aplicacao.porta.CentralConvenios;
import br.com.portabilidade.aplicacao.porta.ResultadoAutorizacao;
import br.com.portabilidade.aplicacao.porta.ResultadoAutorizacao.JaExistente;
import br.com.portabilidade.dominio.autorizacao.Autorizacao;
import java.time.Clock;
import java.util.Optional;
import org.springframework.stereotype.Service;

// Sem @Transactional: ver Autorizacoes.registrar. Também não prende uma conexão enquanto a Central responde.
@Service
public class RegistrarAutorizacao {

    private final Autorizacoes autorizacoes;
    private final CentralConvenios central;
    private final Clock relogio;

    public RegistrarAutorizacao(Autorizacoes autorizacoes, CentralConvenios central, Clock relogio) {
        this.autorizacoes = autorizacoes;
        this.central = central;
        this.relogio = relogio;
    }

    public ResultadoAutorizacao registrar(String beneficiarioId, String convenioId) {
        Optional<Autorizacao> existente = autorizacoes.buscar(beneficiarioId, convenioId);
        if (existente.isPresent()) {
            return new JaExistente(existente.get());
        }
        String autorizacaoId = central.autorizar(beneficiarioId, convenioId);
        Autorizacao nova = new Autorizacao(autorizacaoId, beneficiarioId, convenioId, relogio.instant());
        return autorizacoes.registrar(nova);
    }
}
