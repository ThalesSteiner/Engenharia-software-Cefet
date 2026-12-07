package dao;

import java.time.LocalDate;
import java.util.List;
import model.NFS;

public class NfsDAO extends Dao {
    public record Registro(int id, int reservaId, String cpf, String cnpj, double valor, String banco,
                           String formaPagamento, LocalDate data) {
    }

    public NfsDAO(Conexao conexao) {
        super(conexao);
    }

    public int inserir(int reservaId, NFS nfs) {
        return inserir("INSERT INTO nfs (reserva_id, cpf, cnpj, valor, banco, forma_pagamento, data)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?)",
                reservaId, nfs.getCpf(), nfs.getCnpj(), nfs.getValor(), nfs.getBanco(),
                nfs.getFormaPagamento(), nfs.getData());
    }

    public List<Registro> listarPorCpf(String cpf) {
        return listar("SELECT * FROM nfs WHERE cpf = ? ORDER BY id DESC", rs -> new Registro(
                rs.getInt("id"), rs.getInt("reserva_id"), rs.getString("cpf"), rs.getString("cnpj"),
                rs.getDouble("valor"), rs.getString("banco"), rs.getString("forma_pagamento"),
                data(rs, "data")), cpf);
    }
}
