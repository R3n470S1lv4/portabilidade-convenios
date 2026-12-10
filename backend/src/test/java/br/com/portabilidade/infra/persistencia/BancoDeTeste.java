package br.com.portabilidade.infra.persistencia;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/** Prepara e confere as tabelas sem passar pelo código testado. */
public final class BancoDeTeste {

    private final JdbcTemplate jdbc;

    public BancoDeTeste(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void limpar() {
        jdbc.update("delete from evento_operacao");
        jdbc.update("delete from operacao_parcela");
        jdbc.update("delete from operacao");
        jdbc.update("delete from parcela_reservada");
        jdbc.update("delete from autorizacao");
    }

    public void autorizar(String beneficiarioId, String convenioId) {
        jdbc.update("""
                insert into autorizacao (autorizacao_id, beneficiario_id, convenio_id, registrada_em)
                values ('AUT-PREVIA', ?, ?, timestamp with time zone '2029-12-01 12:00:00+00:00')
                """, beneficiarioId, convenioId);
    }

    public void reservar(String beneficiarioId, String parcelaId) {
        jdbc.update("insert into parcela_reservada (beneficiario_id, parcela_id, operacao_id) values (?, ?, ?)",
                beneficiarioId, parcelaId, UUID.randomUUID());
    }

    /** Como se outro processo tivesse gravado a operação. */
    public void incrementarVersao(UUID operacaoId) {
        jdbc.update("update operacao set versao = versao + 1 where id = ?", operacaoId);
    }

    /** Como se o relógio do servidor tivesse sido corrigido para trás: gravado agora, com data anterior. */
    public void incluirEvento(UUID operacaoId, String tipo, Instant ocorridoEm) {
        jdbc.update("insert into evento_operacao (operacao_id, tipo, ocorrido_em) values (?, ?, ?)",
                operacaoId, tipo, ocorridoEm.atOffset(ZoneOffset.UTC));
    }

    public long obterVersao(UUID operacaoId) {
        return jdbc.queryForObject("select versao from operacao where id = ?", Long.class, operacaoId);
    }

    public int contarAutorizacoes() {
        return contarLinhas("autorizacao");
    }

    public int contarOperacoes() {
        return contarLinhas("operacao");
    }

    public int contarParcelasDeOperacoes() {
        return contarLinhas("operacao_parcela");
    }

    public int contarReservas() {
        return contarLinhas("parcela_reservada");
    }

    public int contarEventos() {
        return contarLinhas("evento_operacao");
    }

    /** Devolve o id da operação que reservou a parcela. */
    public UUID obterOperacaoDaReserva(String beneficiarioId, String parcelaId) {
        return jdbc.queryForObject(
                "select operacao_id from parcela_reservada where beneficiario_id = ? and parcela_id = ?",
                UUID.class, beneficiarioId, parcelaId);
    }

    private int contarLinhas(String tabela) {
        return jdbc.queryForObject("select count(*) from " + tabela, Integer.class);
    }
}
