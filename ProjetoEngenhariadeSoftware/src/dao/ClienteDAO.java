package dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import model.Cliente;
import model.Motorista;

public class ClienteDAO extends Dao {
    private static final String SELECT = "SELECT c.*, m.nome AS m_nome, m.cnh, m.data_nascimento, m.data_emissao_cnh,"
            + " m.data_validade_cnh, m.numero_cartao AS m_cartao"
            + " FROM cliente c JOIN motorista m ON m.cpf = c.motorista_cpf";

    public ClienteDAO(Conexao conexao) {
        super(conexao);
    }

    public void inserir(Cliente cliente, String senha) {
        salvarMotorista(cliente.getMotorista());
        executar("INSERT INTO cliente (cpf, nome, numero_cartao, id, senha, email, motorista_cpf, bloqueado)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                cliente.getCpf(), cliente.getNome(), cliente.getNumeroCartao(), cliente.getId(), senha,
                cliente.getEmail(), cliente.getMotorista().getCpf(), cliente.isBloqueado());
    }

    public void atualizar(Cliente cliente, String novaSenha) {
        salvarMotorista(cliente.getMotorista());
        int linhas = executar("UPDATE cliente SET nome = ?, numero_cartao = ?, id = ?, senha = COALESCE(?, senha),"
                        + " email = ?, motorista_cpf = ?, bloqueado = ? WHERE cpf = ?",
                cliente.getNome(), cliente.getNumeroCartao(), cliente.getId(), novaSenha, cliente.getEmail(),
                cliente.getMotorista().getCpf(), cliente.isBloqueado(), cliente.getCpf());
        if (linhas == 0) {
            throw new IllegalArgumentException("Cliente " + cliente.getCpf() + " não encontrado");
        }
        executar("DELETE FROM motorista WHERE cpf NOT IN (SELECT motorista_cpf FROM cliente)");
    }

    private void salvarMotorista(Motorista m) {
        executar("INSERT INTO motorista (cpf, nome, cnh, data_nascimento, data_emissao_cnh, data_validade_cnh, numero_cartao)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT(cpf) DO UPDATE SET nome = excluded.nome,"
                        + " cnh = excluded.cnh, data_nascimento = excluded.data_nascimento,"
                        + " data_emissao_cnh = excluded.data_emissao_cnh, data_validade_cnh = excluded.data_validade_cnh,"
                        + " numero_cartao = excluded.numero_cartao",
                m.getCpf(), m.getNome(), m.getCnh(), m.getDataNascimento(), m.getDataEmissaoCnh(),
                m.getDataValidadeCnh(), m.getNumeroCartao());
    }

    public void remover(String cpf) {
        if (executar("DELETE FROM cliente WHERE cpf = ?", cpf) == 0) {
            throw new IllegalArgumentException("Cliente " + cpf + " não encontrado");
        }
        executar("DELETE FROM motorista WHERE cpf NOT IN (SELECT motorista_cpf FROM cliente)");
    }

    public Cliente buscarPorLogin(String login) {
        return buscar(SELECT + " WHERE c.cpf = ? OR c.id = ?", ClienteDAO::ler, login, login);
    }

    public Cliente buscarPorCpf(String cpf) {
        return buscar(SELECT + " WHERE c.cpf = ?", ClienteDAO::ler, cpf);
    }

    public List<Cliente> listar() {
        return listar(SELECT + " ORDER BY c.nome", ClienteDAO::ler);
    }

    private static Cliente ler(ResultSet rs) throws SQLException {
        Motorista motorista = new Motorista(rs.getString("motorista_cpf"), rs.getString("m_nome"),
                rs.getString("cnh"), data(rs, "data_nascimento"), data(rs, "data_emissao_cnh"),
                data(rs, "data_validade_cnh"), rs.getString("m_cartao"));
        Cliente cliente = new Cliente(rs.getString("cpf"), rs.getString("nome"), rs.getString("numero_cartao"),
                rs.getString("id"), rs.getString("senha"), rs.getString("email"), motorista);
        if (rs.getInt("bloqueado") == 1) {
            cliente.bloquear();
        }
        return cliente;
    }
}
