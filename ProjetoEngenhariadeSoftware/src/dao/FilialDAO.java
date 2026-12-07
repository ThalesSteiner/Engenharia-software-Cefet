package dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Filial;
import model.Funcionario;

public class FilialDAO extends Dao {
    public FilialDAO(Conexao conexao) {
        super(conexao);
    }

    public void inserir(Filial filial) {
        executar("INSERT INTO filial (cnpj, endereco, principal, gerente_cpf, gerente_nome) VALUES (?, ?, ?, ?, ?)",
                filial.getCnpj(), filial.getEndereco(), filial.isPrincipal(),
                gerenteCpf(filial), gerenteNome(filial));
        if (filial.isPrincipal()) {
            marcarPrincipal(filial.getCnpj());
        }
    }

    public void atualizar(String cnpjOriginal, Filial filial) {
        int linhas = executar("UPDATE filial SET cnpj = ?, endereco = ?, principal = ?, gerente_cpf = ?, gerente_nome = ?"
                        + " WHERE cnpj = ?",
                filial.getCnpj(), filial.getEndereco(), filial.isPrincipal(),
                gerenteCpf(filial), gerenteNome(filial), cnpjOriginal);
        if (linhas == 0) {
            throw new IllegalArgumentException("Filial " + cnpjOriginal + " não encontrada");
        }
        if (filial.isPrincipal()) {
            marcarPrincipal(filial.getCnpj());
        }
    }

    private void marcarPrincipal(String cnpj) {
        executar("UPDATE filial SET principal = CASE WHEN cnpj = ? THEN 1 ELSE 0 END", cnpj);
    }

    public void remover(String cnpj) {
        if (executar("DELETE FROM filial WHERE cnpj = ?", cnpj) == 0) {
            throw new IllegalArgumentException("Filial " + cnpj + " não encontrada");
        }
    }

    public List<Filial> listar() {
        return listar("SELECT * FROM filial ORDER BY principal DESC, cnpj", FilialDAO::ler);
    }

    private static Filial ler(ResultSet rs) throws SQLException {
        String gerenteCpf = rs.getString("gerente_cpf");
        Funcionario gerente = null;
        if (gerenteCpf != null && !gerenteCpf.isBlank()) {
            String nome = rs.getString("gerente_nome");
            gerente = new Funcionario(gerenteCpf, nome == null ? "" : nome, null, gerenteCpf,
                    "", "", "Gerente", null, 0);
        }
        Filial filial = new Filial(rs.getString("cnpj"), rs.getString("endereco"), gerente);
        if (rs.getInt("principal") == 1) {
            filial.definirPrincipal(new ArrayList<>());
        }
        return filial;
    }

    private static String gerenteCpf(Filial f) {
        return f.getGerente() == null ? null : f.getGerente().getCpf();
    }

    private static String gerenteNome(Filial f) {
        return f.getGerente() == null ? null : f.getGerente().getNome();
    }
}
