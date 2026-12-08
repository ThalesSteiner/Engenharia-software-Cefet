package dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import model.Funcionario;

public class FuncionarioDAO extends Dao {
    public record Registro(String cpf, String nome, String numeroCartao, String id, String email, String cargo,
                           String endereco, double salario, String filialCnpj) {
    }

    public FuncionarioDAO(Conexao conexao) {
        super(conexao);
    }

    public Funcionario buscarPorLogin(String login) {
        return buscar("SELECT * FROM funcionario WHERE cpf = ? OR id = ?", FuncionarioDAO::ler, login, login);
    }

    public Registro buscarPorCpf(String cpf) {
        return buscar("SELECT * FROM funcionario WHERE cpf = ?", FuncionarioDAO::registro, cpf);
    }

    public List<Registro> listar() {
        return listar("SELECT * FROM funcionario ORDER BY nome", FuncionarioDAO::registro);
    }

    public void inserir(Funcionario f, String senha, String filialCnpj) {
        executar("INSERT INTO funcionario (cpf, nome, numero_cartao, id, senha, email, cargo, endereco, salario,"
                        + " filial_cnpj) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                f.getCpf(), f.getNome(), f.getNumeroCartao(), f.getId(), senha, f.getEmail(), f.getCargo(),
                f.getEndereco(), f.getSalario(), filialCnpj);
    }

    public void atualizar(Funcionario f, String novaSenha, String filialCnpj) {
        int linhas = executar("UPDATE funcionario SET nome = ?, numero_cartao = ?, id = ?, senha = COALESCE(?, senha),"
                        + " email = ?, cargo = ?, endereco = ?, salario = ?, filial_cnpj = ? WHERE cpf = ?",
                f.getNome(), f.getNumeroCartao(), f.getId(), novaSenha, f.getEmail(), f.getCargo(), f.getEndereco(),
                f.getSalario(), filialCnpj, f.getCpf());
        if (linhas == 0) {
            throw new IllegalArgumentException("Funcionário " + f.getCpf() + " não encontrado");
        }
    }

    public void atualizarPerfil(String cpf, String nome, String numeroCartao, String email, String novaSenha) {
        executar("UPDATE funcionario SET nome = ?, numero_cartao = ?, email = ?, senha = COALESCE(?, senha)"
                + " WHERE cpf = ?", nome, numeroCartao, email, novaSenha, cpf);
    }

    public void remover(String cpf) {
        if (executar("DELETE FROM funcionario WHERE cpf = ?", cpf) == 0) {
            throw new IllegalArgumentException("Funcionário " + cpf + " não encontrado");
        }
    }

    private static Funcionario ler(ResultSet rs) throws SQLException {
        return new Funcionario(rs.getString("cpf"), rs.getString("nome"), rs.getString("numero_cartao"),
                rs.getString("id"), rs.getString("senha"), rs.getString("email"), rs.getString("cargo"),
                rs.getString("endereco"), rs.getDouble("salario"));
    }

    private static Registro registro(ResultSet rs) throws SQLException {
        return new Registro(rs.getString("cpf"), rs.getString("nome"), rs.getString("numero_cartao"),
                rs.getString("id"), rs.getString("email"), rs.getString("cargo"), rs.getString("endereco"),
                rs.getDouble("salario"), rs.getString("filial_cnpj"));
    }
}
