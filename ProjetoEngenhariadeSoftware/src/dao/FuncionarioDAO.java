package dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import model.Funcionario;

public class FuncionarioDAO extends Dao {
    public FuncionarioDAO(Conexao conexao) {
        super(conexao);
    }

    public Funcionario buscarPorLogin(String login) {
        return buscar("SELECT * FROM funcionario WHERE cpf = ? OR id = ?", FuncionarioDAO::ler, login, login);
    }

    public void atualizarPerfil(String cpf, String nome, String numeroCartao, String email, String novaSenha) {
        executar("UPDATE funcionario SET nome = ?, numero_cartao = ?, email = ?, senha = COALESCE(?, senha)"
                + " WHERE cpf = ?", nome, numeroCartao, email, novaSenha, cpf);
    }

    private static Funcionario ler(ResultSet rs) throws SQLException {
        return new Funcionario(rs.getString("cpf"), rs.getString("nome"), rs.getString("numero_cartao"),
                rs.getString("id"), rs.getString("senha"), rs.getString("email"), rs.getString("cargo"),
                rs.getString("endereco"), rs.getDouble("salario"));
    }
}
