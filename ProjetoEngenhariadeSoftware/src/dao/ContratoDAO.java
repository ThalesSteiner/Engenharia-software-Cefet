package dao;

import java.util.List;
import model.Contrato;

public class ContratoDAO extends Dao {
    public record Registro(int id, int reservaId, String nome, String cpf, String cnpj, int periodoDias,
                           String carroChassi, double valor, String formaPagamento, boolean ativo) {
    }

    private static final String SELECT = "SELECT * FROM contrato";

    public ContratoDAO(Conexao conexao) {
        super(conexao);
    }

    public int inserir(int reservaId, Contrato contrato) {
        return inserir("INSERT INTO contrato (reserva_id, nome, cpf, cnpj, periodo_dias, carro_chassi, valor,"
                        + " forma_pagamento, ativo) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                reservaId, contrato.getNome(), contrato.getCpf(), contrato.getCnpj(), contrato.getPeriodoEmDias(),
                contrato.getCarro().getChassi(), contrato.getValor(), contrato.getFormaPagamento(),
                contrato.isAtivo());
    }

    public void definirAtivo(int id, boolean ativo) {
        if (executar("UPDATE contrato SET ativo = ? WHERE id = ?", ativo, id) == 0) {
            throw new IllegalArgumentException("Contrato " + id + " não encontrado");
        }
    }

    public void desativarPorReserva(int reservaId) {
        executar("UPDATE contrato SET ativo = 0 WHERE reserva_id = ?", reservaId);
    }

    public List<Registro> listar() {
        return listar(SELECT + " ORDER BY id DESC", ContratoDAO::ler);
    }

    public List<Registro> listarPorCpf(String cpf) {
        return listar(SELECT + " WHERE cpf = ? ORDER BY id DESC", ContratoDAO::ler, cpf);
    }

    public Registro buscar(int id) {
        return buscar(SELECT + " WHERE id = ?", ContratoDAO::ler, id);
    }

    private static Registro ler(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Registro(rs.getInt("id"), rs.getInt("reserva_id"), rs.getString("nome"), rs.getString("cpf"),
                rs.getString("cnpj"), rs.getInt("periodo_dias"), rs.getString("carro_chassi"),
                rs.getDouble("valor"), rs.getString("forma_pagamento"), rs.getInt("ativo") == 1);
    }
}
