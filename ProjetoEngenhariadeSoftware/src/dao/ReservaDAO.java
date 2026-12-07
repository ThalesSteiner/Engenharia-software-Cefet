package dao;

import java.time.LocalDate;
import java.util.List;
import model.Reserva;

public class ReservaDAO extends Dao {
    public record Registro(int id, String clienteCpf, String carroChassi, String grupo, LocalDate dataRetirada,
                           LocalDate dataDevolucao, int kmPrevistos, double valor, String status) {
    }

    public ReservaDAO(Conexao conexao) {
        super(conexao);
    }

    public int inserir(Reserva reserva, String grupo, int kmPrevistos) {
        return inserir("INSERT INTO reserva (cliente_cpf, carro_chassi, grupo, data_retirada, data_devolucao,"
                        + " km_previstos, valor, status, criada_em) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                reserva.getCliente().getCpf(), chassi(reserva), grupo, reserva.getDataRetirada(),
                reserva.getDataDevolucao(), kmPrevistos, reserva.calcularValor(), reserva.getStatus(),
                java.time.LocalDateTime.now().toString());
    }

    public void atualizar(int id, Reserva reserva) {
        executar("UPDATE reserva SET carro_chassi = ?, valor = ?, status = ? WHERE id = ?",
                chassi(reserva), reserva.calcularValor(), reserva.getStatus(), id);
    }

    public void atualizarStatus(int id, Reserva.Status status) {
        executar("UPDATE reserva SET status = ? WHERE id = ?", status, id);
    }

    public List<Registro> listarPorCliente(String cpf) {
        return listar("SELECT * FROM reserva WHERE cliente_cpf = ? ORDER BY id DESC", ReservaDAO::ler, cpf);
    }

    public List<Registro> listarPorStatus(Reserva.Status status) {
        return listar("SELECT * FROM reserva WHERE status = ? ORDER BY id", ReservaDAO::ler, status);
    }

    public List<Registro> listarPorCarroEStatus(String chassi, Reserva.Status status) {
        return listar("SELECT * FROM reserva WHERE carro_chassi = ? AND status = ? ORDER BY id",
                ReservaDAO::ler, chassi, status);
    }

    public List<Registro> listarAbertasCriadasAntesDe(java.time.LocalDateTime limite) {
        return listar("SELECT * FROM reserva WHERE status = ? AND criada_em < ? ORDER BY id", ReservaDAO::ler,
                Reserva.Status.ABERTA, limite.toString());
    }

    public Registro buscar(int id) {
        return buscar("SELECT * FROM reserva WHERE id = ?", ReservaDAO::ler, id);
    }

    private static Registro ler(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Registro(rs.getInt("id"), rs.getString("cliente_cpf"), rs.getString("carro_chassi"),
                rs.getString("grupo"), data(rs, "data_retirada"), data(rs, "data_devolucao"),
                rs.getInt("km_previstos"), rs.getDouble("valor"), rs.getString("status"));
    }

    private static String chassi(Reserva reserva) {
        return reserva.getCarro() == null ? null : reserva.getCarro().getChassi();
    }
}
